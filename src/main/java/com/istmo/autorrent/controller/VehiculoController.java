package com.istmo.autorrent.controller;

import com.istmo.autorrent.dao.VehiculoDAO;
import com.istmo.autorrent.model.Marca;
import com.istmo.autorrent.model.ModeloVehiculo;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.model.Vehiculo;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.service.VehiculoService;
import com.istmo.autorrent.view.VehiculoView;

import javax.swing.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class VehiculoController {
    private final SesionUsuario session;
    private final VehiculoService service;
    private final VehiculoView view;
    private int operacionesPendientes;

    public VehiculoController(SesionUsuario session) {
        ControlAcceso.exigirPermiso(session, ControlAcceso.Permiso.VEHICULOS);
        this.session = session;
        service = new VehiculoService(new VehiculoDAO());
        view = new VehiculoView(ControlAcceso.puedeModificarVehiculos(session));
        view.newButton().setEnabled(false);
        conectarEventos();
        cargarInicial();
    }

    private void conectarEventos() {
        view.newButton().addActionListener(event -> view.startNew());
        view.saveButton().addActionListener(event -> guardar());
        view.editButton().addActionListener(event -> {
            if (view.selectedVehiculo() != null) view.startEdit();
        });
        view.deleteButton().addActionListener(event -> eliminar());
        view.viewButton().addActionListener(event -> view.showDetails());
        view.clearButton().addActionListener(event -> view.cancelForm());
        view.refreshButton().addActionListener(event -> actualizar());
        view.searchButton().addActionListener(event -> actualizar());
        view.searchField().addActionListener(event -> actualizar());
    }

    private void cargarInicial() {
        String filter = view.searchText();
        ejecutar(() -> new DatosIniciales(service.listarMarcas(session), service.listarModelos(session),
                        service.buscar(session, filter)), data -> {
                    view.setCatalogs(data.marcas(), data.modelos());
                    view.setVehiculos(data.vehiculos());
                });
    }

    private void actualizar() { actualizar(null); }

    private void actualizar(Runnable afterRefresh) {
        view.showList();
        String filter = view.searchText();
        ejecutar(() -> service.buscar(session, filter), vehicles -> {
            view.setVehiculos(vehicles);
            if (afterRefresh != null) afterRefresh.run();
        });
    }

    private void guardar() {
        Vehiculo vehicle;
        try {
            vehicle = view.readVehiculo();
        } catch (IllegalArgumentException exception) {
            return;
        }
        boolean isNew = vehicle.getIdVehiculo() == 0;
        ejecutar(() -> service.guardar(session, vehicle), saved -> {
            actualizar(() -> JOptionPane.showMessageDialog(view,
                    "Vehículo " + (isNew ? "creado" : "actualizado") + " correctamente."));
        });
    }

    private void eliminar() {
        Vehiculo selected = view.selectedVehiculo();
        if (selected == null) {
            JOptionPane.showMessageDialog(view, "Selecciona un vehículo para eliminar.", "Vehículo requerido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirmation = JOptionPane.showConfirmDialog(view,
                "¿Eliminar el vehículo con placa " + selected.getPlaca() + "?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmation != JOptionPane.YES_OPTION) return;

        ejecutar(() -> service.eliminar(session, selected.getIdVehiculo()), deleted -> {
            if (deleted) {
                actualizar();
                JOptionPane.showMessageDialog(view, "Vehículo eliminado correctamente.");
                return;
            }
            int inactivate = JOptionPane.showConfirmDialog(view,
                    "Este vehículo está relacionado con alquileres, ventas u órdenes de trabajo y no se puede eliminar. ¿Cambiar su estado a inactivo?",
                    "Vehículo relacionado", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (inactivate == JOptionPane.YES_OPTION) {
                ejecutar(() -> {
                    service.marcarInactivo(session, selected.getIdVehiculo());
                    return null;
                }, ignored -> {
                    actualizar();
                    JOptionPane.showMessageDialog(view, "El vehículo se conservó y su estado cambió a Inactivo.");
                });
            }
        });
    }

    private <T> void ejecutar(Callable<T> operation, Consumer<T> success) {
        operacionesPendientes++;
        view.newButton().setEnabled(false);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                operacionesPendientes--;
                if (!view.isDisplayable()) return;
                try {
                    success.accept(get());
                } catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof VehiculoService.VehiculoException businessError) {
                        if (!view.showServiceError(businessError.getMessage()))
                            JOptionPane.showMessageDialog(view, businessError.getMessage(), "No se pudo completar la operación", JOptionPane.WARNING_MESSAGE);
                    } else if (cause instanceof SecurityException securityError) {
                        JOptionPane.showMessageDialog(view, securityError.getMessage(), "Acceso denegado", JOptionPane.ERROR_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(view,
                                "Ocurrió un error al consultar la base de datos. Verifica la conexión y que las tablas de vehículos existan.",
                                "Error de base de datos", JOptionPane.ERROR_MESSAGE);
                    }
                } finally {
                    view.newButton().setEnabled(operacionesPendientes == 0
                            && ControlAcceso.puedeModificarVehiculos(session));
                }
            }
        }.execute();
    }

    private record DatosIniciales(List<Marca> marcas, List<ModeloVehiculo> modelos, List<Vehiculo> vehiculos) {
    }
    public VehiculoView view() { return view; }

}
