package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.Alquiler;
import com.istmo.autorrent.model.AlquilerException;
import com.istmo.autorrent.model.ClienteOpcion;
import com.istmo.autorrent.model.EstadoAlquiler;
import com.istmo.autorrent.model.VehiculoOpcion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class AlquilerDAO {
    private static final String COLUMNAS = "a.id_alquiler, a.id_vehiculo, a.id_cliente, a.id_empleado, "
            + "a.fecha_inicio, a.fecha_fin, a.fecha_devolucion_real, a.tarifa_diaria, a.deposito, "
            + "a.kilometraje_salida, a.kilometraje_entrada, a.estado, v.placa, "
            + "CONCAT(c.nombres, ' ', c.apellidos) AS nombre_cliente ";
    private static final String JOINS = "FROM alquiler a JOIN vehiculo v ON v.id_vehiculo = a.id_vehiculo "
            + "JOIN cliente c ON c.id_cliente = a.id_cliente ";
    private static final String DISPONIBLE = "v.estado = 'disponible' "
            + "AND NOT EXISTS (SELECT 1 FROM orden_trabajo ot WHERE ot.id_vehiculo = v.id_vehiculo "
            + "AND ot.estado IN ('abierta', 'diagnostico', 'en_proceso')) "
            + "AND NOT EXISTS (SELECT 1 FROM alquiler a WHERE a.id_vehiculo = v.id_vehiculo "
            + "AND a.estado IN ('reservado', 'activo') AND a.fecha_inicio < ? AND a.fecha_fin > ? "
            + "AND a.id_alquiler <> ?)";

    public List<Alquiler> buscar(String texto, LocalDate desde, LocalDate hasta, EstadoAlquiler estado) throws SQLException {
        String sql = "SELECT " + COLUMNAS + JOINS
                + "WHERE (? = '' OR v.placa LIKE ? OR c.nombres LIKE ? OR c.apellidos LIKE ? "
                + "OR CONCAT(c.nombres, ' ', c.apellidos) LIKE ?) "
                + "AND (? IS NULL OR a.fecha_inicio >= ?) AND (? IS NULL OR a.fecha_inicio < ?) "
                + "AND (? IS NULL OR a.estado = ?) ORDER BY a.fecha_inicio DESC, a.id_alquiler DESC";
        List<Alquiler> alquileres = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, texto);
            for (int index = 2; index <= 5; index++) statement.setString(index, "%" + texto + "%");
            setTimestamp(statement, 6, desde == null ? null : desde.atStartOfDay());
            setTimestamp(statement, 7, desde == null ? null : desde.atStartOfDay());
            setTimestamp(statement, 8, hasta == null ? null : hasta.plusDays(1).atStartOfDay());
            setTimestamp(statement, 9, hasta == null ? null : hasta.plusDays(1).atStartOfDay());
            statement.setString(10, estado == null ? null : estado.valor());
            statement.setString(11, estado == null ? null : estado.valor());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) alquileres.add(mapear(result));
            }
        }
        return alquileres;
    }

    public Optional<Alquiler> obtener(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT " + COLUMNAS + JOINS + "WHERE a.id_alquiler = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    public List<ClienteOpcion> listarClientes() throws SQLException {
        List<ClienteOpcion> clientes = new ArrayList<>();
        String sql = "SELECT id_cliente, CONCAT(nombres, ' ', apellidos) AS nombre FROM cliente ORDER BY apellidos, nombres";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) clientes.add(new ClienteOpcion(result.getInt("id_cliente"), result.getString("nombre")));
        }
        return clientes;
    }

    public List<VehiculoOpcion> listarDisponibles(LocalDateTime inicio, LocalDateTime fin, int excluirAlquiler) throws SQLException {
        String sql = "SELECT v.id_vehiculo, v.placa, CONCAT(ma.nombre, ' ', mo.nombre) AS descripcion "
                + "FROM vehiculo v JOIN modelo mo ON mo.id_modelo = v.id_modelo "
                + "JOIN marca ma ON ma.id_marca = mo.id_marca WHERE " + DISPONIBLE + " ORDER BY v.placa";
        List<VehiculoOpcion> vehiculos = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setDisponibilidad(statement, 1, inicio, fin, excluirAlquiler);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) vehiculos.add(new VehiculoOpcion(result.getInt("id_vehiculo"),
                        result.getString("placa"), result.getString("descripcion")));
            }
        }
        return vehiculos;
    }

    public void guardar(Alquiler alquiler, int idUsuario) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);
            try {
                if (alquiler.idAlquiler() != 0) bloquearReserva(connection, alquiler.idAlquiler());
                bloquearVehiculo(connection, alquiler.idVehiculo());
                if (!estaDisponible(connection, alquiler.idVehiculo(), alquiler.fechaInicio(), alquiler.fechaFin(), alquiler.idAlquiler())) {
                    throw new AlquilerException("El vehículo ya no está disponible para ese periodo. Actualiza la lista de vehículos aptos.");
                }
                if (alquiler.idAlquiler() == 0) insertar(connection, alquiler, empleadoDeSesion(connection, idUsuario));
                else actualizar(connection, alquiler);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public void cambiarEstado(int id, EstadoAlquiler origen, EstadoAlquiler destino) throws SQLException {
        String sql = "UPDATE alquiler SET estado = ? WHERE id_alquiler = ? AND estado = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, destino.valor());
            statement.setInt(2, id);
            statement.setString(3, origen.valor());
            if (statement.executeUpdate() != 1) throw new AlquilerException("La reserva cambió de estado. Actualiza la tabla.");
        }
    }

    public void finalizar(int id, LocalDateTime devolucion, long kilometrajeEntrada) throws SQLException {
        String sql = "UPDATE alquiler SET fecha_devolucion_real = ?, kilometraje_entrada = ?, estado = 'finalizado' "
                + "WHERE id_alquiler = ? AND estado = 'activo' AND fecha_inicio <= ? AND kilometraje_salida <= ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setTimestamp(statement, 1, devolucion);
            statement.setLong(2, kilometrajeEntrada);
            statement.setInt(3, id);
            setTimestamp(statement, 4, devolucion);
            statement.setLong(5, kilometrajeEntrada);
            if (statement.executeUpdate() != 1) {
                throw new AlquilerException("No se pudo finalizar. Verifica el estado, la fecha y el kilometraje de salida actuales.");
            }
        }
    }

    private void bloquearReserva(Connection connection, int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT estado FROM alquiler WHERE id_alquiler = ? FOR UPDATE")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !"reservado".equals(result.getString(1))) {
                    throw new AlquilerException("Solo se puede editar una reserva que sigue en estado Reservado.");
                }
            }
        }
    }

    private void bloquearVehiculo(Connection connection, int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT estado FROM vehiculo WHERE id_vehiculo = ? FOR UPDATE")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !"disponible".equals(result.getString(1))) {
                    throw new AlquilerException("El vehículo ya no está en estado Disponible.");
                }
            }
        }
    }

    private boolean estaDisponible(Connection connection, int idVehiculo, LocalDateTime inicio,
                                   LocalDateTime fin, int excluirAlquiler) throws SQLException {
        String sql = "SELECT 1 FROM vehiculo v WHERE v.id_vehiculo = ? AND " + DISPONIBLE;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idVehiculo);
            setDisponibilidad(statement, 2, inicio, fin, excluirAlquiler);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        }
    }

    private int empleadoDeSesion(Connection connection, int idUsuario) throws SQLException {
        String sql = "SELECT u.id_empleado FROM usuario u JOIN empleado e ON e.id_empleado = u.id_empleado "
                + "WHERE u.id_usuario = ? AND u.activo = TRUE AND e.activo = TRUE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUsuario);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new AlquilerException("La cuenta o el empleado ya no están activos. Inicia sesión nuevamente.");
                return result.getInt(1);
            }
        }
    }

    private void insertar(Connection connection, Alquiler alquiler, int idEmpleado) throws SQLException {
        String sql = "INSERT INTO alquiler (id_vehiculo, id_cliente, id_empleado, fecha_inicio, fecha_fin, "
                + "tarifa_diaria, deposito, kilometraje_salida, estado) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'reservado')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, alquiler.idVehiculo());
            statement.setInt(2, alquiler.idCliente());
            statement.setInt(3, idEmpleado);
            setTimestamp(statement, 4, alquiler.fechaInicio());
            setTimestamp(statement, 5, alquiler.fechaFin());
            statement.setBigDecimal(6, alquiler.tarifaDiaria());
            statement.setBigDecimal(7, alquiler.deposito());
            statement.setLong(8, alquiler.kilometrajeSalida());
            statement.executeUpdate();
        }
    }

    private void actualizar(Connection connection, Alquiler alquiler) throws SQLException {
        String sql = "UPDATE alquiler SET id_vehiculo = ?, id_cliente = ?, fecha_inicio = ?, fecha_fin = ?, "
                + "tarifa_diaria = ?, deposito = ?, kilometraje_salida = ? WHERE id_alquiler = ? AND estado = 'reservado'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, alquiler.idVehiculo());
            statement.setInt(2, alquiler.idCliente());
            setTimestamp(statement, 3, alquiler.fechaInicio());
            setTimestamp(statement, 4, alquiler.fechaFin());
            statement.setBigDecimal(5, alquiler.tarifaDiaria());
            statement.setBigDecimal(6, alquiler.deposito());
            statement.setLong(7, alquiler.kilometrajeSalida());
            statement.setInt(8, alquiler.idAlquiler());
            if (statement.executeUpdate() != 1) throw new AlquilerException("La reserva cambió de estado. Actualiza la tabla.");
        }
    }

    private void setDisponibilidad(PreparedStatement statement, int first, LocalDateTime inicio,
                                   LocalDateTime fin, int excluirAlquiler) throws SQLException {
        setTimestamp(statement, first, fin);
        setTimestamp(statement, first + 1, inicio);
        statement.setInt(first + 2, excluirAlquiler);
    }

    private void setTimestamp(PreparedStatement statement, int index, LocalDateTime value) throws SQLException {
        statement.setTimestamp(index, value == null ? null : Timestamp.valueOf(value));
    }

    private Alquiler mapear(ResultSet result) throws SQLException {
        Timestamp devolucion = result.getTimestamp("fecha_devolucion_real");
        long kilometraje = result.getLong("kilometraje_entrada");
        Long entrada = result.wasNull() ? null : kilometraje;
        return new Alquiler(result.getInt("id_alquiler"), result.getInt("id_vehiculo"),
                result.getInt("id_cliente"), result.getInt("id_empleado"),
                result.getTimestamp("fecha_inicio").toLocalDateTime(),
                result.getTimestamp("fecha_fin").toLocalDateTime(),
                devolucion == null ? null : devolucion.toLocalDateTime(),
                result.getBigDecimal("tarifa_diaria"), result.getBigDecimal("deposito"),
                result.getLong("kilometraje_salida"), entrada,
                EstadoAlquiler.desdeValor(result.getString("estado")), result.getString("placa"),
                result.getString("nombre_cliente"));
    }
}
