package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.ResumenInicio.Pendiente;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class InicioDAO {
    public long contarAlquileresActivos() throws SQLException {
        return contar("SELECT COUNT(*) FROM alquiler WHERE estado='activo'");
    }

    public long contarOrdenesAbiertas() throws SQLException {
        return contar("SELECT COUNT(*) FROM orden_trabajo WHERE estado IN ('abierta','diagnostico','en_proceso')");
    }

    public List<Pendiente> proximasDevoluciones() throws SQLException {
        String sql = "SELECT v.placa, CONCAT(c.nombres, ' ', c.apellidos) referencia, a.fecha_fin fecha "
                + "FROM alquiler a JOIN vehiculo v ON v.id_vehiculo=a.id_vehiculo "
                + "JOIN cliente c ON c.id_cliente=a.id_cliente "
                + "WHERE a.estado='activo' AND a.fecha_fin >= CURRENT_TIMESTAMP "
                + "ORDER BY a.fecha_fin ASC, a.id_alquiler ASC LIMIT 8";
        List<Pendiente> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) rows.add(new Pendiente(result.getString("placa"),
                    result.getString("referencia"), result.getTimestamp("fecha").toLocalDateTime(), ""));
        }
        return rows;
    }

    public List<Pendiente> ordenesEnCurso() throws SQLException {
        String sql = "SELECT v.placa, CONCAT(ma.nombre, ' ', mo.nombre) referencia, "
                + "o.fecha_apertura fecha, o.estado "
                + "FROM orden_trabajo o JOIN vehiculo v ON v.id_vehiculo=o.id_vehiculo "
                + "JOIN modelo mo ON mo.id_modelo=v.id_modelo JOIN marca ma ON ma.id_marca=mo.id_marca "
                + "WHERE o.estado IN ('abierta','diagnostico','en_proceso') "
                + "ORDER BY o.fecha_apertura ASC, o.id_orden ASC LIMIT 8";
        List<Pendiente> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) rows.add(new Pendiente(result.getString("placa"),
                    result.getString("referencia"), result.getTimestamp("fecha").toLocalDateTime(),
                    etiqueta(result.getString("estado"))));
        }
        return rows;
    }

    private long contar(String sql) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getLong(1);
        }
    }

    private String etiqueta(String estado) {
        return switch (estado) {
            case "abierta" -> "Abierta";
            case "diagnostico" -> "Diagnóstico";
            default -> "En proceso";
        };
    }
}
