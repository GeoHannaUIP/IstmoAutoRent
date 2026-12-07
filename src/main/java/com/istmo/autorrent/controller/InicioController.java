package com.istmo.autorrent.controller;

import com.istmo.autorrent.model.ResumenInicio;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.service.InicioService;
import com.istmo.autorrent.view.PanelPrincipalView;
import javax.swing.*;
import java.sql.SQLException;
import java.util.logging.Logger;

public final class InicioController {
    private static final Logger LOG = Logger.getLogger(InicioController.class.getName());
    private final SesionUsuario sesion;
    private final PanelPrincipalView view;
    private final InicioService service = new InicioService();
    private boolean ocupado;

    public InicioController(SesionUsuario sesion, PanelPrincipalView view) {
        this.sesion = sesion;
        this.view = view;
        view.refreshButton().addActionListener(event -> cargar());
        cargar();
    }

    private void cargar() {
        if (ocupado) return;
        ocupado = true;
        view.setLoading();
        new SwingWorker<ResumenInicio, Void>() {
            @Override protected ResumenInicio doInBackground() throws Exception { return service.cargar(sesion); }
            @Override protected void done() {
                ocupado = false;
                if (!view.isDisplayable()) return;
                try { view.setResumen(get()); }
                catch (Exception exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof SQLException sql)
                        LOG.warning("Inicio: SQLSTATE=" + sql.getSQLState() + " CODE=" + sql.getErrorCode());
                    else if (cause != null) LOG.warning("Inicio: " + cause.getClass().getSimpleName());
                    view.setError();
                }
            }
        }.execute();
    }
}
