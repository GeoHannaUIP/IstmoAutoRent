package com.istmo.autorrent.model;

public record ServicioTaller(int id, String nombre, String categoria, String descripcion) {
    @Override public String toString() { return nombre + " (" + categoria + ")"; }
}
