package com.istmo.autorrent.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Alquiler(int idAlquiler, int idVehiculo, int idCliente, int idEmpleado,
                       LocalDateTime fechaInicio, LocalDateTime fechaFin,
                       LocalDateTime fechaDevolucionReal, BigDecimal tarifaDiaria,
                       BigDecimal deposito, long kilometrajeSalida, Long kilometrajeEntrada,
                       EstadoAlquiler estado, String placa, String nombreCliente) {
}
