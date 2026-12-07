package com.istmo.autorrent.controller;

import com.istmo.autorrent.model.*;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.service.OrdenTrabajoService;
import com.istmo.autorrent.service.ServicioTallerService;
import com.istmo.autorrent.view.OrdenTrabajoView;
import javax.swing.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class OrdenTrabajoController {
    private final SesionUsuario sesion;
    private final OrdenTrabajoService service = new OrdenTrabajoService();
    private final ServicioTallerService servicios = new ServicioTallerService();
    private final OrdenTrabajoView view = new OrdenTrabajoView();
    private boolean ocupado;

    public OrdenTrabajoController(SesionUsuario sesion) {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.ORDENES_TRABAJO);
        this.sesion = sesion;
        view.buscarButton().addActionListener(event -> buscar());
        view.actualizarButton().addActionListener(event -> refrescar());
        view.refrescarVehiculosButton().addActionListener(event -> cargarVehiculos());
        view.refrescarServiciosButton().addActionListener(event -> cargarServicios());
        view.abrirButton().addActionListener(event -> abrir());
        view.nuevaButton().addActionListener(event -> view.startNew());
        view.detalleButton().addActionListener(event -> view.showDetail());
        view.volverDetalleButton().addActionListener(event -> view.showList());
        view.volverFormularioButton().addActionListener(event -> view.showList());
        view.onSelectionChange(() -> {
            OrdenTrabajo orden = view.selectedOrden();
            if (orden != null) cargarDetalles(orden.id());
        });
        view.guardarDiagnosticoButton().addActionListener(event -> guardarDiagnostico());
        view.avanzarButton().addActionListener(event -> avanzar());
        view.cancelarButton().addActionListener(event -> cancelar());
        view.agregarButton().addActionListener(event -> agregar());
        view.nuevaOrden();
        refrescar();
    }

    private void refrescar() {
        LocalDate fecha;
        try { fecha = view.filtroFecha(); }
        catch (RuntimeException exception) { aviso("Usa una fecha de apertura válida (AAAA-MM-DD)."); return; }
        String placa = view.filtroPlaca(); String estado = view.filtroEstado();
        ejecutar(() -> new Datos(service.buscar(sesion, placa, estado, fecha), service.listarDisponibles(sesion),
                servicios.listar(sesion)), data -> {
            view.setOrdenes(data.ordenes()); view.setVehiculos(data.vehiculos()); view.setServicios(data.servicios());
            view.showList();
        });
    }

    private void buscar() {
        LocalDate fecha;
        try { fecha = view.filtroFecha(); }
        catch (RuntimeException exception) { aviso("Usa una fecha de apertura válida (AAAA-MM-DD)."); return; }
        String placa = view.filtroPlaca(); String estado = view.filtroEstado();
        ejecutar(() -> service.buscar(sesion, placa, estado, fecha), items -> {
            view.setOrdenes(items);
            view.showList();
        });
    }

    private void cargarVehiculos() { ejecutar(() -> service.listarDisponibles(sesion), view::setVehiculos); }
    private void cargarServicios() { ejecutar(() -> servicios.listar(sesion), view::setServicios); }

    private void abrir() {
        VehiculoOpcion vehiculo = view.selectedVehiculo();
        if (vehiculo == null) { aviso("Selecciona un vehículo disponible."); return; }
        String problema = view.problema(); String diagnostico = view.diagnostico();
        ejecutar(() -> { service.abrir(sesion, vehiculo.id(), problema, diagnostico); return null; }, ignored -> {
            view.nuevaOrden(); view.showList(); refrescar();
        });
    }

    private void guardarDiagnostico() {
        OrdenTrabajo orden = view.selectedOrden();
        if (orden == null) { aviso("Selecciona una orden."); return; }
        String diagnostico = view.diagnostico();
        ejecutar(() -> { service.actualizarDiagnostico(sesion, orden.id(), diagnostico); return null; }, ignored -> buscar());
    }

    private void avanzar() {
        OrdenTrabajo orden = view.selectedOrden();
        if (orden == null) { aviso("Selecciona una orden."); return; }
        String destino = switch (orden.estado()) {
            case "abierta" -> "diagnostico";
            case "diagnostico" -> "en_proceso";
            case "en_proceso" -> "finalizada";
            default -> "";
        };
        if (destino.isEmpty()) { aviso("La orden ya está cerrada."); return; }
        if ("finalizada".equals(destino) && JOptionPane.showConfirmDialog(view, "¿Finalizar esta orden?", "Confirmar",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        ejecutar(() -> { service.cambiarEstado(sesion, orden, destino); return null; }, ignored -> refrescar());
    }

    private void cancelar() {
        OrdenTrabajo orden = view.selectedOrden();
        if (orden == null) { aviso("Selecciona una orden."); return; }
        if (JOptionPane.showConfirmDialog(view, "¿Cancelar esta orden? Se conservará en el historial.", "Confirmar",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        ejecutar(() -> { service.cambiarEstado(sesion, orden, "cancelada"); return null; }, ignored -> refrescar());
    }

    private void agregar() {
        OrdenTrabajo orden = view.selectedOrden(); ServicioTaller servicio = view.selectedServicio();
        if (orden == null || servicio == null) { aviso("Selecciona una orden y un servicio."); return; }
        BigDecimal cantidad; BigDecimal costo;
        try { cantidad = view.cantidad(); costo = view.costo(); }
        catch (NumberFormatException exception) { aviso("Ingresa cantidad y costo numéricos válidos."); return; }
        ejecutar(() -> {
            service.agregarDetalle(sesion, orden.id(), servicio.id(), cantidad, costo);
            return service.detalles(sesion, orden.id());
        }, items -> view.setDetalles(orden.id(), items));
    }

    public void cargarDetalles(int idOrden) {
        ejecutar(() -> service.detalles(sesion, idOrden), items -> view.setDetalles(idOrden, items));
    }

    private void aviso(String mensaje) { JOptionPane.showMessageDialog(view, mensaje, "Taller", JOptionPane.WARNING_MESSAGE); }

    private <T> void ejecutar(Callable<T> tarea, Consumer<T> exito) {
        if (ocupado) return;
        ocupado = true;
        view.agregarButton().setEnabled(false);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return tarea.call(); }
            @Override protected void done() {
                if (!view.isDisplayable()) return;
                ocupado = false;
                view.agregarButton().setEnabled(true);
                try { exito.accept(get()); }
                catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    aviso(cause instanceof TallerException || cause instanceof SecurityException ? cause.getMessage()
                            : "No se pudo completar la operación. Verifica la conexión y actualiza los datos.");
                    
                }
            }
        }.execute();
    }

    private record Datos(java.util.List<OrdenTrabajo> ordenes, java.util.List<VehiculoOpcion> vehiculos,
                         java.util.List<ServicioTaller> servicios) { }
    public OrdenTrabajoView view() { return view; }

}
