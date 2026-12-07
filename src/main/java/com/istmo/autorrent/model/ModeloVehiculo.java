package com.istmo.autorrent.model;

public record ModeloVehiculo(int id, int idMarca, String nombre, String nombreMarca) {
    @Override
    public String toString() { return nombre; }
}
