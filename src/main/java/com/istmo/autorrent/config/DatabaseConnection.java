package com.istmo.autorrent.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class DatabaseConnection {
    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String url = getRequiredEnvironmentVariable("DB_URL");
        String user = getRequiredEnvironmentVariable("DB_USER");
        String password = getRequiredEnvironmentVariable("DB_PASSWORD");
        return DriverManager.getConnection(url, user, password);
    }

    public static String getConfiguredValue(String name) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? loadDotEnv().get(name) : value;
    }

    private static String getRequiredEnvironmentVariable(String name) {
        String value = getConfiguredValue(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Falta definir la variable de entorno " + name + ".");
        }
        return value;
    }

    private static Map<String, String> loadDotEnv() {
        Path envFile = Path.of(".env");
        Map<String, String> values = new HashMap<>();
        if (!Files.isRegularFile(envFile)) {
            return values;
        }

        try {
            for (String line : Files.readAllLines(envFile)) {
                String entry = line.trim();
                if (entry.isEmpty() || entry.startsWith("#")) {
                    continue;
                }
                int separator = entry.indexOf('=');
                if (separator < 1) {
                    continue;
                }
                String key = entry.substring(0, separator).trim();
                String value = entry.substring(separator + 1).trim();
                if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                values.put(key, value);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("No se pudo leer el archivo .env.", exception);
        }
        return values;
    }
}
