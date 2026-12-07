package com.istmo.autorrent.dao;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.model.ServicioTaller;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class ServicioTallerDAO {
    public List<ServicioTaller> listar() throws SQLException {
        List<ServicioTaller> servicios = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id_servicio, nombre, categoria, descripcion FROM servicio_taller ORDER BY categoria, nombre");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) servicios.add(new ServicioTaller(result.getInt(1), result.getString(2),
                    result.getString(3), result.getString(4)));
        }
        return servicios;
    }

    public void guardar(ServicioTaller servicio) throws SQLException {
        String sql = servicio.id() == 0
                ? "INSERT INTO servicio_taller (nombre, categoria, descripcion) VALUES (?, ?, ?)"
                : "UPDATE servicio_taller SET nombre = ?, categoria = ?, descripcion = ? WHERE id_servicio = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, servicio.nombre());
            statement.setString(2, servicio.categoria());
            statement.setString(3, servicio.descripcion());
            if (servicio.id() != 0) statement.setInt(4, servicio.id());
            if (statement.executeUpdate() != 1) throw new SQLException("No se encontró el servicio.");
        }
    }
}
