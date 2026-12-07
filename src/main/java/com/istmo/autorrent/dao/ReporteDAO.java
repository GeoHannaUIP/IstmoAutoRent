package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.FiltroReporte;
import com.istmo.autorrent.model.ResultadoReporte;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class ReporteDAO {
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    public ResultadoReporte alquileres(FiltroReporte filtro) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT placa, cliente, fecha_inicio, fecha_fin, estado, "
                + "tarifa_diaria FROM vw_alquileres_detalle WHERE 1 = 1");
        agregarFechas(sql, "fecha_inicio", filtro);
        if (!filtro.placa().isBlank()) sql.append(" AND placa LIKE ?");
        if (!filtro.estado().isBlank()) sql.append(" AND estado = ?");
        sql.append(" ORDER BY fecha_inicio DESC");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = fijarFechas(statement, filtro);
            if (!filtro.placa().isBlank()) statement.setString(index++, "%" + filtro.placa() + "%");
            if (!filtro.estado().isBlank()) statement.setString(index, filtro.estado());
            try (ResultSet result = statement.executeQuery()) {
                return leer(result, new String[]{"Placa", "Cliente", "Inicio", "Fin", "Estado", "Tarifa diaria"},
                        new int[]{5}, new int[]{4}, row -> new String[]{row.getString("placa"),
                                row.getString("cliente"), fecha(row, "fecha_inicio"), fecha(row, "fecha_fin"),
                                estado(row.getString("estado")), row.getBigDecimal("tarifa_diaria").toPlainString()});
            }
        }
    }

    public ResultadoReporte ventas(FiltroReporte filtro) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT fecha_venta, placa, vehiculo, cliente, empleado, "
                + "precio_venta FROM vw_ventas_detalle WHERE 1 = 1");
        agregarFechas(sql, "fecha_venta", filtro);
        if (!filtro.placa().isBlank()) sql.append(" AND placa LIKE ?");
        if (!filtro.cliente().isBlank()) sql.append(" AND cliente LIKE ?");
        sql.append(" ORDER BY fecha_venta DESC");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = fijarFechas(statement, filtro);
            if (!filtro.placa().isBlank()) statement.setString(index++, "%" + filtro.placa() + "%");
            if (!filtro.cliente().isBlank()) statement.setString(index, "%" + filtro.cliente() + "%");
            try (ResultSet result = statement.executeQuery()) {
                return leer(result, new String[]{"Fecha", "Placa", "Vehículo", "Cliente", "Empleado", "Precio"},
                        new int[]{5}, new int[]{}, row -> new String[]{fecha(row, "fecha_venta"),
                                row.getString("placa"), row.getString("vehiculo"), row.getString("cliente"),
                                row.getString("empleado"), row.getBigDecimal("precio_venta").toPlainString()});
            }
        }
    }

    public ResultadoReporte disponibilidad(FiltroReporte filtro) throws SQLException {
        String[] columns = {"Placa", "Vehículo", "Año", "Color", "Kilometraje"};
        RowReader reader = row -> new String[]{row.getString("placa"), row.getString("vehiculo"),
                row.getString("anio"), row.getString("color"), row.getString("kilometraje_actual")};
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (filtro.rango()) {
                try (CallableStatement statement = connection.prepareCall("{CALL sp_vehiculos_disponibles(?, ?)}")) {
                    statement.setTimestamp(1, Timestamp.valueOf(filtro.inicio()));
                    statement.setTimestamp(2, Timestamp.valueOf(filtro.fin()));
                    try (ResultSet result = statement.executeQuery()) {
                        return leer(result, columns, new int[]{2, 4}, new int[]{}, reader);
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT placa, vehiculo, anio, color, kilometraje_actual FROM vw_vehiculos_disponibles_hoy");
                 ResultSet result = statement.executeQuery()) {
                return leer(result, columns, new int[]{2, 4}, new int[]{}, reader);
            }
        }
    }

    public ResultadoReporte costosTaller(FiltroReporte filtro) throws SQLException {
        String[] columns = {"N.º orden", "Apertura", "Estado", "Placa", "Vehículo", "Costo de mano de obra"};
        RowReader reader = row -> new String[]{row.getString("id_orden"), fecha(row, "fecha_apertura"),
                estado(row.getString("estado")), row.getString("placa"), row.getString("vehiculo"),
                row.getBigDecimal("costo_total_mano_obra").toPlainString()};
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (filtro.rango()) {
                try (CallableStatement statement = connection.prepareCall("{CALL sp_costos_taller_rango(?, ?)}")) {
                    statement.setDate(1, Date.valueOf(filtro.desde()));
                    statement.setDate(2, Date.valueOf(filtro.hasta()));
                    try (ResultSet result = statement.executeQuery()) {
                        return leer(result, columns, new int[]{0, 5}, new int[]{2}, reader);
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT id_orden, fecha_apertura, estado, placa, vehiculo, costo_total_mano_obra "
                            + "FROM vw_costos_taller ORDER BY fecha_apertura DESC");
                 ResultSet result = statement.executeQuery()) {
                return leer(result, columns, new int[]{0, 5}, new int[]{2}, reader);
            }
        }
    }

    private void agregarFechas(StringBuilder sql, String column, FiltroReporte filtro) {
        if (filtro.desde() != null) sql.append(" AND ").append(column).append(" >= ?");
        if (filtro.hasta() != null) sql.append(" AND ").append(column).append(" < ?");
    }

    private int fijarFechas(PreparedStatement statement, FiltroReporte filtro) throws SQLException {
        int index = 1;
        if (filtro.desde() != null) statement.setTimestamp(index++, Timestamp.valueOf(filtro.desde().atStartOfDay()));
        if (filtro.hasta() != null) statement.setTimestamp(index++,
                Timestamp.valueOf(filtro.hasta().plusDays(1).atStartOfDay()));
        return index;
    }

    private ResultadoReporte leer(ResultSet result, String[] columns, int[] amounts, int[] states,
                                  RowReader reader) throws SQLException {
        List<String[]> rows = new ArrayList<>();
        while (result.next()) rows.add(reader.read(result));
        return new ResultadoReporte(columns, rows, amounts, states);
    }

    private String fecha(ResultSet row, String column) throws SQLException {
        Timestamp value = row.getTimestamp(column);
        return value == null ? "—" : FECHA_HORA.format(value.toLocalDateTime());
    }

    private String estado(String value) {
        return switch (value) {
            case "reservado" -> "Reservado";
            case "activo" -> "Activo";
            case "finalizado" -> "Finalizado";
            case "cancelado" -> "Cancelado";
            case "abierta" -> "Abierta";
            case "diagnostico" -> "Diagnóstico";
            case "en_proceso" -> "En proceso";
            case "finalizada" -> "Finalizada";
            default -> value;
        };
    }

    @FunctionalInterface private interface RowReader {
        String[] read(ResultSet row) throws SQLException;
    }
}
