package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.VentaDAO;
import com.istmo.autorrent.model.ClienteOpcion;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.model.VehiculoOpcion;
import com.istmo.autorrent.model.Venta;
import com.istmo.autorrent.model.VentaException;
import com.istmo.autorrent.security.ControlAcceso;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class VentaService {
    private static final BigDecimal MAX_PRECIO = new BigDecimal("9999999999.99");
    private final VentaDAO dao;

    public VentaService(VentaDAO dao) { this.dao = dao; }

    public List<Venta> buscar(SesionUsuario sesion, String texto, LocalDate desde, LocalDate hasta) throws SQLException {
        autorizar(sesion);
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new VentaException("La fecha final del filtro debe ser igual o posterior a la inicial.");
        }
        return dao.buscar(texto == null ? "" : texto.trim(), desde, hasta);
    }

    public List<ClienteOpcion> listarClientes(SesionUsuario sesion) throws SQLException {
        autorizar(sesion);
        return dao.listarClientes();
    }

    public List<VehiculoOpcion> listarElegibles(SesionUsuario sesion) throws SQLException {
        autorizar(sesion);
        return dao.listarElegibles();
    }

    public void registrar(SesionUsuario sesion, int idVehiculo, int idCliente, BigDecimal precio) throws SQLException {
        autorizar(sesion);
        if (idVehiculo <= 0) throw new VentaException("Selecciona un vehículo disponible para la venta.");
        if (idCliente <= 0) throw new VentaException("Selecciona un cliente.");
        validarPrecio(precio);
        try {
            dao.registrar(idVehiculo, idCliente, sesion.idUsuario(), precio);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new VentaException("El vehículo ya tiene una venta registrada. Actualiza la lista.");
            }
            if (exception.getErrorCode() == 1452) {
                throw new VentaException("El cliente o el vehículo ya no está disponible. Actualiza la lista.");
            }
            throw exception;
        }
    }

    public void validarPrecio(BigDecimal precio) {
        if (precio == null || precio.signum() < 0 || precio.compareTo(MAX_PRECIO) > 0
                || precio.stripTrailingZeros().scale() > 2) {
            throw new VentaException("El precio debe estar entre 0 y 9999999999.99, con máximo dos decimales.");
        }
    }

    private void autorizar(SesionUsuario sesion) {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.VENTAS);
    }
}
