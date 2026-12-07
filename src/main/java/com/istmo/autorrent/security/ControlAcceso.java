package com.istmo.autorrent.security;

import com.istmo.autorrent.model.SesionUsuario;

import java.util.EnumSet;
import java.util.Map;

public final class ControlAcceso {
    public static boolean puedeModificarVehiculos(SesionUsuario sesion) {
        return sesion != null && (sesion.rol().equals("ADMINISTRADOR") || sesion.rol().equals("VENDEDOR"));
    }

    public static void exigirModificarVehiculos(SesionUsuario sesion) {
        if (!puedeModificarVehiculos(sesion)) {
            throw new SecurityException("El rol TALLER tiene acceso de solo consulta a vehículos.");
        }
    }

    public enum Permiso {
        CLIENTES, VEHICULOS, ALQUILERES, VENTAS, ORDENES_TRABAJO, SERVICIOS_TALLER,
        REPORTES, REPORTE_ALQUILERES, REPORTE_VENTAS, REPORTE_DISPONIBILIDAD, REPORTE_COSTOS,
        USUARIOS, RESPALDO_RECUPERACION
    }

    private static final Map<String, EnumSet<Permiso>> PERMISOS = Map.of(
            "ADMINISTRADOR", EnumSet.allOf(Permiso.class),
            "VENDEDOR", EnumSet.of(Permiso.CLIENTES, Permiso.VEHICULOS, Permiso.ALQUILERES, Permiso.VENTAS,
                    Permiso.REPORTES, Permiso.REPORTE_ALQUILERES, Permiso.REPORTE_VENTAS,
                    Permiso.REPORTE_DISPONIBILIDAD),
            "TALLER", EnumSet.of(Permiso.VEHICULOS, Permiso.ORDENES_TRABAJO, Permiso.SERVICIOS_TALLER,
                    Permiso.REPORTES, Permiso.REPORTE_COSTOS));

    private ControlAcceso() {
    }

    public static boolean tienePermiso(SesionUsuario sesion, Permiso permiso) {
        return sesion != null && PERMISOS.getOrDefault(sesion.rol(), EnumSet.noneOf(Permiso.class)).contains(permiso);
    }

    public static void exigirPermiso(SesionUsuario sesion, Permiso permiso) {
        if (!tienePermiso(sesion, permiso)) {
            throw new SecurityException("No tienes permiso para acceder a esta opción.");
        }
    }
}
