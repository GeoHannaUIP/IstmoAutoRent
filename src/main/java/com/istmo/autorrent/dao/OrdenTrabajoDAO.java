package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class OrdenTrabajoDAO {
    private static final String ACTIVAS = "('abierta','diagnostico','en_proceso')";

    public List<OrdenTrabajo> buscar(String placa, String estado, LocalDate fecha) throws SQLException {
        String sql = "SELECT o.*, v.placa, CONCAT(ma.nombre, ' ', mo.nombre) vehiculo, "
                + "CONCAT(e.nombres, ' ', e.apellidos) responsable, COALESCE(d.total, 0) total "
                + "FROM orden_trabajo o JOIN vehiculo v ON v.id_vehiculo=o.id_vehiculo "
                + "JOIN modelo mo ON mo.id_modelo=v.id_modelo JOIN marca ma ON ma.id_marca=mo.id_marca "
                + "JOIN empleado e ON e.id_empleado=o.id_empleado_responsable "
                + "LEFT JOIN (SELECT id_orden, SUM(cantidad*costo_unitario_mano_obra) total "
                + "FROM detalle_orden_trabajo GROUP BY id_orden) d ON d.id_orden=o.id_orden "
                + "WHERE v.placa LIKE ? AND (?='' OR o.estado=?) "
                + "AND (? IS NULL OR (o.fecha_apertura>=? AND o.fecha_apertura<?)) "
                + "ORDER BY o.fecha_apertura DESC, o.id_orden DESC";
        List<OrdenTrabajo> ordenes = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "%" + placa + "%");
            statement.setString(2, estado);
            statement.setString(3, estado);
            Date dia = fecha == null ? null : Date.valueOf(fecha);
            statement.setDate(4, dia);
            statement.setDate(5, dia);
            statement.setDate(6, fecha == null ? null : Date.valueOf(fecha.plusDays(1)));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) ordenes.add(new OrdenTrabajo(result.getInt("id_orden"), result.getInt("id_vehiculo"),
                        result.getString("placa"), result.getString("vehiculo"), result.getString("responsable"),
                        result.getTimestamp("fecha_apertura").toLocalDateTime(),
                        result.getTimestamp("fecha_cierre") == null ? null : result.getTimestamp("fecha_cierre").toLocalDateTime(),
                        result.getString("descripcion_problema"), result.getString("diagnostico"),
                        result.getString("estado"), result.getBigDecimal("total")));
            }
        }
        return ordenes;
    }

    public List<VehiculoOpcion> listarDisponibles() throws SQLException {
        String sql = "SELECT v.id_vehiculo, v.placa, CONCAT(ma.nombre, ' ', mo.nombre, "
                + "CASE WHEN EXISTS (SELECT 1 FROM alquiler a WHERE a.id_vehiculo=v.id_vehiculo AND a.estado='reservado') "
                + "THEN ' - Reserva pendiente' WHEN EXISTS (SELECT 1 FROM alquiler a WHERE a.id_vehiculo=v.id_vehiculo "
                + "AND a.estado='activo') THEN ' - Alquiler activo' ELSE '' END) descripcion "
                + "FROM vehiculo v JOIN modelo mo ON mo.id_modelo=v.id_modelo JOIN marca ma ON ma.id_marca=mo.id_marca "
                + "WHERE v.estado='disponible' AND NOT EXISTS (SELECT 1 FROM orden_trabajo o "
                + "WHERE o.id_vehiculo=v.id_vehiculo AND o.estado IN " + ACTIVAS + ") ORDER BY v.placa";
        List<VehiculoOpcion> vehiculos = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) vehiculos.add(new VehiculoOpcion(result.getInt(1), result.getString(2), result.getString(3)));
        }
        return vehiculos;
    }

    public List<DetalleOrdenTrabajo> detalles(int idOrden) throws SQLException {
        String sql = "SELECT d.id_detalle, s.nombre, d.cantidad, d.costo_unitario_mano_obra "
                + "FROM detalle_orden_trabajo d JOIN servicio_taller s ON s.id_servicio=d.id_servicio "
                + "WHERE d.id_orden=? ORDER BY d.id_detalle";
        List<DetalleOrdenTrabajo> detalles = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idOrden);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) detalles.add(new DetalleOrdenTrabajo(result.getInt(1), result.getString(2),
                        result.getBigDecimal(3), result.getBigDecimal(4)));
            }
        }
        return detalles;
    }

    public void abrir(int idVehiculo, int idUsuario, String problema, String diagnostico) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);
            try {
                String estado = bloquearVehiculo(connection, idVehiculo);
                String alquiler = alquilerPendiente(connection, idVehiculo);
                if (alquiler != null) throw new TallerException("El vehículo tiene un alquiler " + alquiler + ". Atiende primero la reserva o el alquiler.");
                if (tieneOrdenActiva(connection, idVehiculo)) throw new TallerException("El vehículo ya tiene una orden de trabajo abierta.");
                if (!"disponible".equals(estado)) throw new TallerException("El vehículo ya no está disponible. Actualiza la lista.");
                int idEmpleado = empleadoDeSesion(connection, idUsuario);
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO orden_trabajo (id_vehiculo,id_empleado_responsable,fecha_apertura,descripcion_problema,diagnostico,estado) "
                                + "VALUES (?,?,?,?,?,'abierta')")) {
                    statement.setInt(1, idVehiculo);
                    statement.setInt(2, idEmpleado);
                    statement.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                    statement.setString(4, problema);
                    statement.setString(5, diagnostico);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE vehiculo SET estado='en_taller' WHERE id_vehiculo=? AND estado='disponible'")) {
                    statement.setInt(1, idVehiculo);
                    if (statement.executeUpdate() != 1) throw new TallerException("El vehículo cambió de estado; no se abrió la orden.");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) { connection.rollback(); throw exception; }
        }
    }

    public void actualizarDiagnostico(int idOrden, String diagnostico) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(
                "UPDATE orden_trabajo SET diagnostico=? WHERE id_orden=? AND estado IN " + ACTIVAS)) {
            statement.setString(1, diagnostico);
            statement.setInt(2, idOrden);
            if (statement.executeUpdate() != 1) throw new TallerException("La orden está cerrada o ya no existe.");
        }
    }

    public void agregarDetalle(int idOrden, int idServicio, BigDecimal cantidad, BigDecimal costo) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement lock = connection.prepareStatement("SELECT estado FROM orden_trabajo WHERE id_orden=? FOR UPDATE")) {
                    lock.setInt(1, idOrden);
                    try (ResultSet result = lock.executeQuery()) {
                        if (!result.next() || !estadoActivo(result.getString(1))) throw new TallerException("La orden está cerrada o ya no existe.");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO detalle_orden_trabajo (id_orden,id_servicio,cantidad,costo_unitario_mano_obra) VALUES (?,?,?,?)")) {
                    statement.setInt(1, idOrden);
                    statement.setInt(2, idServicio);
                    statement.setBigDecimal(3, cantidad);
                    statement.setBigDecimal(4, costo);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) { connection.rollback(); throw exception; }
        }
    }

    public void cambiarEstado(int idOrden, String origen, String destino) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);
            try {
                int idVehiculo;
                try (PreparedStatement statement = connection.prepareStatement("SELECT id_vehiculo FROM orden_trabajo WHERE id_orden=?")) {
                    statement.setInt(1, idOrden);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new TallerException("La orden ya no existe.");
                        idVehiculo = result.getInt(1);
                    }
                }
                bloquearVehiculo(connection, idVehiculo);
                try (PreparedStatement lock = connection.prepareStatement("SELECT estado FROM orden_trabajo WHERE id_orden=? FOR UPDATE")) {
                    lock.setInt(1, idOrden);
                    try (ResultSet result = lock.executeQuery()) {
                        if (!result.next() || !origen.equals(result.getString(1)))
                            throw new TallerException("La orden cambió de estado. Actualiza la tabla.");
                    }
                }
                boolean cerrar = "finalizada".equals(destino) || "cancelada".equals(destino);
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE orden_trabajo SET estado=?, fecha_cierre=CASE WHEN ? THEN CURRENT_TIMESTAMP ELSE NULL END "
                                + "WHERE id_orden=? AND estado=?")) {
                    statement.setString(1, destino);
                    statement.setBoolean(2, cerrar);
                    statement.setInt(3, idOrden);
                    statement.setString(4, origen);
                    if (statement.executeUpdate() != 1) throw new TallerException("La orden cambió de estado. Actualiza la tabla.");
                }
                if (cerrar && !tieneOrdenActiva(connection, idVehiculo)) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE vehiculo SET estado='disponible' WHERE id_vehiculo=? AND estado='en_taller'")) {
                        statement.setInt(1, idVehiculo);
                        statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) { connection.rollback(); throw exception; }
        }
    }

    private String bloquearVehiculo(Connection connection, int idVehiculo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT estado FROM vehiculo WHERE id_vehiculo=? FOR UPDATE")) {
            statement.setInt(1, idVehiculo);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new TallerException("El vehículo ya no existe.");
                return result.getString(1);
            }
        }
    }

    private String alquilerPendiente(Connection connection, int idVehiculo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT estado FROM alquiler WHERE id_vehiculo=? AND estado IN ('reservado','activo') "
                        + "ORDER BY FIELD(estado,'reservado','activo') LIMIT 1")) {
            statement.setInt(1, idVehiculo);
            try (ResultSet result = statement.executeQuery()) { return result.next() ? result.getString(1) : null; }
        }
    }

    private boolean tieneOrdenActiva(Connection connection, int idVehiculo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM orden_trabajo WHERE id_vehiculo=? AND estado IN " + ACTIVAS + " LIMIT 1")) {
            statement.setInt(1, idVehiculo);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        }
    }

    private int empleadoDeSesion(Connection connection, int idUsuario) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT u.id_empleado FROM usuario u JOIN empleado e ON e.id_empleado=u.id_empleado "
                        + "WHERE u.id_usuario=? AND u.activo=TRUE AND e.activo=TRUE")) {
            statement.setInt(1, idUsuario);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new TallerException("La cuenta o el empleado ya no están activos. Inicia sesión nuevamente.");
                return result.getInt(1);
            }
        }
    }

    private boolean estadoActivo(String estado) {
        return "abierta".equals(estado) || "diagnostico".equals(estado) || "en_proceso".equals(estado);
    }
}
