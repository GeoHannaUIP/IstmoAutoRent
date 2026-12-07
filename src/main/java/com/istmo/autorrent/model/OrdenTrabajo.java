package com.istmo.autorrent.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrdenTrabajo(int id, int idVehiculo, String placa, String vehiculo, String responsable,
                           LocalDateTime apertura, LocalDateTime cierre, String problema, String diagnostico,
                           String estado, BigDecimal total) {
}
