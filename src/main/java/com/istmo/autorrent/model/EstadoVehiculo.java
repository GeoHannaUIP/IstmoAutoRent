package com.istmo.autorrent.model;

public enum EstadoVehiculo {
    DISPONIBLE("disponible", "Disponible"),
    EN_TALLER("en_taller", "En taller"),
    VENDIDO("vendido", "Vendido"),
    INACTIVO("inactivo", "Inactivo");

    private final String valor;
    private final String etiqueta;

    EstadoVehiculo(String valor, String etiqueta) {
        this.valor = valor;
        this.etiqueta = etiqueta;
    }

    public String valor() { return valor; }
    public String etiqueta() { return etiqueta; }

    public static EstadoVehiculo desdeValor(String valor) {
        for (EstadoVehiculo estado : values()) if (estado.valor.equals(valor)) return estado;
        throw new IllegalArgumentException("Estado de vehículo desconocido.");
    }

    @Override
    public String toString() { return etiqueta; }
}
