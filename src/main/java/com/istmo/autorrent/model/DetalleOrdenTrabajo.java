package com.istmo.autorrent.model;

import java.math.BigDecimal;

public record DetalleOrdenTrabajo(int id, String servicio, BigDecimal cantidad, BigDecimal costoUnitario) {
    public BigDecimal total() { return cantidad.multiply(costoUnitario); }
}
