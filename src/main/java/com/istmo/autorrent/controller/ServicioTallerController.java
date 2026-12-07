package com.istmo.autorrent.controller;

import com.istmo.autorrent.model.*;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.service.ServicioTallerService;
import com.istmo.autorrent.view.ServicioTallerView;
import javax.swing.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class ServicioTallerController {
    private final SesionUsuario sesion;
    private final ServicioTallerService service = new ServicioTallerService();
    private final ServicioTallerView view = new ServicioTallerView();
    private boolean ocupado;

    public ServicioTallerController(SesionUsuario sesion) {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.SERVICIOS_TALLER);
        this.sesion = sesion;
        view.nuevoButton().addActionListener(event -> view.startNew());
        view.detalleButton().addActionListener(event -> view.showDetail());
        view.editarButton().addActionListener(event -> view.startEdit());
        view.volverDetalleButton().addActionListener(event -> view.showList());
        view.volverFormularioButton().addActionListener(event -> view.showList());
        view.actualizarButton().addActionListener(event -> cargar());
        view.guardarButton().addActionListener(event -> guardar());
        SwingUtilities.invokeLater(this::cargar);
    }

    private void cargar() { ejecutar(() -> service.listar(sesion), view::setServicios); }
    private void guardar() {
        ServicioTaller item = view.leer();
        ejecutar(() -> { service.guardar(sesion, item); return service.listar(sesion); }, items -> {
            view.limpiar(); view.setServicios(items);
        });
    }

    private <T> void ejecutar(Callable<T> tarea, Consumer<T> exito) {
        if (ocupado) return;
        ocupado = true;
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return tarea.call(); }
            @Override protected void done() {
                if (!view.isDisplayable()) return;
                ocupado = false;
                try { exito.accept(get()); }
                catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    String message = cause instanceof TallerException || cause instanceof SecurityException
                            ? cause.getMessage() : "No se pudo completar la operación. Verifica la conexión.";
                    JOptionPane.showMessageDialog(view, message, "Servicios de taller", JOptionPane.WARNING_MESSAGE);
                    
                }
            }
        }.execute();
    }
    public ServicioTallerView view() { return view; }

}
