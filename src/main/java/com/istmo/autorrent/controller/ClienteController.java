package com.istmo.autorrent.controller;

import com.istmo.autorrent.dao.ClienteDAO;
import com.istmo.autorrent.model.Cliente;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.service.ClienteService;
import com.istmo.autorrent.view.ClienteView;

import javax.swing.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class ClienteController {
    private final SesionUsuario session;
    private final ClienteService service;
    private final ClienteView view;

    public ClienteController(SesionUsuario session) {
        ControlAcceso.exigirPermiso(session, ControlAcceso.Permiso.CLIENTES);
        this.session = session;
        service = new ClienteService(new ClienteDAO());
        view = new ClienteView();
        conectarEventos();
        actualizar();
    }

    private void conectarEventos() {
        view.newButton().addActionListener(event -> view.startNew());
        view.detailButton().addActionListener(event -> view.showDetail());
        view.saveButton().addActionListener(event -> guardar());
        view.editButton().addActionListener(event -> {
            if (view.selectedCliente() != null) view.startEdit();
        });
        view.deleteButton().addActionListener(event -> eliminar());
        view.clearButton().addActionListener(event -> view.showList());
        view.refreshButton().addActionListener(event -> actualizar());
        view.searchButton().addActionListener(event -> actualizar());
        view.searchField().addActionListener(event -> actualizar());
    }

    private void actualizar() { actualizar(null); }

    private void actualizar(Runnable afterRefresh) {
        String filtro = view.searchText();
        view.showList();
        ejecutar(() -> service.buscar(session, filtro), clientes -> {
            view.setClientes(clientes);
            if (afterRefresh != null) afterRefresh.run();
        });
    }

    private void guardar() {
        Cliente cliente = view.readCliente();
        boolean nuevo = cliente.getIdCliente() == 0;
        ejecutar(() -> service.guardar(session, cliente), guardado -> {
                    actualizar(() -> JOptionPane.showMessageDialog(view,
                            "Cliente " + (nuevo ? "creado" : "actualizado") + " correctamente."));
                });
    }

    private void eliminar() {
        Cliente cliente = view.selectedCliente();
        if (cliente == null) {
            JOptionPane.showMessageDialog(view, "Selecciona un cliente para eliminar.", "Cliente requerido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirmation = JOptionPane.showConfirmDialog(view,
                "¿Eliminar al cliente " + cliente.getNombres() + " " + cliente.getApellidos() + "?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmation != JOptionPane.YES_OPTION) return;

        ejecutar(() -> {
            service.eliminar(session, cliente.getIdCliente());
            return null;
        }, ignored -> {
            actualizar(() -> JOptionPane.showMessageDialog(view, "Cliente eliminado correctamente."));
        });
    }

    private <T> void ejecutar(Callable<T> operation, Consumer<T> success) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                if (!view.isDisplayable()) return;
                try {
                    success.accept(get());
                } catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof ClienteService.ClienteException businessError) {
                        JOptionPane.showMessageDialog(view, businessError.getMessage(), "No se pudo completar la operación", JOptionPane.WARNING_MESSAGE);
                    } else if (cause instanceof SecurityException securityError) {
                        JOptionPane.showMessageDialog(view, securityError.getMessage(), "Acceso denegado", JOptionPane.ERROR_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(view,
                                "Ocurrió un error al acceder a la base de datos. Verifica la conexión e inténtalo de nuevo.",
                                "Error de base de datos", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        }.execute();
    }
    public ClienteView view() { return view; }

}
