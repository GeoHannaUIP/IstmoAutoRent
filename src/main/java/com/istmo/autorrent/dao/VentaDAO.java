package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.ClienteOpcion;
import com.istmo.autorrent.model.VehiculoOpcion;
import com.istmo.autorrent.model.Venta;
import com.istmo.autorrent.model.VentaException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class VentaDAO {
    private static final String ELEGIBLE = "v.estado = 'disponible' "
            + "AND NOT EXISTS (SELECT 1 FROM venta ve WHERE ve.id_vehiculo = v.id_vehiculo) "
            + "AND NOT EXISTS (SELECT 1 FROM alquiler a WHERE a.id_vehiculo = v.id_vehiculo "
            + "AND a.estado IN ('reservado', 'activo')) "
            + "AND NOT EXISTS (SELECT 1 FROM orden_trabajo ot WHERE ot.id_vehiculo = v.id_vehiculo "
            + "AND ot.estado IN ('abierta', 'diagnostico', 'en_proceso'))";

    public List<Venta> buscar(String texto, LocalDate desde, LocalDate hasta) throws SQLException {
        String sql = "SELECT ve.id_venta, ve.id_vehiculo, ve.id_cliente, ve.id_empleado, ve.fecha_venta, "
                + "ve.precio_venta, v.placa, ma.nombre AS marca, mo.nombre AS modelo, "
                + "CONCAT(c.nombres, ' ', c.apellidos) AS cliente, "
                + "CONCAT(e.nombres, ' ', e.apellidos) AS empleado "
                + "FROM venta ve JOIN vehiculo v ON v.id_vehiculo = ve.id_vehiculo "
                + "JOIN modelo mo ON mo.id_modelo = v.id_modelo "
                + "JOIN marca ma ON ma.id_marca = mo.id_marca "
                + "JOIN cliente c ON c.id_cliente = ve.id_cliente "
                + "JOIN empleado e ON e.id_empleado = ve.id_empleado "
                + "WHERE (? = '' OR v.placa LIKE ? OR c.nombres LIKE ? OR c.apellidos LIKE ? "
                + "OR CONCAT(c.nombres, ' ', c.apellidos) LIKE ?) "
                + "AND (? IS NULL OR ve.fecha_venta >= ?) AND (? IS NULL OR ve.fecha_venta < ?) "
                + "ORDER BY ve.fecha_venta DESC, ve.id_venta DESC";
        List<Venta> ventas = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, texto);
            String pattern = "%" + texto + "%";
            for (int index = 2; index <= 5; index++) statement.setString(index, pattern);
            Date fechaDesde = desde == null ? null : Date.valueOf(desde);
            Date fechaHastaExclusiva = hasta == null ? null : Date.valueOf(hasta.plusDays(1));
            statement.setDate(6, fechaDesde);
            statement.setDate(7, fechaDesde);
            statement.setDate(8, fechaHastaExclusiva);
            statement.setDate(9, fechaHastaExclusiva);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) ventas.add(mapear(result));
            }
        }
        return ventas;
    }

    public List<ClienteOpcion> listarClientes() throws SQLException {
        String sql = "SELECT id_cliente, CONCAT(nombres, ' ', apellidos) AS nombre "
                + "FROM cliente ORDER BY apellidos, nombres";
        List<ClienteOpcion> clientes = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) clientes.add(new ClienteOpcion(result.getInt("id_cliente"), result.getString("nombre")));
        }
        return clientes;
    }

    public List<VehiculoOpcion> listarElegibles() throws SQLException {
        String sql = "SELECT v.id_vehiculo, v.placa, CONCAT(ma.nombre, ' ', mo.nombre) AS descripcion "
                + "FROM vehiculo v JOIN modelo mo ON mo.id_modelo = v.id_modelo "
                + "JOIN marca ma ON ma.id_marca = mo.id_marca WHERE " + ELEGIBLE + " ORDER BY v.placa";
        List<VehiculoOpcion> vehiculos = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) vehiculos.add(new VehiculoOpcion(result.getInt("id_vehiculo"),
                    result.getString("placa"), result.getString("descripcion")));
        }
        return vehiculos;
    }

    public void registrar(int idVehiculo, int idCliente, int idUsuario, BigDecimal precio) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);
            try {
                bloquearVehiculo(connection, idVehiculo);
                if (!esElegible(connection, idVehiculo)) {
                    throw new VentaException("El vehículo ya no está disponible para la venta. Actualiza la lista.");
                }
                int idEmpleado = empleadoDeSesion(connection, idUsuario);
                insertar(connection, idVehiculo, idCliente, idEmpleado, precio);
                marcarVendido(connection, idVehiculo);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void bloquearVehiculo(Connection connection, int idVehiculo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT estado FROM vehiculo WHERE id_vehiculo = ? FOR UPDATE")) {
            statement.setInt(1, idVehiculo);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !"disponible".equals(result.getString(1))) {
                    throw new VentaException("El vehículo ya no está en estado Disponible.");
                }
            }
        }
    }

    private boolean esElegible(Connection connection, int idVehiculo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM vehiculo v WHERE v.id_vehiculo = ? AND " + ELEGIBLE)) {
            statement.setInt(1, idVehiculo);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        }
    }

    private int empleadoDeSesion(Connection connection, int idUsuario) throws SQLException {
        String sql = "SELECT u.id_empleado FROM usuario u JOIN empleado e ON e.id_empleado = u.id_empleado "
                + "WHERE u.id_usuario = ? AND u.activo = TRUE AND e.activo = TRUE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUsuario);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new VentaException("La cuenta o el empleado ya no están activos. Inicia sesión nuevamente.");
                return result.getInt(1);
            }
        }
    }

    private void insertar(Connection connection, int idVehiculo, int idCliente, int idEmpleado,
                          BigDecimal precio) throws SQLException {
        String sql = "INSERT INTO venta (id_vehiculo, id_cliente, id_empleado, fecha_venta, precio_venta) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idVehiculo);
            statement.setInt(2, idCliente);
            statement.setInt(3, idEmpleado);
            statement.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            statement.setBigDecimal(5, precio);
            statement.executeUpdate();
        }
    }

    private void marcarVendido(Connection connection, int idVehiculo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE vehiculo SET estado = 'vendido' WHERE id_vehiculo = ? AND estado = 'disponible'")) {
            statement.setInt(1, idVehiculo);
            if (statement.executeUpdate() != 1) {
                throw new VentaException("El vehículo cambió de estado. Se canceló la venta.");
            }
        }
    }

    private Venta mapear(ResultSet result) throws SQLException {
        return new Venta(result.getInt("id_venta"), result.getInt("id_vehiculo"),
                result.getInt("id_cliente"), result.getInt("id_empleado"),
                result.getTimestamp("fecha_venta").toLocalDateTime(),
                result.getBigDecimal("precio_venta"), result.getString("placa"),
                result.getString("marca"), result.getString("modelo"),
                result.getString("cliente"), result.getString("empleado"));
    }
}
