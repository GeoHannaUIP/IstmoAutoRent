package com.istmo.autorrent.controller;

import com.istmo.autorrent.model.Empleado;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.service.AutenticacionService;
import com.istmo.autorrent.view.*;

import javax.swing.*;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class AutenticacionController {
    private final AutenticacionService service;
    private final AplicacionView window = new AplicacionView();
    private final Map<ControlAcceso.Permiso, JPanel> modules = new EnumMap<>(ControlAcceso.Permiso.class);
    private SesionUsuario session;
    private PanelPrincipalView inicio;
    private AlquilerController alquileres;

    public AutenticacionController(AutenticacionService service) {
        this.service = service;
    }

    public void iniciar() {
        window.setVisible(true);
        new SwingWorker<Inicio, Void>() {
            @Override protected Inicio doInBackground() throws Exception {
                int count = service.contarUsuarios();
                return new Inicio(count, count == 0 ? service.obtenerEmpleadosDisponibles() : List.of());
            }
            @Override protected void done() {
                try {
                    Inicio result = get();
                    if (result.count() == 0) mostrarConfiguracionInicial(result.empleados());
                    else mostrarLogin();
                } catch (Exception exception) {
                    JOptionPane.showMessageDialog(window,
                            "No fue posible consultar la base de datos. Verifica la conexión y las tablas requeridas.",
                            "Error de conexión", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void mostrarConfiguracionInicial(List<Empleado> empleados) {
        ConfiguracionInicialView view = new ConfiguracionInicialView(empleados);
        view.createButton().addActionListener(event -> crearAdministrador(view));
        window.mostrarAcceso(view);
    }

    private void crearAdministrador(ConfiguracionInicialView view) {
        Empleado empleado = view.selectedEmployee();
        String username = view.usernameField().getText().trim();
        char[] password = view.passwordField().getPassword();
        char[] confirmation = view.confirmationField().getPassword();
        String error = validarConfiguracion(empleado, username, password, confirmation);
        Arrays.fill(confirmation, '\0');
        if (error != null) {
            Arrays.fill(password, '\0');
            JOptionPane.showMessageDialog(window, error, "Datos inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        view.createButton().setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                service.crearPrimerAdministrador(empleado, username, password);
                return null;
            }
            @Override protected void done() {
                Arrays.fill(password, '\0');
                view.passwordField().setText("");
                view.confirmationField().setText("");
                try {
                    get();
                    JOptionPane.showMessageDialog(window, "Cuenta administradora creada. Inicia sesión para continuar.");
                    mostrarLogin();
                } catch (Exception exception) {
                    view.createButton().setEnabled(true);
                    Throwable cause = exception.getCause();
                    String message = cause instanceof SQLException sqlException && "23000".equals(sqlException.getSQLState())
                            ? "El nombre de usuario ya está en uso o el empleado ya tiene una cuenta."
                            : "No se pudo crear la cuenta. Verifica la conexión, el rol ADMINISTRADOR y el empleado.";
                    JOptionPane.showMessageDialog(window, message, "No se pudo crear la cuenta", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private String validarConfiguracion(Empleado empleado, String username, char[] password, char[] confirmation) {
        if (empleado == null) return "Primero debe existir un empleado activo sin cuenta.";
        if (username.length() < 3 || username.length() > 50) return "El nombre de usuario debe tener entre 3 y 50 caracteres.";
        if (password.length < 12) return "La contraseña debe tener al menos 12 caracteres.";
        if (!Arrays.equals(password, confirmation)) return "La contraseña y su confirmación no coinciden.";
        return null;
    }

    private void mostrarLogin() {
        LoginView view = new LoginView();
        view.loginButton().addActionListener(event -> iniciarSesion(view));
        window.mostrarAcceso(view);
    }

    private void iniciarSesion(LoginView view) {
        String username = view.usernameField().getText().trim();
        char[] password = view.passwordField().getPassword();
        if (username.isBlank() || password.length == 0) {
            Arrays.fill(password, '\0');
            JOptionPane.showMessageDialog(window, "Ingresa el usuario y la contraseña.", "Datos requeridos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        view.loginButton().setEnabled(false);
        new SwingWorker<Optional<SesionUsuario>, Void>() {
            @Override protected Optional<SesionUsuario> doInBackground() throws Exception {
                return service.iniciarSesion(username, password);
            }
            @Override protected void done() {
                Arrays.fill(password, '\0');
                view.loginButton().setEnabled(true);
                view.passwordField().setText("");
                try {
                    Optional<SesionUsuario> result = get();
                    if (result.isEmpty()) {
                        JOptionPane.showMessageDialog(window, "Usuario o contraseña incorrectos",
                                "No se pudo iniciar sesión", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    mostrarPanelPrincipal(result.get());
                } catch (Exception exception) {
                    JOptionPane.showMessageDialog(window, "No fue posible consultar la base de datos. Verifica la conexión.",
                            "Error de conexión", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void mostrarPanelPrincipal(SesionUsuario authenticated) {
        session = authenticated;
        modules.clear();
        alquileres = null;
        window.iniciarSesion(authenticated, this::abrirModulo, this::mostrarInicio, this::cerrarSesion);
        inicio = new PanelPrincipalView(authenticated);
        inicio.newReservationButton().addActionListener(event -> {
            abrirModulo(ControlAcceso.Permiso.ALQUILERES);
            if (alquileres != null) alquileres.iniciarNuevaReserva();
        });
        inicio.viewPendingButton().addActionListener(event -> abrirModulo(
                ControlAcceso.tienePermiso(authenticated, ControlAcceso.Permiso.ALQUILERES)
                        ? ControlAcceso.Permiso.ALQUILERES : ControlAcceso.Permiso.ORDENES_TRABAJO));
        mostrarInicio();
        new InicioController(authenticated, inicio);
    }

    private void mostrarInicio() {
        if (session == null || inicio == null) return;
        window.mostrarModulo("inicio", "Inicio", inicio, null);
    }

    private void abrirModulo(ControlAcceso.Permiso permission) {
        SesionUsuario current = session;
        if (current == null) return;
        ControlAcceso.exigirPermiso(current, permission);
        JPanel panel = modules.get(permission);
        if (panel == null) {
            panel = switch (permission) {
                case CLIENTES -> new ClienteController(current).view();
                case VEHICULOS -> new VehiculoController(current).view();
                case ALQUILERES -> {
                    alquileres = new AlquilerController(current);
                    yield alquileres.view();
                }
                case VENTAS -> new VentaController(current).view();
                case ORDENES_TRABAJO -> new OrdenTrabajoController(current).view();
                case SERVICIOS_TALLER -> new ServicioTallerController(current).view();
                case REPORTES -> new ReporteController(current).view();
                case REPORTE_ALQUILERES, REPORTE_VENTAS, REPORTE_DISPONIBILIDAD, REPORTE_COSTOS ->
                        throw new IllegalArgumentException("Selecciona el reporte desde Reportes.");
                case USUARIOS -> new UsuarioController(current, this::cerrarSesion).view();
                case RESPALDO_RECUPERACION -> new RespaldoController(current).view();
            };
            modules.put(permission, panel);
        }
        JButton action = switch (permission) {
            case CLIENTES -> ((ClienteView) panel).newButton();
            case VEHICULOS -> ControlAcceso.puedeModificarVehiculos(current)
                    ? ((VehiculoView) panel).newButton() : null;
            case ALQUILERES -> alquileres.view().nuevoButton();
            case VENTAS -> ((VentaView) panel).newButton();
            case ORDENES_TRABAJO -> ((OrdenTrabajoView) panel).nuevaButton();
            case SERVICIOS_TALLER -> ((ServicioTallerView) panel).nuevoButton();
            case USUARIOS -> ((UsuarioView) panel).newButton();
            case REPORTES -> ((ReporteView) panel).consultarButton();
            default -> null;
        };
        window.mostrarModulo(permission.name(), nombreModulo(permission), panel, permission, action);
    }

    private String nombreModulo(ControlAcceso.Permiso permission) {
        return switch (permission) {
            case CLIENTES -> "Clientes";
            case VEHICULOS -> "Vehículos";
            case ALQUILERES -> "Alquileres";
            case VENTAS -> "Ventas";
            case ORDENES_TRABAJO -> "Órdenes de trabajo";
            case SERVICIOS_TALLER -> "Servicios de taller";
            case REPORTES -> "Reportes";
            case REPORTE_ALQUILERES, REPORTE_VENTAS, REPORTE_DISPONIBILIDAD, REPORTE_COSTOS -> "Reportes";
            case USUARIOS -> "Usuarios";
            case RESPALDO_RECUPERACION -> "Respaldo y recuperación";
        };
    }

    private void cerrarSesion() {
        session = null;
        modules.clear();
        inicio = null;
        alquileres = null;
        mostrarLogin();
    }

    private record Inicio(int count, List<Empleado> empleados) { }
}
