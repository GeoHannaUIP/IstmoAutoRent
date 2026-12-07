package com.istmo.autorrent.controller;

import com.istmo.autorrent.model.FiltroReporte;
import com.istmo.autorrent.model.ResultadoReporte;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.service.ReporteService;
import com.istmo.autorrent.view.ReporteView;

import javax.swing.*;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;
import java.util.logging.Logger;

public final class ReporteController {
    private static final Logger LOG = Logger.getLogger(ReporteController.class.getName());
    private final ReporteService service = new ReporteService();
    private final ReporteView view;
    private final SesionUsuario sesion;

    public ReporteController(SesionUsuario sesion) {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.REPORTES);
        this.sesion = sesion;
        view = new ReporteView(sesion);
        view.consultarButton().addActionListener(event -> consultar());
    }

    public ReporteView view() { return view; }

    private void consultar() {
        FiltroReporte filtro;
        try { filtro = view.leerFiltros(); }
        catch (IllegalArgumentException exception) {
            view.mostrarMensaje(exception.getMessage(), true);
            return;
        }
        view.ocupado(true);
        view.mostrarMensaje("Consultando datos...", false);
        new SwingWorker<ResultadoReporte, Void>() {
            @Override protected ResultadoReporte doInBackground() throws Exception {
                return service.consultar(sesion, filtro);
            }

            @Override protected void done() {
                view.ocupado(false);
                if (!view.isDisplayable()) return;
                try {
                    view.mostrarResultado(get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof IllegalArgumentException || cause instanceof SecurityException) {
                        view.mostrarMensaje(cause.getMessage(), true);
                    } else {
                        if (cause instanceof SQLException sqlException)
                            LOG.warning("Consulta de reportes SQLSTATE=" + sqlException.getSQLState()
                                    + " CODE=" + sqlException.getErrorCode());
                        else LOG.warning("Consulta de reportes falló: " + cause.getClass().getSimpleName());
                        view.mostrarMensaje("No se pudo consultar el reporte. Verifica la conexión y las fuentes de MySQL.", true);
                    }
                }
            }
        }.execute();
    }
}
