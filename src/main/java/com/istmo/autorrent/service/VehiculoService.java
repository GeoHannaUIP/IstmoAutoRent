package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.VehiculoDAO;
import com.istmo.autorrent.model.EstadoVehiculo;
import com.istmo.autorrent.model.Marca;
import com.istmo.autorrent.model.ModeloVehiculo;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.model.Vehiculo;
import com.istmo.autorrent.security.ControlAcceso;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class VehiculoService {
    private static final long MAX_KILOMETRAJE = 4_294_967_295L;
    private final VehiculoDAO dao;

    public VehiculoService(VehiculoDAO dao) {
        this.dao = dao;
    }

    public List<Marca> listarMarcas(SesionUsuario session) throws SQLException {
        autorizarConsulta(session);
        return dao.listarMarcas();
    }

    public List<ModeloVehiculo> listarModelos(SesionUsuario session) throws SQLException {
        autorizarConsulta(session);
        return dao.listarModelos();
    }

    public List<Vehiculo> buscar(SesionUsuario session, String filtro) throws SQLException {
        autorizarConsulta(session);
        return dao.buscar(filtro == null ? "" : filtro.trim());
    }

    public Optional<Vehiculo> obtener(SesionUsuario session, int id) throws SQLException {
        autorizarConsulta(session);
        return dao.buscarPorId(id);
    }

    public Vehiculo guardar(SesionUsuario session, Vehiculo vehiculo) throws SQLException {
        ControlAcceso.exigirModificarVehiculos(session);
        validar(vehiculo);
        int excluir = vehiculo.getIdVehiculo();
        if (dao.existePlaca(vehiculo.getPlaca(), excluir)) {
            throw new VehiculoException("Ya existe un vehículo con esa placa.");
        }
        if (dao.existeVin(vehiculo.getVin(), excluir)) {
            throw new VehiculoException("Ya existe un vehículo con ese VIN.");
        }
        try {
            if (excluir == 0) dao.insertar(vehiculo);
            else dao.actualizar(vehiculo);
            return vehiculo;
        } catch (SQLException exception) {
            if ("23000".equals(exception.getSQLState())) {
                String detail = exception.getMessage() == null ? "" : exception.getMessage().toLowerCase();
                if (detail.contains("uq_vehiculo_placa")) throw new VehiculoException("Ya existe un vehículo con esa placa.");
                if (detail.contains("uq_vehiculo_vin")) throw new VehiculoException("Ya existe un vehículo con ese VIN.");
                throw new VehiculoException("No se pudo guardar el vehículo. Verifica que la placa y el VIN no estén registrados y que el modelo exista.");
            }
            throw exception;
        }
    }

    public boolean eliminar(SesionUsuario session, int id) throws SQLException {
        ControlAcceso.exigirModificarVehiculos(session);
        if (dao.tieneRelaciones(id)) return false;
        try {
            dao.eliminar(id);
            return true;
        } catch (SQLException exception) {
            if ("23000".equals(exception.getSQLState())) return false;
            throw exception;
        }
    }

    public void marcarInactivo(SesionUsuario session, int id) throws SQLException {
        ControlAcceso.exigirModificarVehiculos(session);
        dao.cambiarEstado(id, EstadoVehiculo.INACTIVO);
    }

    private void autorizarConsulta(SesionUsuario session) {
        ControlAcceso.exigirPermiso(session, ControlAcceso.Permiso.VEHICULOS);
    }

    private void validar(Vehiculo vehiculo) {
        vehiculo.setPlaca(limpiar(vehiculo.getPlaca()));
        vehiculo.setVin(limpiar(vehiculo.getVin()));
        vehiculo.setColor(limpiar(vehiculo.getColor()));
        if (vehiculo.getIdModelo() <= 0) throw new VehiculoException("Selecciona un modelo de vehículo.");
        requerido("La placa", vehiculo.getPlaca(), 15);
        requerido("El VIN", vehiculo.getVin(), 25);
        if (vehiculo.getAnio() < 1 || vehiculo.getAnio() > 65_535) {
            throw new VehiculoException("Ingresa un año válido entre 1 y 65535.");
        }
        if (vehiculo.getKilometrajeActual() < 0 || vehiculo.getKilometrajeActual() > MAX_KILOMETRAJE) {
            throw new VehiculoException("El kilometraje debe estar entre 0 y 4294967295.");
        }
        if (vehiculo.getCostoAdquisicion() == null || vehiculo.getCostoAdquisicion().signum() < 0) {
            throw new VehiculoException("El costo de adquisición es obligatorio y no puede ser negativo.");
        }
        try {
            BigDecimal normalized = vehiculo.getCostoAdquisicion().setScale(2, RoundingMode.UNNECESSARY);
            if (normalized.precision() > 12) throw new VehiculoException("El costo no puede superar 9999999999.99.");
            vehiculo.setCostoAdquisicion(normalized);
        } catch (ArithmeticException exception) {
            throw new VehiculoException("El costo admite como máximo dos decimales.");
        }
        if (vehiculo.getFechaAdquisicion() == null) throw new VehiculoException("La fecha de adquisición es obligatoria.");
        if (vehiculo.getEstado() == null) throw new VehiculoException("Selecciona el estado del vehículo.");
        if (vehiculo.getColor().codePointCount(0, vehiculo.getColor().length()) > 30) {
            throw new VehiculoException("El color no puede superar 30 caracteres.");
        }
    }

    private String limpiar(String value) { return value == null ? "" : value.trim(); }

    private void requerido(String label, String value, int maximum) {
        if (value.isEmpty()) throw new VehiculoException(label + " es obligatoria.");
        if (value.codePointCount(0, value.length()) > maximum) {
            throw new VehiculoException(label + " no puede superar " + maximum + " caracteres.");
        }
    }

    public static final class VehiculoException extends RuntimeException {
        public VehiculoException(String message) { super(message); }
    }
}
