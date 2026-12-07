package com.istmo.autorrent.model;

public record CredencialUsuario(SesionUsuario sesion, String hash, boolean activo) {
}
