package com.istmo.autorrent.model;

public record Empleado(int id, String nombres, String apellidos) {
    @Override
    public String toString() {
        return nombres + " " + apellidos;
    }
}
