package com.istmo.autorrent.model;

import java.util.List;

public record ResultadoReporte(String[] columnas, List<String[]> filas, int[] importes,
                               int[] estados) { }
