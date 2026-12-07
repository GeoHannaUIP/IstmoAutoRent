package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.EstadoVehiculo;
import com.istmo.autorrent.model.Marca;
import com.istmo.autorrent.model.ModeloVehiculo;
import com.istmo.autorrent.model.Vehiculo;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class VehiculoDAO {
    private static final String SELECT_VEHICULOS = "SELECT v.id_vehiculo, v.id_modelo, v.placa, v.vin, v.anio, v.color, "
            + "v.kilometraje_actual, v.costo_adquisicion, v.fecha_adquisicion, v.estado, "
            + "ma.nombre AS marca, mo.nombre AS nombre_modelo "
            + "FROM vehiculo v JOIN modelo mo ON mo.id_modelo = v.id_modelo "
            + "JOIN marca ma ON ma.id_marca = mo.id_marca ";

    public List<Marca> listarMarcas() throws SQLException {
        List<Marca> marcas = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT id_marca, nombre FROM marca ORDER BY nombre");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) marcas.add(new Marca(result.getInt("id_marca"), result.getString("nombre")));
        }
        return marcas;
    }

    public List<ModeloVehiculo> listarModelos() throws SQLException {
        String sql = "SELECT mo.id_modelo, mo.id_marca, mo.nombre AS nombre_modelo, ma.nombre AS nombre_marca "
                + "FROM modelo mo JOIN marca ma ON ma.id_marca = mo.id_marca ORDER BY ma.nombre, mo.nombre";
        List<ModeloVehiculo> modelos = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) modelos.add(new ModeloVehiculo(result.getInt("id_modelo"),
                    result.getInt("id_marca"), result.getString("nombre_modelo"), result.getString("nombre_marca")));
        }
        return modelos;
    }

    public List<Vehiculo> buscar(String filtro) throws SQLException {
        String sql = SELECT_VEHICULOS + "WHERE (? = '' OR v.placa LIKE ? OR v.vin LIKE ? OR ma.nombre LIKE ? OR mo.nombre LIKE ?) "
                + "ORDER BY ma.nombre, mo.nombre, v.placa";
        String pattern = "%" + filtro + "%";
        List<Vehiculo> vehiculos = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, filtro);
            for (int index = 2; index <= 5; index++) statement.setString(index, pattern);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) vehiculos.add(mapear(result));
            }
        }
        return vehiculos;
    }

    public Optional<Vehiculo> buscarPorId(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_VEHICULOS + "WHERE v.id_vehiculo = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    public boolean existePlaca(String placa, int idExcluir) throws SQLException {
        return existe("SELECT 1 FROM vehiculo WHERE placa = ? AND id_vehiculo <> ?", placa, idExcluir);
    }

    public boolean existeVin(String vin, int idExcluir) throws SQLException {
        return existe("SELECT 1 FROM vehiculo WHERE vin = ? AND id_vehiculo <> ?", vin, idExcluir);
    }

    private boolean existe(String sql, String valor, int idExcluir) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, valor);
            statement.setInt(2, idExcluir);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        }
    }

    public void insertar(Vehiculo vehiculo) throws SQLException {
        String sql = "INSERT INTO vehiculo (id_modelo, placa, vin, anio, color, kilometraje_actual, costo_adquisicion, fecha_adquisicion, estado) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            asignar(statement, vehiculo);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) vehiculo.setIdVehiculo(keys.getInt(1));
            }
        }
    }

    public void actualizar(Vehiculo vehiculo) throws SQLException {
        String sql = "UPDATE vehiculo SET id_modelo = ?, placa = ?, vin = ?, anio = ?, color = ?, kilometraje_actual = ?, "
                + "costo_adquisicion = ?, fecha_adquisicion = ?, estado = ? WHERE id_vehiculo = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            asignar(statement, vehiculo);
            statement.setInt(10, vehiculo.getIdVehiculo());
            if (statement.executeUpdate() == 0) throw new SQLException("El vehículo ya no existe.", "02000");
        }
    }

    public boolean tieneRelaciones(int id) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM alquiler WHERE id_vehiculo = ?) "
                + "OR EXISTS (SELECT 1 FROM venta WHERE id_vehiculo = ?) "
                + "OR EXISTS (SELECT 1 FROM orden_trabajo WHERE id_vehiculo = ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setInt(2, id);
            statement.setInt(3, id);
            try (ResultSet result = statement.executeQuery()) { result.next(); return result.getBoolean(1); }
        }
    }

    public void eliminar(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM vehiculo WHERE id_vehiculo = ?")) {
            statement.setInt(1, id);
            if (statement.executeUpdate() == 0) throw new SQLException("El vehículo ya no existe.", "02000");
        }
    }

    public void cambiarEstado(int id, EstadoVehiculo estado) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("UPDATE vehiculo SET estado = ? WHERE id_vehiculo = ?")) {
            statement.setString(1, estado.valor());
            statement.setInt(2, id);
            if (statement.executeUpdate() == 0) throw new SQLException("El vehículo ya no existe.", "02000");
        }
    }

    private void asignar(PreparedStatement statement, Vehiculo vehiculo) throws SQLException {
        statement.setInt(1, vehiculo.getIdModelo());
        statement.setString(2, vehiculo.getPlaca());
        statement.setString(3, vehiculo.getVin());
        statement.setInt(4, vehiculo.getAnio());
        statement.setString(5, vehiculo.getColor() == null || vehiculo.getColor().isBlank() ? null : vehiculo.getColor());
        statement.setLong(6, vehiculo.getKilometrajeActual());
        statement.setBigDecimal(7, vehiculo.getCostoAdquisicion());
        statement.setDate(8, Date.valueOf(vehiculo.getFechaAdquisicion()));
        statement.setString(9, vehiculo.getEstado().valor());
    }

    private Vehiculo mapear(ResultSet result) throws SQLException {
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setIdVehiculo(result.getInt("id_vehiculo"));
        vehiculo.setIdModelo(result.getInt("id_modelo"));
        vehiculo.setPlaca(result.getString("placa"));
        vehiculo.setVin(result.getString("vin"));
        vehiculo.setAnio(result.getInt("anio"));
        vehiculo.setColor(result.getString("color"));
        vehiculo.setKilometrajeActual(result.getLong("kilometraje_actual"));
        vehiculo.setCostoAdquisicion(result.getBigDecimal("costo_adquisicion"));
        Date date = result.getDate("fecha_adquisicion");
        vehiculo.setFechaAdquisicion(date == null ? null : date.toLocalDate());
        vehiculo.setEstado(EstadoVehiculo.desdeValor(result.getString("estado")));
        vehiculo.setMarca(result.getString("marca"));
        vehiculo.setNombreModelo(result.getString("nombre_modelo"));
        return vehiculo;
    }
}
