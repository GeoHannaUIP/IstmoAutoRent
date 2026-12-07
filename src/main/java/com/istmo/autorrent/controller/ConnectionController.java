package com.istmo.autorrent.controller;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.view.ConnectionView;

import javax.swing.SwingWorker;
import java.sql.Connection;

public final class ConnectionController {
    private final ConnectionView view;

    public ConnectionController(ConnectionView view) {
        this.view = view;
        view.getTestConnectionButton().addActionListener(event -> testConnection());
    }

    private void testConnection() {
        view.setTesting(true);
        view.setStatus("Conectando con MySQL...");

        new SwingWorker<Void, Void>() {
            private Exception failure;

            @Override
            protected Void doInBackground() {
                try (Connection connection = DatabaseConnection.getConnection()) {
                    if (!connection.isValid(5)) {
                        throw new IllegalStateException("MySQL no confirmó la validez de la conexión.");
                    }
                } catch (Exception exception) {
                    failure = exception;
                    exception.printStackTrace();
                }
                return null;
            }

            @Override
            protected void done() {
                view.setTesting(false);
                if (failure == null) {
                    view.setStatus("Conexión exitosa con arrendadora_db.");
                } else {
                    view.setStatus("No se pudo conectar a MySQL. Revisa la configuración y la consola.");
                }
            }
        }.execute();
    }
}
