package com.istmo.autorrent.dao;

import com.istmo.autorrent.model.RespaldoException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class RespaldoDAO {
    public record Objeto(String tipo, String nombre) { }

    public String identificadorServidor(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT @@server_uuid");
             ResultSet result = statement.executeQuery()) {
            if (!result.next()) throw new RespaldoException("No se pudo identificar la instancia MySQL.");
            return result.getString(1);
        }
    }

    public List<Objeto> inventario(Connection connection, String esquema) throws SQLException {
        List<Objeto> objetos = new ArrayList<>();
        agregar(connection, esquema,
                "SELECT table_name FROM information_schema.tables WHERE table_schema=? AND table_type='BASE TABLE'",
                "TABLE", objetos);
        agregar(connection, esquema,
                "SELECT table_name FROM information_schema.tables WHERE table_schema=? AND table_type='VIEW'",
                "VIEW", objetos);
        agregar(connection, esquema,
                "SELECT routine_name FROM information_schema.routines WHERE routine_schema=? AND routine_type='PROCEDURE'",
                "PROCEDURE", objetos);
        agregar(connection, esquema,
                "SELECT routine_name FROM information_schema.routines WHERE routine_schema=? AND routine_type='FUNCTION'",
                "FUNCTION", objetos);
        agregar(connection, esquema,
                "SELECT trigger_name FROM information_schema.triggers WHERE trigger_schema=?",
                "TRIGGER", objetos);
        agregar(connection, esquema,
                "SELECT event_name FROM information_schema.events WHERE event_schema=?",
                "EVENT", objetos);
        return objetos;
    }

    public void exigirEsquemaVacio(Connection connection, String esquema) throws SQLException {
        if (!inventario(connection, esquema).isEmpty())
            throw new RespaldoException("El esquema de prueba no está vacío. Usa uno nuevo y vacío para restaurar.");
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM information_schema.schemata WHERE schema_name=?")) {
            statement.setString(1, esquema);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new RespaldoException("El esquema de prueba no existe. Créalo antes de restaurar.");
            }
        }
    }

    public void verificar(Connection connection, String esquema, List<Objeto> esperados) throws SQLException {
        List<Objeto> actuales = inventario(connection, esquema);
        for (Objeto esperado : esperados) {
            if (!actuales.contains(esperado))
                throw new RespaldoException("La restauración terminó, pero falta " + esperado.tipo() + " " + esperado.nombre()
                        + ". El destino puede haber quedado incompleto.");
        }
    }

    private void agregar(Connection connection, String esquema, String sql, String tipo, List<Objeto> objetos) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, esquema);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) objetos.add(new Objeto(tipo, result.getString(1)));
            }
        }
    }
}
