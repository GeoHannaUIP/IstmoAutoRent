package com.istmo.autorrent.model;

public record ClienteOpcion(int id, String nombre) {
    @Override public String toString() { return nombre; }
}
