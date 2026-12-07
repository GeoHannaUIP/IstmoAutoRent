package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.Rol;
import com.istmo.autorrent.model.Usuario;
import com.istmo.autorrent.model.UsuarioException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class UsuarioDAO {
    public void verificarAdministrador(int actorId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            exigirAdministrador(connection, actorId);
        }
    }

    public List<Usuario> listar(int actorId) throws SQLException {
        String sql = "SELECT u.id_usuario, u.id_empleado, u.id_rol, "
                + "CONCAT(e.nombres, ' ', e.apellidos) AS empleado, u.nombre_usuario, "
                + "r.nombre AS rol, u.activo, e.activo AS empleado_activo "
                + "FROM usuario u JOIN empleado e ON e.id_empleado = u.id_empleado "
                + "JOIN rol r ON r.id_rol = u.id_rol ORDER BY e.apellidos, e.nombres";
        try (Connection connection = DatabaseConnection.getConnection()) {
            exigirAdministrador(connection, actorId);
            List<Usuario> usuarios = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    usuarios.add(new Usuario(result.getInt("id_usuario"), result.getInt("id_empleado"),
                            result.getInt("id_rol"), result.getString("empleado"),
                            result.getString("nombre_usuario"), result.getString("rol"),
                            result.getBoolean("activo"), result.getBoolean("empleado_activo")));
                }
            }
            return usuarios;
        }
    }

    public List<Rol> roles(int actorId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            exigirAdministrador(connection, actorId);
            List<Rol> roles = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT id_rol, nombre FROM rol WHERE nombre IN ('ADMINISTRADOR','VENDEDOR','TALLER') ORDER BY nombre");
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) roles.add(new Rol(result.getInt("id_rol"), result.getString("nombre")));
            }
            return roles;
        }
    }

    public void crear(int actorId, int empleadoId, int rolId, String username, String hash) throws SQLException {
        transaccion(actorId, connection -> {
            validarRol(connection, rolId);
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT activo FROM empleado WHERE id_empleado = ? FOR UPDATE")) {
                statement.setInt(1, empleadoId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next() || !result.getBoolean(1))
                        throw new UsuarioException("El empleado debe estar activo.");
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO usuario (id_empleado, id_rol, nombre_usuario, contrasena_hash, activo) "
                            + "SELECT ?, ?, ?, ?, TRUE WHERE NOT EXISTS "
                            + "(SELECT 1 FROM usuario WHERE id_empleado = ?)")) {
                statement.setInt(1, empleadoId);
                statement.setInt(2, rolId);
                statement.setString(3, username);
                statement.setString(4, hash);
                statement.setInt(5, empleadoId);
                if (statement.executeUpdate() != 1)
                    throw new UsuarioException("El empleado ya tiene una cuenta.");
            }
        });
    }

    public void cambiarRol(int actorId, int usuarioId, int rolId) throws SQLException {
        transaccion(actorId, connection -> {
            String nuevoRol = validarRol(connection, rolId);
            UsuarioActual actual = cargarActual(connection, usuarioId);
            protegerUltimoAdministrador(connection, actual, !"ADMINISTRADOR".equals(nuevoRol));
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE usuario SET id_rol = ? WHERE id_usuario = ?")) {
                statement.setInt(1, rolId);
                statement.setInt(2, usuarioId);
                statement.executeUpdate();
            }
        });
    }

    public void cambiarEstado(int actorId, int usuarioId, boolean activo) throws SQLException {
        transaccion(actorId, connection -> {
            UsuarioActual actual = cargarActual(connection, usuarioId);
            if (activo && !actual.empleadoActivo())
                throw new UsuarioException("Activa primero al empleado asociado.");
            protegerUltimoAdministrador(connection, actual, !activo);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE usuario SET activo = ? WHERE id_usuario = ?")) {
                statement.setBoolean(1, activo);
                statement.setInt(2, usuarioId);
                statement.executeUpdate();
            }
        });
    }

    public void restablecerContrasena(int actorId, int usuarioId, String hash) throws SQLException {
        transaccion(actorId, connection -> {
            cargarActual(connection, usuarioId);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE usuario SET contrasena_hash = ? WHERE id_usuario = ?")) {
                statement.setString(1, hash);
                statement.setInt(2, usuarioId);
                statement.executeUpdate();
            }
        });
    }

    private void transaccion(int actorId, SqlAction action) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_rol FROM rol WHERE nombre = 'ADMINISTRADOR' FOR UPDATE");
                     ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new UsuarioException("Falta el rol ADMINISTRADOR.");
                }
                exigirAdministrador(connection, actorId);
                action.run(connection);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void exigirAdministrador(Connection connection, int actorId) throws SQLException {
        String sql = "SELECT u.activo, e.activo AS empleado_activo, r.nombre FROM usuario u "
                + "JOIN empleado e ON e.id_empleado = u.id_empleado "
                + "JOIN rol r ON r.id_rol = u.id_rol WHERE u.id_usuario = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, actorId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !result.getBoolean("activo") || !result.getBoolean("empleado_activo")
                        || !"ADMINISTRADOR".equals(result.getString("nombre")))
                    throw new SecurityException("La cuenta ya no tiene permiso de administrador. Inicia sesión de nuevo.");
            }
        }
    }

    private String validarRol(Connection connection, int rolId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT nombre FROM rol WHERE id_rol = ?")) {
            statement.setInt(1, rolId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new UsuarioException("Selecciona un rol válido.");
                String nombre = result.getString(1);
                if (!List.of("ADMINISTRADOR", "VENDEDOR", "TALLER").contains(nombre))
                    throw new UsuarioException("Selecciona un rol admitido por la aplicación.");
                return nombre;
            }
        }
    }

    private UsuarioActual cargarActual(Connection connection, int usuarioId) throws SQLException {
        String sql = "SELECT u.activo, e.activo AS empleado_activo, r.nombre AS rol FROM usuario u "
                + "JOIN empleado e ON e.id_empleado = u.id_empleado "
                + "JOIN rol r ON r.id_rol = u.id_rol WHERE u.id_usuario = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, usuarioId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new UsuarioException("La cuenta ya no existe.");
                return new UsuarioActual(result.getBoolean("activo"),
                        result.getBoolean("empleado_activo"), result.getString("rol"));
            }
        }
    }

    private void protegerUltimoAdministrador(Connection connection, UsuarioActual actual, boolean pierdeAcceso)
            throws SQLException {
        if (!pierdeAcceso || !actual.activo() || !actual.empleadoActivo()
                || !"ADMINISTRADOR".equals(actual.rol())) return;
        String sql = "SELECT COUNT(*) FROM usuario u JOIN empleado e ON e.id_empleado = u.id_empleado "
                + "JOIN rol r ON r.id_rol = u.id_rol WHERE u.activo = TRUE AND e.activo = TRUE "
                + "AND r.nombre = 'ADMINISTRADOR'";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            if (result.getInt(1) <= 1)
                throw new UsuarioException("No puedes quitar el acceso al último administrador activo.");
        }
    }

    private record UsuarioActual(boolean activo, boolean empleadoActivo, String rol) { }

    @FunctionalInterface private interface SqlAction {
        void run(Connection connection) throws SQLException;
    }
}
