package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.ServicioTallerDAO;
import com.istmo.autorrent.model.*;
import com.istmo.autorrent.security.ControlAcceso;
import java.sql.SQLException;
import java.util.List;

public final class ServicioTallerService {
    private final ServicioTallerDAO dao = new ServicioTallerDAO();

    public List<ServicioTaller> listar(SesionUsuario sesion) throws SQLException {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.SERVICIOS_TALLER);
        return dao.listar();
    }

    public void guardar(SesionUsuario sesion, ServicioTaller servicio) throws SQLException {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.SERVICIOS_TALLER);
        String nombre = servicio.nombre() == null ? "" : servicio.nombre().trim();
        String descripcion = servicio.descripcion() == null ? "" : servicio.descripcion().trim();
        if (nombre.isEmpty() || nombre.length() > 100 || descripcion.length() > 250)
            throw new TallerException("El nombre es obligatorio (máximo 100 caracteres) y la descripción admite hasta 250.");
        if (!"mantenimiento".equals(servicio.categoria()) && !"chapisteria".equals(servicio.categoria()))
            throw new TallerException("Selecciona una categoría válida.");
        try { dao.guardar(new ServicioTaller(servicio.id(), nombre, servicio.categoria(), descripcion.isEmpty() ? null : descripcion)); }
        catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) throw new TallerException("Ya existe un servicio con ese nombre y categoría.");
            throw exception;
        }
    }
}
