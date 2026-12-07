package com.istmo.autorrent.controller;

import com.istmo.autorrent.dao.VentaDAO;
import com.istmo.autorrent.model.ClienteOpcion;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.model.VehiculoOpcion;
import com.istmo.autorrent.model.Venta;
import com.istmo.autorrent.model.VentaException;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.service.VentaService;
import com.istmo.autorrent.view.VentaView;

import javax.swing.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class VentaController {
    private final SesionUsuario sesion;
    private final VentaService service;
    private final VentaView view;
    private boolean ocupado;

    public VentaController(SesionUsuario sesion) {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.VENTAS);
        this.sesion = sesion;
        service = new VentaService(new VentaDAO());
        view = new VentaView();
        conectarEventos();
        cargarInicial();
    }

    private void conectarEventos() {
        view.newButton().addActionListener(event -> { if (!ocupado) view.startNew(); });
        view.detailButton().addActionListener(event -> view.showDetail());
        view.buscarButton().addActionListener(event -> actualizarHistorial());
        view.actualizarButton().addActionListener(event -> refrescarTodo());
        view.actualizarVehiculosButton().addActionListener(event -> actualizarDisponibles());
        view.registrarButton().addActionListener(event -> registrar());
        view.filtroField().addActionListener(event -> actualizarHistorial());
    }

    private void cargarInicial() {
        ejecutar("No se pudo cargar el historial de ventas.", () -> new DatosIniciales(service.listarClientes(sesion), service.listarElegibles(sesion),
                service.buscar(sesion, "", null, null)), data -> {
            view.setClientes(data.clientes());
            view.setVehiculos(data.vehiculos());
            view.setVentas(data.ventas());
        });
    }

    private void actualizarHistorial() {
        if (ocupado) return;
        VentaView.Filtros filtros;
        try { filtros = view.readFiltros(); }
        catch (IllegalArgumentException exception) { mostrarValidacion(exception.getMessage()); return; }
        ejecutar("No se pudo actualizar el historial de ventas.",
                () -> service.buscar(sesion, filtros.texto(), filtros.desde(), filtros.hasta()), view::setVentas);
    }

    private void actualizarDisponibles() {
        if (ocupado) return;
        ejecutar("No se pudo actualizar la lista de vehículos disponibles.",
                () -> service.listarElegibles(sesion), view::setVehiculos);
    }

    private void refrescarTodo() { refrescarTodo(null); }

    private void refrescarTodo(Runnable afterRefresh) {
        if (ocupado) return;
        VentaView.Filtros filtros;
        try { filtros = view.readFiltros(); }
        catch (IllegalArgumentException exception) { mostrarValidacion(exception.getMessage()); return; }
        ejecutar("No se pudo actualizar el historial o los vehículos disponibles.",
                () -> new DatosActualizados(service.listarElegibles(sesion),
                service.buscar(sesion, filtros.texto(), filtros.desde(), filtros.hasta())), data -> {
            view.setVehiculos(data.vehiculos());
            view.setVentas(data.ventas());
            view.showList();
            if (afterRefresh != null) afterRefresh.run();
        });
    }

    private void registrar() {
        if (ocupado) return;
        ClienteOpcion cliente = view.selectedCliente();
        VehiculoOpcion vehiculo = view.selectedVehiculo();
        if (cliente == null || vehiculo == null) {
            mostrarValidacion("Selecciona un cliente y un vehículo disponible.");
            return;
        }
        BigDecimal precio;
        try {
            precio = view.readPrecio();
            service.validarPrecio(precio);
        } catch (IllegalArgumentException | VentaException exception) {
            mostrarValidacion(exception.getMessage());
            return;
        }
        if (!view.confirmarRegistro(vehiculo, cliente, precio)) return;
        ejecutar("No se pudo registrar la venta. Los cambios se revirtieron.", () -> {
            service.registrar(sesion, vehiculo.id(), cliente.id(), precio);
            return null;
        }, ignored -> {
            refrescarTodo(() -> JOptionPane.showMessageDialog(view,
                    "Venta registrada y vehículo marcado como Vendido."));
        });
    }

    private void mostrarValidacion(String message) {
        JOptionPane.showMessageDialog(view, message, "Datos inválidos", JOptionPane.WARNING_MESSAGE);
    }

    private <T> void ejecutar(String databaseError, Callable<T> operation, Consumer<T> success) {
        if (ocupado) return;
        ocupado = true;
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operation.call(); }

            @Override protected void done() {
                if (!view.isDisplayable()) return;
                ocupado = false;
                try {
                    success.accept(get());
                } catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof VentaException businessError) {
                        mostrarValidacion(businessError.getMessage());
                    } else if (cause instanceof SecurityException securityError) {
                        JOptionPane.showMessageDialog(view, securityError.getMessage(), "Acceso denegado", JOptionPane.ERROR_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(view,
                                databaseError + " Verifica la conexión y actualiza los datos.",
                                "Error de base de datos", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        }.execute();
    }

    private record DatosIniciales(List<ClienteOpcion> clientes, List<VehiculoOpcion> vehiculos, List<Venta> ventas) { }
    private record DatosActualizados(List<VehiculoOpcion> vehiculos, List<Venta> ventas) { }
    public VentaView view() { return view; }

}
