package com.istmo.autorrent.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Venta(int idVenta, int idVehiculo, int idCliente, int idEmpleado,
                    LocalDateTime fechaVenta, BigDecimal precioVenta, String placa,
                    String marca, String modelo, String nombreCliente, String nombreEmpleado) {
}
