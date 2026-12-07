package com.istmo.autorrent.model;

import java.time.LocalDateTime;
import java.util.List;

public record ResumenInicio(Long disponiblesHoy, Long alquileresActivos, Long ordenesAbiertas,
                            List<Pendiente> pendientes) {
    public record Pendiente(String placa, String referencia, LocalDateTime fecha, String estado) { }
}
