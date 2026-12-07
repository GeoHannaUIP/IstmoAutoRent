package com.istmo.autorrent.controller;

import com.istmo.autorrent.dao.AlquilerDAO;
import com.istmo.autorrent.model.Alquiler;
import com.istmo.autorrent.model.AlquilerException;
import com.istmo.autorrent.model.ClienteOpcion;
import com.istmo.autorrent.model.EstadoAlquiler;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.service.AlquilerService;
import com.istmo.autorrent.view.AlquilerView;

import javax.swing.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class AlquilerController {
    private final SesionUsuario sesion;
    private final AlquilerService service;
    private final AlquilerView view;
    private boolean ocupado;
    private boolean nuevaReservaPendiente;
    private boolean disponibilidadPendiente;

    public AlquilerController(SesionUsuario sesion) {
        this.sesion = sesion;
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.ALQUILERES);
        service = new AlquilerService(new AlquilerDAO());
        view = new AlquilerView();
        conectarEventos();
        cargarInicial();
    }

    public void iniciarNuevaReserva() {
        if (ocupado) nuevaReservaPendiente = true;
        else {
            view.startNew();
            buscarDisponibles();
        }
    }

    private void conectarEventos() {
        view.buscarButton().addActionListener(event -> actualizar());
        view.actualizarButton().addActionListener(event -> actualizar());
        view.filtroField().addActionListener(event -> actualizar());
        view.nuevoButton().addActionListener(event -> iniciarNuevaReserva());
        view.detalleButton().addActionListener(event -> view.showDetail());
        view.disponiblesButton().addActionListener(event -> buscarDisponibles());
        view.onPeriodoChanged(this::buscarDisponibles);
        view.guardarButton().addActionListener(event -> guardar());
        view.editarButton().addActionListener(event -> {
            if (ocupado) return;
            Alquiler selected = view.selectedAlquiler();
            if (selected != null && selected.estado() == EstadoAlquiler.RESERVADO) {
                view.startEdit();
                buscarDisponibles();
            }
        });
        view.cancelarButton().addActionListener(event -> cancelar());
        view.activarButton().addActionListener(event -> activar());
        view.finalizarButton().addActionListener(event -> finalizar());
        view.limpiarButton().addActionListener(event -> { if (!ocupado) view.showList(); });
    }

    private void cargarInicial() {
        ejecutar(() -> new DatosIniciales(service.listarClientes(sesion),
                service.buscar(sesion, "", null, null, null)), data -> {
            view.setClientes(data.clientes());
            view.setAlquileres(data.alquileres());
            if (nuevaReservaPendiente) {
                nuevaReservaPendiente = false;
                view.startNew();
                buscarDisponibles();
            }
        });
    }

    private void actualizar() { actualizar(null); }

    private void actualizar(Runnable afterRefresh) {
        if (ocupado) return;
        AlquilerView.Filtros filtros;
        try { filtros = view.readFiltros(); }
        catch (IllegalArgumentException exception) { mostrarValidacion(exception.getMessage()); return; }
        view.showList();
        ejecutar(() -> service.buscar(sesion, filtros.texto(), filtros.desde(), filtros.hasta(), filtros.estado()),
                alquileres -> {
                    view.setAlquileres(alquileres);
                    if (afterRefresh != null) afterRefresh.run();
                });
    }

    private void buscarDisponibles() {
        if (!view.isEditando()) return;
        if (ocupado) { disponibilidadPendiente = true; return; }
        AlquilerView.Periodo periodo;
        try { periodo = view.readPeriodo(); }
        catch (IllegalArgumentException exception) { view.disponibilidadInvalida(exception.getMessage()); return; }
        if (!periodo.fin().isAfter(periodo.inicio())) {
            view.disponibilidadInvalida("La fecha y hora de fin debe ser posterior al inicio.");
            return;
        }
        Alquiler selected = view.selectedAlquiler();
        int excluir = selected == null ? 0 : selected.idAlquiler();
        int preferred = selected == null ? 0 : selected.idVehiculo();
        String textoPeriodo = view.periodoTexto();
        view.disponibilidadCargando();
        ejecutar(() -> service.listarDisponibles(sesion, periodo.inicio(), periodo.fin(), excluir), vehiculos -> {
            Alquiler actual = view.selectedAlquiler();
            int idActual = actual == null ? 0 : actual.idAlquiler();
            if (!textoPeriodo.equals(view.periodoTexto()) || idActual != excluir) return;
            view.setDisponibles(vehiculos, preferred);
        });
    }

    private void guardar() {
        if (ocupado) return;
        if (!view.isEditando()) return;
        Alquiler reserva;
        try { reserva = view.readReserva(); }
        catch (IllegalArgumentException exception) { mostrarValidacion(exception.getMessage()); return; }
        boolean nueva = reserva.idAlquiler() == 0;
        ejecutar(() -> { service.guardar(sesion, reserva); return null; }, ignored -> {
            actualizar(() -> JOptionPane.showMessageDialog(view,
                    nueva ? "Reserva creada correctamente." : "Reserva actualizada correctamente."));
        });
    }

    private void cancelar() {
        if (ocupado) return;
        Alquiler selected = view.selectedAlquiler();
        if (selected == null || selected.estado() != EstadoAlquiler.RESERVADO) return;
        int response = JOptionPane.showConfirmDialog(view,
                "¿Cancelar la reserva " + selected.idAlquiler() + "? El registro permanecerá en el historial.",
                "Confirmar cancelación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (response != JOptionPane.YES_OPTION) return;
        ejecutar(() -> { service.cancelar(sesion, selected.idAlquiler()); return null; }, ignored -> {
            actualizar();
            JOptionPane.showMessageDialog(view, "Reserva cancelada.");
        });
    }

    private void activar() {
        if (ocupado) return;
        Alquiler selected = view.selectedAlquiler();
        if (selected == null || selected.estado() != EstadoAlquiler.RESERVADO) return;
        int response = JOptionPane.showConfirmDialog(view,
                "¿Marcar como Activo el alquiler de " + selected.placa() + "?",
                "Confirmar entrega", JOptionPane.YES_NO_OPTION);
        if (response != JOptionPane.YES_OPTION) return;
        ejecutar(() -> { service.activar(sesion, selected.idAlquiler()); return null; }, ignored -> {
            actualizar();
            JOptionPane.showMessageDialog(view, "Alquiler marcado como Activo.");
        });
    }

    private void finalizar() {
        if (ocupado) return;
        Alquiler selected = view.selectedAlquiler();
        if (selected == null || selected.estado() != EstadoAlquiler.ACTIVO) return;
        AlquilerView.Devolucion devolucion;
        try { devolucion = view.pedirDevolucion(); }
        catch (IllegalArgumentException exception) { mostrarValidacion(exception.getMessage()); return; }
        if (devolucion == null) return;
        ejecutar(() -> {
            service.finalizar(sesion, selected.idAlquiler(), devolucion.fecha(), devolucion.kilometraje());
            return null;
        }, ignored -> {
            actualizar();
            JOptionPane.showMessageDialog(view, "Alquiler finalizado.");
        });
    }

    private void mostrarValidacion(String message) {
        JOptionPane.showMessageDialog(view, message, "Datos inválidos", JOptionPane.WARNING_MESSAGE);
    }

    private <T> void ejecutar(Callable<T> operation, Consumer<T> success) {
        if (ocupado) return;
        ocupado = true;
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operation.call(); }

            @Override protected void done() {
                if (!view.isDisplayable()) return;
                ocupado = false;
                try {
                    success.accept(get());
                    if (nuevaReservaPendiente && !ocupado) {
                        nuevaReservaPendiente = false;
                        view.startNew();
                        buscarDisponibles();
                    }
                } catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof AlquilerException businessError) {
                        mostrarValidacion(businessError.getMessage());
                    } else if (cause instanceof SecurityException securityError) {
                        JOptionPane.showMessageDialog(view, securityError.getMessage(), "Acceso denegado", JOptionPane.ERROR_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(view,
                                "No se pudo acceder a la base de datos. Verifica la conexión y actualiza los datos.",
                                "Error de base de datos", JOptionPane.ERROR_MESSAGE);
                    }
                } finally {
                    if (disponibilidadPendiente && !ocupado) {
                        disponibilidadPendiente = false;
                        if (view.isEditando()) buscarDisponibles();
                    }
                }
            }
        }.execute();
    }

    private record DatosIniciales(List<ClienteOpcion> clientes, List<Alquiler> alquileres) { }
    public AlquilerView view() { return view; }

}
