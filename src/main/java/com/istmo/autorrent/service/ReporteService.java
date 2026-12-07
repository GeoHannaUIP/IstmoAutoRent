package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.ReporteDAO;
import com.istmo.autorrent.model.FiltroReporte;
import com.istmo.autorrent.model.ResultadoReporte;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;

import java.sql.SQLException;

public final class ReporteService {
    private final ReporteDAO dao = new ReporteDAO();

    public ResultadoReporte consultar(SesionUsuario sesion, FiltroReporte filtro) throws SQLException {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.REPORTES);
        if (filtro == null || filtro.tipo() == null) throw new IllegalArgumentException("Selecciona un reporte.");
        ControlAcceso.exigirPermiso(sesion, filtro.tipo().permiso());
        validar(filtro);
        return switch (filtro.tipo()) {
            case ALQUILERES -> dao.alquileres(filtro);
            case VENTAS -> dao.ventas(filtro);
            case DISPONIBILIDAD -> dao.disponibilidad(filtro);
            case COSTOS_TALLER -> dao.costosTaller(filtro);
        };
    }

    private void validar(FiltroReporte filtro) {
        if (filtro.placa() == null || filtro.cliente() == null || filtro.estado() == null)
            throw new IllegalArgumentException("Revisa los filtros de texto.");
        if (filtro.placa().length() > 100 || filtro.cliente().length() > 100)
            throw new IllegalArgumentException("El texto de búsqueda no puede superar 100 caracteres.");
        switch (filtro.tipo()) {
            case ALQUILERES, VENTAS -> {
                if (filtro.desde() != null && filtro.hasta() != null && filtro.hasta().isBefore(filtro.desde()))
                    throw new IllegalArgumentException("La fecha hasta debe ser igual o posterior a desde.");
                if (filtro.hasta() != null && filtro.hasta().getYear() >= 9999)
                    throw new IllegalArgumentException("La fecha hasta debe ser anterior al año 9999.");
                if (filtro.tipo() == com.istmo.autorrent.model.TipoReporte.ALQUILERES
                        && !filtro.estado().isEmpty()
                        && !java.util.List.of("reservado", "activo", "finalizado", "cancelado").contains(filtro.estado()))
                    throw new IllegalArgumentException("Selecciona un estado válido.");
            }
            case DISPONIBILIDAD -> {
                if (filtro.rango() && (filtro.inicio() == null || filtro.fin() == null
                        || !filtro.fin().isAfter(filtro.inicio())))
                    throw new IllegalArgumentException("La fecha y hora fin debe ser posterior al inicio.");
            }
            case COSTOS_TALLER -> {
                if (filtro.rango() && (filtro.desde() == null || filtro.hasta() == null
                        || filtro.hasta().isBefore(filtro.desde())))
                    throw new IllegalArgumentException("Selecciona un rango válido; se permite consultar un solo día.");
            }
        }
    }
}
