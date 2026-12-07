package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.Cliente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ClienteDAO {
    private static final String COLUMNS = "id_cliente, tipo_identificacion, numero_identificacion, nombres, apellidos, telefono, correo, direccion";

    public List<Cliente> buscar(String filtro) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM cliente WHERE (? = '' OR nombres LIKE ? OR apellidos LIKE ? OR numero_identificacion LIKE ?) ORDER BY apellidos, nombres";
        String pattern = "%" + filtro + "%";
        List<Cliente> clientes = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, filtro);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) clientes.add(mapear(result));
            }
        }
        return clientes;
    }

    public Optional<Cliente> buscarPorId(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT " + COLUMNS + " FROM cliente WHERE id_cliente = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    public void insertar(Cliente cliente) throws SQLException {
        String sql = "INSERT INTO cliente (tipo_identificacion, numero_identificacion, nombres, apellidos, telefono, correo, direccion) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            asignar(statement, cliente);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) cliente.setIdCliente(keys.getInt(1));
            }
        }
    }

    public void actualizar(Cliente cliente) throws SQLException {
        String sql = "UPDATE cliente SET tipo_identificacion = ?, numero_identificacion = ?, nombres = ?, apellidos = ?, telefono = ?, correo = ?, direccion = ? WHERE id_cliente = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            asignar(statement, cliente);
            statement.setInt(8, cliente.getIdCliente());
            if (statement.executeUpdate() == 0) throw new SQLException("El cliente ya no existe.", "02000");
        }
    }

    public boolean tieneOperaciones(int id) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM alquiler WHERE id_cliente = ?) OR EXISTS (SELECT 1 FROM venta WHERE id_cliente = ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setInt(2, id);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getBoolean(1);
            }
        }
    }

    public void eliminar(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM cliente WHERE id_cliente = ?")) {
            statement.setInt(1, id);
            if (statement.executeUpdate() == 0) throw new SQLException("El cliente ya no existe.", "02000");
        }
    }

    private void asignar(PreparedStatement statement, Cliente cliente) throws SQLException {
        statement.setString(1, cliente.getTipoIdentificacion());
        statement.setString(2, cliente.getNumeroIdentificacion());
        statement.setString(3, cliente.getNombres());
        statement.setString(4, cliente.getApellidos());
        statement.setString(5, nuloSiVacio(cliente.getTelefono()));
        statement.setString(6, nuloSiVacio(cliente.getCorreo()));
        statement.setString(7, nuloSiVacio(cliente.getDireccion()));
    }

    private String nuloSiVacio(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private Cliente mapear(ResultSet result) throws SQLException {
        return new Cliente(result.getInt("id_cliente"), result.getString("tipo_identificacion"),
                result.getString("numero_identificacion"), result.getString("nombres"),
                result.getString("apellidos"), result.getString("telefono"),
                result.getString("correo"), result.getString("direccion"));
    }
}
