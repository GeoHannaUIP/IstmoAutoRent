package com.istmo.autorrent.model;

public enum EstadoAlquiler {
    RESERVADO("reservado", "Reservado"), ACTIVO("activo", "Activo"),
    FINALIZADO("finalizado", "Finalizado"), CANCELADO("cancelado", "Cancelado");

    private final String valor;
    private final String etiqueta;

    EstadoAlquiler(String valor, String etiqueta) {
        this.valor = valor;
        this.etiqueta = etiqueta;
    }

    public String valor() { return valor; }
    public String etiqueta() { return etiqueta; }

    public static EstadoAlquiler desdeValor(String valor) {
        for (EstadoAlquiler estado : values()) if (estado.valor.equals(valor)) return estado;
        throw new IllegalArgumentException("Estado de alquiler desconocido.");
    }

    @Override public String toString() { return etiqueta; }
}
