package com.istmo.autorrent.model;

public record VehiculoOpcion(int id, String placa, String descripcion) {
    @Override public String toString() { return placa + " — " + descripcion; }
}
