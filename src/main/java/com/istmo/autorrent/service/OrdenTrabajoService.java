package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.OrdenTrabajoDAO;
import com.istmo.autorrent.model.*;
import com.istmo.autorrent.security.ControlAcceso;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class OrdenTrabajoService {
    private final OrdenTrabajoDAO dao = new OrdenTrabajoDAO();

    public List<OrdenTrabajo> buscar(SesionUsuario sesion, String placa, String estado, LocalDate fecha) throws SQLException {
        autorizar(sesion);
        return dao.buscar(placa == null ? "" : placa.trim(), estado == null ? "" : estado, fecha);
    }

    public List<VehiculoOpcion> listarDisponibles(SesionUsuario sesion) throws SQLException {
        autorizar(sesion);
        return dao.listarDisponibles();
    }

    public List<DetalleOrdenTrabajo> detalles(SesionUsuario sesion, int idOrden) throws SQLException {
        autorizar(sesion);
        return dao.detalles(idOrden);
    }

    public void abrir(SesionUsuario sesion, int idVehiculo, String problema, String diagnostico) throws SQLException {
        autorizar(sesion);
        if (idVehiculo <= 0) throw new TallerException("Selecciona un vehículo disponible.");
        String texto = requerido(problema, 300, "La descripción del problema");
        dao.abrir(idVehiculo, sesion.idUsuario(), texto, diagnostico(diagnostico));
    }

    public void actualizarDiagnostico(SesionUsuario sesion, int idOrden, String diagnostico) throws SQLException {
        autorizar(sesion);
        if (idOrden <= 0) throw new TallerException("Selecciona una orden.");
        dao.actualizarDiagnostico(idOrden, diagnostico(diagnostico));
    }

    public void agregarDetalle(SesionUsuario sesion, int idOrden, int idServicio, BigDecimal cantidad, BigDecimal costo) throws SQLException {
        autorizar(sesion);
        if (idOrden <= 0 || idServicio <= 0) throw new TallerException("Selecciona una orden y un servicio.");
        if (cantidad == null || cantidad.signum() <= 0 || cantidad.compareTo(new BigDecimal("999999.99")) > 0
                || cantidad.stripTrailingZeros().scale() > 2)
            throw new TallerException("La cantidad debe ser mayor que cero, hasta 999999.99 y con dos decimales.");
        if (costo == null || costo.signum() < 0 || costo.compareTo(new BigDecimal("99999999.99")) > 0
                || costo.stripTrailingZeros().scale() > 2)
            throw new TallerException("El costo debe estar entre 0 y 99999999.99, con dos decimales.");
        dao.agregarDetalle(idOrden, idServicio, cantidad, costo);
    }

    public void cambiarEstado(SesionUsuario sesion, OrdenTrabajo orden, String destino) throws SQLException {
        autorizar(sesion);
        if (orden == null) throw new TallerException("Selecciona una orden.");
        String origen = orden.estado();
        boolean avance = ("abierta".equals(origen) && "diagnostico".equals(destino))
                || ("diagnostico".equals(origen) && "en_proceso".equals(destino))
                || ("en_proceso".equals(origen) && "finalizada".equals(destino));
        boolean cancelacion = "cancelada".equals(destino)
                && ("abierta".equals(origen) || "diagnostico".equals(origen) || "en_proceso".equals(origen));
        if (!avance && !cancelacion) throw new TallerException("Transición de estado no permitida.");
        dao.cambiarEstado(orden.id(), origen, destino);
    }

    private String diagnostico(String valor) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.length() > 500) throw new TallerException("El diagnóstico admite hasta 500 caracteres.");
        return texto.isEmpty() ? null : texto;
    }

    private String requerido(String valor, int longitud, String campo) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty() || texto.length() > longitud)
            throw new TallerException(campo + " es obligatoria y admite hasta " + longitud + " caracteres.");
        return texto;
    }

    private void autorizar(SesionUsuario sesion) {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.ORDENES_TRABAJO);
    }
}
