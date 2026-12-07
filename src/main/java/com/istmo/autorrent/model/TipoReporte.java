package com.istmo.autorrent.model;

import com.istmo.autorrent.security.ControlAcceso;

public enum TipoReporte {
    ALQUILERES("Alquileres", ControlAcceso.Permiso.REPORTE_ALQUILERES),
    VENTAS("Ventas", ControlAcceso.Permiso.REPORTE_VENTAS),
    DISPONIBILIDAD("Disponibilidad", ControlAcceso.Permiso.REPORTE_DISPONIBILIDAD),
    COSTOS_TALLER("Costos de taller", ControlAcceso.Permiso.REPORTE_COSTOS);

    private final String etiqueta;
    private final ControlAcceso.Permiso permiso;

    TipoReporte(String etiqueta, ControlAcceso.Permiso permiso) {
        this.etiqueta = etiqueta;
        this.permiso = permiso;
    }

    public ControlAcceso.Permiso permiso() { return permiso; }
    @Override public String toString() { return etiqueta; }
}
