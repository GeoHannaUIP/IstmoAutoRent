package com.istmo.autorrent.controller;

import com.istmo.autorrent.model.Empleado;
import com.istmo.autorrent.model.Rol;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.model.Usuario;
import com.istmo.autorrent.model.UsuarioException;
import com.istmo.autorrent.service.UsuarioService;
import com.istmo.autorrent.view.UsuarioView;

import javax.swing.*;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

public final class UsuarioController {
    private final UsuarioView view = new UsuarioView();
    private final UsuarioService service;
    private final SesionUsuario session;
    private final Runnable logout;

    public UsuarioController(SesionUsuario session, Runnable logout) {
        this.session = session;
        this.logout = logout;
        service = new UsuarioService(session);
        view.newButton().addActionListener(event -> view.showCreate());
        view.manageButton().addActionListener(event -> view.showManage());
        view.createBackButton().addActionListener(event -> view.showList());
        view.manageBackButton().addActionListener(event -> view.showList());
        view.refreshButton().addActionListener(event -> cargar(false));
        view.createButton().addActionListener(event -> crear());
        view.roleButton().addActionListener(event -> cambiarRol());
        view.statusButton().addActionListener(event -> cambiarEstado());
        view.resetButton().addActionListener(event -> restablecer());
        SwingUtilities.invokeLater(() -> cargar(true));
    }

    public UsuarioView view() { return view; }

    private void cargar(boolean mostrarLista) {
        new SwingWorker<Datos, Void>() {
            @Override protected Datos doInBackground() throws Exception {
                return new Datos(service.listar(), service.roles(), service.empleadosDisponibles());
            }
            @Override protected void done() {
                if (!view.isDisplayable()) return;
                try {
                    Datos datos = get();
                    view.setData(datos.usuarios(), datos.roles(), datos.empleados());
                    if (mostrarLista) view.showList();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException exception) {
                    mostrarError(exception.getCause());
                }
            }
        }.execute();
    }

    private void crear() {
        Empleado empleado = view.employee();
        Rol rol = view.createRole();
        String username = view.usernameField().getText();
        char[] password = view.passwordField().getPassword();
        char[] confirmation = view.confirmField().getPassword();
        ejecutar(view.createButton(), () -> service.crear(empleado, rol, username, password, confirmation),
                () -> { view.passwordField().setText(""); view.confirmField().setText(""); },
                password, confirmation);
    }

    private void cambiarRol() {
        Usuario usuario = view.selected();
        Rol rol = view.manageRole();
        ejecutar(view.roleButton(), () -> service.cambiarRol(usuario, rol), () -> {
            if (usuario.id() == session.idUsuario() && !"ADMINISTRADOR".equals(rol.nombre())) {
                JOptionPane.showMessageDialog(view, "Tu rol cambió. Inicia sesión de nuevo.");
                logout.run();
            }
        });
    }

    private void cambiarEstado() {
        Usuario usuario = view.selected();
        boolean activar = !usuario.activo();
        if (!activar && JOptionPane.showConfirmDialog(view,
                "¿Desactivar la cuenta de " + usuario.nombreUsuario() + "?", "Confirmar",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        ejecutar(view.statusButton(), () -> service.cambiarEstado(usuario, activar), () -> {
            if (!activar && usuario.id() == session.idUsuario()) {
                JOptionPane.showMessageDialog(view, "Tu cuenta fue desactivada. Inicia sesión de nuevo.");
                logout.run();
            }
        });
    }

    private void restablecer() {
        Usuario usuario = view.selected();
        char[] password = view.resetPasswordField().getPassword();
        char[] confirmation = view.resetConfirmField().getPassword();
        ejecutar(view.resetButton(), () -> service.restablecerContrasena(usuario, password, confirmation),
                () -> { view.resetPasswordField().setText(""); view.resetConfirmField().setText(""); },
                password, confirmation);
    }

    private void ejecutar(JButton button, SqlAction action, Runnable success, char[]... secrets) {
        button.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                try {
                    action.run();
                    return null;
                } finally {
                    for (char[] secret : secrets) Arrays.fill(secret, '\0');
                }
            }
            @Override protected void done() {
                button.setEnabled(true);
                if (!view.isDisplayable()) return;
                try {
                    get();
                    success.run();
                    if (view.isDisplayable()) cargar(true);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException exception) {
                    mostrarError(exception.getCause());
                }
            }
        }.execute();
    }

    private void mostrarError(Throwable cause) {
        if (cause instanceof SecurityException) {
            JOptionPane.showMessageDialog(view, cause.getMessage(), "Acceso denegado", JOptionPane.WARNING_MESSAGE);
            logout.run();
        } else if (cause instanceof UsuarioException) {
            JOptionPane.showMessageDialog(view, cause.getMessage(), "No se pudo guardar", JOptionPane.WARNING_MESSAGE);
        } else if (cause instanceof SQLException sqlException && sqlException.getSQLState() != null
                && sqlException.getSQLState().startsWith("23")) {
            JOptionPane.showMessageDialog(view,
                    "El nombre de usuario ya existe o el empleado ya tiene una cuenta.",
                    "Cuenta duplicada", JOptionPane.WARNING_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(view,
                    "No se pudo consultar o guardar la cuenta. Verifica la conexión e inténtalo de nuevo.",
                    "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }

    private record Datos(List<Usuario> usuarios, List<Rol> roles, List<Empleado> empleados) { }
    @FunctionalInterface private interface SqlAction { void run() throws SQLException; }
}
