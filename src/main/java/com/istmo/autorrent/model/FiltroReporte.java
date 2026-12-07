package com.istmo.autorrent.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record FiltroReporte(TipoReporte tipo, String placa, String cliente, String estado,
                            LocalDate desde, LocalDate hasta, LocalDateTime inicio,
                            LocalDateTime fin, boolean rango) { }
