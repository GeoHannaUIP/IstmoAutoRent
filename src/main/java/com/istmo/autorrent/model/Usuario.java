package com.istmo.autorrent.model;

public record Usuario(int id, int idEmpleado, int idRol, String empleado, String nombreUsuario,
                      String rol, boolean activo, boolean empleadoActivo) { }
