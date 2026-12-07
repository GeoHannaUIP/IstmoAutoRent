package com.istmo.autorrent.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Vehiculo {
    private int idVehiculo;
    private int idModelo;
    private String placa;
    private String vin;
    private int anio;
    private String color;
    private long kilometrajeActual;
    private BigDecimal costoAdquisicion;
    private LocalDate fechaAdquisicion;
    private EstadoVehiculo estado;
    private String marca;
    private String nombreModelo;

    public Vehiculo() {
    }

    public int getIdVehiculo() { return idVehiculo; }
    public void setIdVehiculo(int idVehiculo) { this.idVehiculo = idVehiculo; }
    public int getIdModelo() { return idModelo; }
    public void setIdModelo(int idModelo) { this.idModelo = idModelo; }
    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa; }
    public String getVin() { return vin; }
    public void setVin(String vin) { this.vin = vin; }
    public int getAnio() { return anio; }
    public void setAnio(int anio) { this.anio = anio; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public long getKilometrajeActual() { return kilometrajeActual; }
    public void setKilometrajeActual(long kilometrajeActual) { this.kilometrajeActual = kilometrajeActual; }
    public BigDecimal getCostoAdquisicion() { return costoAdquisicion; }
    public void setCostoAdquisicion(BigDecimal costoAdquisicion) { this.costoAdquisicion = costoAdquisicion; }
    public LocalDate getFechaAdquisicion() { return fechaAdquisicion; }
    public void setFechaAdquisicion(LocalDate fechaAdquisicion) { this.fechaAdquisicion = fechaAdquisicion; }
    public EstadoVehiculo getEstado() { return estado; }
    public void setEstado(EstadoVehiculo estado) { this.estado = estado; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getNombreModelo() { return nombreModelo; }
    public void setNombreModelo(String nombreModelo) { this.nombreModelo = nombreModelo; }
}
