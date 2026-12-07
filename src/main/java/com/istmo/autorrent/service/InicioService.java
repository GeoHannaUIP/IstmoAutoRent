package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.AlquilerDAO;
import com.istmo.autorrent.dao.InicioDAO;
import com.istmo.autorrent.model.ResumenInicio;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class InicioService {
    private final InicioDAO dao = new InicioDAO();
    private final AlquilerDAO alquilerDAO = new AlquilerDAO();

    public ResumenInicio cargar(SesionUsuario sesion) throws SQLException {
        if (sesion == null) throw new SecurityException("Inicia sesión para consultar Inicio.");
        Long disponibles = null;
        Long alquileres = null;
        Long ordenes = null;
        List<ResumenInicio.Pendiente> pendientes = List.of();
        if (ControlAcceso.tienePermiso(sesion, ControlAcceso.Permiso.VEHICULOS)) {
            ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.VEHICULOS);
            LocalDate hoy = LocalDate.now();
            disponibles = (long) alquilerDAO.listarDisponibles(hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay(), 0).size();
        }
        if (ControlAcceso.tienePermiso(sesion, ControlAcceso.Permiso.ALQUILERES)) {
            ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.ALQUILERES);
            alquileres = dao.contarAlquileresActivos();
            pendientes = dao.proximasDevoluciones();
        }
        if (ControlAcceso.tienePermiso(sesion, ControlAcceso.Permiso.ORDENES_TRABAJO)) {
            ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.ORDENES_TRABAJO);
            ordenes = dao.contarOrdenesAbiertas();
            if (!ControlAcceso.tienePermiso(sesion, ControlAcceso.Permiso.ALQUILERES))
                pendientes = dao.ordenesEnCurso();
        }
        return new ResumenInicio(disponibles, alquileres, ordenes, pendientes);
    }
}
