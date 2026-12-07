package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.Empleado;
import com.istmo.autorrent.model.CredencialUsuario;
import com.istmo.autorrent.model.SesionUsuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class AutenticacionDAO {
    public int contarUsuarios() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM usuario");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    public List<Empleado> obtenerEmpleadosDisponibles() throws SQLException {
        String sql = "SELECT e.id_empleado, e.nombres, e.apellidos FROM empleado e "
                + "WHERE e.activo = TRUE AND NOT EXISTS "
                + "(SELECT 1 FROM usuario u WHERE u.id_empleado = e.id_empleado) "
                + "ORDER BY e.apellidos, e.nombres";
        List<Empleado> empleados = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                empleados.add(new Empleado(result.getInt("id_empleado"),
                        result.getString("nombres"), result.getString("apellidos")));
            }
        }
        return empleados;
    }

    public void crearPrimerAdministrador(Empleado empleado, String nombreUsuario, String hash) throws SQLException {
        String sql = "INSERT INTO usuario (id_empleado, id_rol, nombre_usuario, contrasena_hash, activo) "
                + "SELECT ?, r.id_rol, ?, ?, TRUE FROM rol r "
                + "WHERE r.nombre = 'ADMINISTRADOR' AND NOT EXISTS (SELECT 1 FROM usuario) "
                + "AND EXISTS (SELECT 1 FROM empleado e WHERE e.id_empleado = ? AND e.activo = TRUE)";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, empleado.id());
                statement.setString(2, nombreUsuario);
                statement.setString(3, hash);
                statement.setInt(4, empleado.id());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("No se pudo crear la primera cuenta. Verifica que el rol ADMINISTRADOR exista y que el empleado siga activo.");
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public Optional<CredencialUsuario> buscarUsuario(String nombreUsuario) throws SQLException {
        String sql = "SELECT u.id_usuario, u.nombre_usuario, u.contrasena_hash, u.activo AS usuario_activo, "
                + "e.activo AS empleado_activo, CONCAT(e.nombres, ' ', e.apellidos) AS nombre_visible, r.nombre AS rol "
                + "FROM usuario u JOIN empleado e ON e.id_empleado = u.id_empleado "
                + "JOIN rol r ON r.id_rol = u.id_rol WHERE u.nombre_usuario = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nombreUsuario);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                boolean activo = result.getBoolean("usuario_activo") && result.getBoolean("empleado_activo");
                SesionUsuario sesion = new SesionUsuario(result.getInt("id_usuario"),
                        result.getString("nombre_visible"), result.getString("rol"));
                return Optional.of(new CredencialUsuario(sesion, result.getString("contrasena_hash"), activo));
            }
        }
    }
}
