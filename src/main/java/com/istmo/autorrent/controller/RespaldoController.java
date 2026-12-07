package com.istmo.autorrent.controller;

import com.istmo.autorrent.model.RespaldoException;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.service.RespaldoService;
import com.istmo.autorrent.view.RespaldoView;
import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.logging.Logger;

public final class RespaldoController {
    private static final Logger LOG = Logger.getLogger(RespaldoController.class.getName());
    private final SesionUsuario sesion;
    private final RespaldoService service = new RespaldoService();
    private final RespaldoView view = new RespaldoView();
    private boolean ocupado;

    public RespaldoController(SesionUsuario sesion) {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.RESPALDO_RECUPERACION);
        this.sesion = sesion;
        view.createButton().addActionListener(event -> crear());
        view.restoreButton().addActionListener(event -> prepararRestauracion());
    }

    private void crear() {
        if (view.backupPath() == null && !view.elegirDestinoRespaldo()) return;
        Path archivo;
        try { archivo = view.backupPath(); }
        catch (RuntimeException exception) { avisar("Selecciona una ruta de archivo válida."); return; }
        if (archivo == null) { avisar("Elige dónde guardar el respaldo .sql."); return; }
        if (Files.exists(archivo) && JOptionPane.showConfirmDialog(view,
                "El archivo ya existe. ¿Reemplazarlo solo si el respaldo termina correctamente?", "Confirmar reemplazo",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        String executable = view.dumpExecutable();
        ejecutar("Creando respaldo...", () -> service.crear(sesion, archivo, executable), path -> {
            view.status("Respaldo generado: " + path);
            JOptionPane.showMessageDialog(view, "Respaldo generado:\n" + path);
        });
    }

    private void prepararRestauracion() {
        Path archivo;
        try { archivo = view.restorePath(); }
        catch (RuntimeException exception) { avisar("Selecciona una ruta de archivo válida."); return; }
        if (archivo == null || !Files.isRegularFile(archivo)) { avisar("Selecciona un respaldo .sql existente."); return; }
        String executable = view.mysqlExecutable();
        ejecutar("Verificando instancia de prueba...", () -> service.prepararRestauracion(sesion, archivo), destino -> {
            int decision = JOptionPane.showConfirmDialog(view,
                    "Destino de prueba: " + destino + "\n\n¿Importar el respaldo seleccionado en este esquema vacío?",
                    "Confirmar restauración", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (decision != JOptionPane.YES_OPTION) { view.status("Restauración cancelada."); return; }
            ejecutar("Restaurando en instancia de prueba...", () -> service.restaurar(sesion, archivo, executable), resultado -> {
                view.status("Restauración verificada: " + resultado);
                JOptionPane.showMessageDialog(view, "Restauración completada y objetos verificados en " + resultado);
            });
        });
    }

    private <T> void ejecutar(String estado, Callable<T> tarea, Consumer<T> exito) {
        if (ocupado) return;
        ocupado = true;
        view.busy(true);
        view.status(estado);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return tarea.call(); }
            @Override protected void done() {
                if (!view.isDisplayable()) return;
                ocupado = false;
                view.busy(false);
                try { exito.accept(get()); }
                catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof SQLException sql) {
                        LOG.warning("Error JDBC SQLSTATE=" + sql.getSQLState() + " CODE=" + sql.getErrorCode());
                    } else if (cause != null) {
                        LOG.warning("Error de respaldo: " + cause.getClass().getSimpleName());
                    }
                    String message = cause instanceof RespaldoException || cause instanceof SecurityException
                            ? cause.getMessage() : "No se pudo completar la operación. Verifica conexión, ejecutable y permisos.";
                    view.status("Operación no completada.");
                    avisar(message);
                    
                }
            }
        }.execute();
    }

    private void avisar(String message) {
        JOptionPane.showMessageDialog(view, message, "Respaldo y recuperación", JOptionPane.WARNING_MESSAGE);
    }
    public RespaldoView view() { return view; }

}
