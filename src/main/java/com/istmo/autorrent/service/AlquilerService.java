package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.AlquilerDAO;
import com.istmo.autorrent.model.Alquiler;
import com.istmo.autorrent.model.AlquilerException;
import com.istmo.autorrent.model.ClienteOpcion;
import com.istmo.autorrent.model.EstadoAlquiler;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.model.VehiculoOpcion;
import com.istmo.autorrent.security.ControlAcceso;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AlquilerService {
    private static final BigDecimal MAX_IMPORTE = new BigDecimal("99999999.99");
    private static final long MAX_KILOMETRAJE = 4_294_967_295L;
    private final AlquilerDAO dao;

    public AlquilerService(AlquilerDAO dao) { this.dao = dao; }

    public List<Alquiler> buscar(SesionUsuario sesion, String texto, LocalDate desde,
                                 LocalDate hasta, EstadoAlquiler estado) throws SQLException {
        autorizar(sesion);
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new AlquilerException("La fecha final del filtro debe ser igual o posterior a la inicial.");
        }
        return dao.buscar(texto == null ? "" : texto.trim(), desde, hasta, estado);
    }

    public List<ClienteOpcion> listarClientes(SesionUsuario sesion) throws SQLException {
        autorizar(sesion);
        return dao.listarClientes();
    }

    public List<VehiculoOpcion> listarDisponibles(SesionUsuario sesion, LocalDateTime inicio,
                                                   LocalDateTime fin, int excluirAlquiler) throws SQLException {
        autorizar(sesion);
        validarPeriodo(inicio, fin);
        return dao.listarDisponibles(inicio, fin, excluirAlquiler);
    }

    public void guardar(SesionUsuario sesion, Alquiler alquiler) throws SQLException {
        autorizar(sesion);
        if (alquiler.idCliente() <= 0) throw new AlquilerException("Selecciona un cliente.");
        if (alquiler.idVehiculo() <= 0) throw new AlquilerException("Selecciona un vehículo disponible para el periodo.");
        validarPeriodo(alquiler.fechaInicio(), alquiler.fechaFin());
        validarImporte(alquiler.tarifaDiaria(), "La tarifa diaria");
        validarImporte(alquiler.deposito(), "El depósito");
        validarKilometraje(alquiler.kilometrajeSalida(), "El kilometraje de salida");
        if (alquiler.idAlquiler() != 0) {
            Alquiler actual = dao.obtener(alquiler.idAlquiler()).orElseThrow(
                    () -> new AlquilerException("La reserva ya no existe."));
            if (actual.estado() != EstadoAlquiler.RESERVADO) {
                throw new AlquilerException("Solo se puede editar una reserva en estado Reservado.");
            }
        }
        dao.guardar(alquiler, sesion.idUsuario());
    }

    public void cancelar(SesionUsuario sesion, int id) throws SQLException {
        autorizar(sesion);
        dao.cambiarEstado(id, EstadoAlquiler.RESERVADO, EstadoAlquiler.CANCELADO);
    }

    public void activar(SesionUsuario sesion, int id) throws SQLException {
        autorizar(sesion);
        dao.cambiarEstado(id, EstadoAlquiler.RESERVADO, EstadoAlquiler.ACTIVO);
    }

    public void finalizar(SesionUsuario sesion, int id, LocalDateTime devolucion, long kilometrajeEntrada) throws SQLException {
        autorizar(sesion);
        Alquiler alquiler = dao.obtener(id).orElseThrow(() -> new AlquilerException("El alquiler ya no existe."));
        if (alquiler.estado() != EstadoAlquiler.ACTIVO) {
            throw new AlquilerException("Solo se puede finalizar un alquiler Activo.");
        }
        if (devolucion == null || devolucion.isBefore(alquiler.fechaInicio())) {
            throw new AlquilerException("La devolución real no puede ser anterior al inicio del alquiler.");
        }
        validarKilometraje(kilometrajeEntrada, "El kilometraje de entrada");
        if (kilometrajeEntrada < alquiler.kilometrajeSalida()) {
            throw new AlquilerException("El kilometraje de entrada no puede ser menor que el de salida.");
        }
        dao.finalizar(id, devolucion, kilometrajeEntrada);
    }

    private void autorizar(SesionUsuario sesion) {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.ALQUILERES);
    }

    private void validarPeriodo(LocalDateTime inicio, LocalDateTime fin) {
        if (inicio == null || fin == null || !fin.isAfter(inicio)) {
            throw new AlquilerException("La fecha fin debe ser posterior a la fecha inicio.");
        }
    }

    private void validarImporte(BigDecimal importe, String campo) {
        if (importe == null || importe.signum() < 0 || importe.compareTo(MAX_IMPORTE) > 0
                || importe.stripTrailingZeros().scale() > 2) {
            throw new AlquilerException(campo + " debe estar entre 0 y 99999999.99, con máximo dos decimales.");
        }
    }

    private void validarKilometraje(long kilometraje, String campo) {
        if (kilometraje < 0 || kilometraje > MAX_KILOMETRAJE) {
            throw new AlquilerException(campo + " debe estar entre 0 y 4294967295.");
        }
    }
}
