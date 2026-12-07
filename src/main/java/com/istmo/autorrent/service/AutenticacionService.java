package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.AutenticacionDAO;
import com.istmo.autorrent.model.CredencialUsuario;
import com.istmo.autorrent.model.Empleado;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.PasswordHasher;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class AutenticacionService {
    private final AutenticacionDAO dao;

    public AutenticacionService(AutenticacionDAO dao) {
        this.dao = dao;
    }

    public int contarUsuarios() throws SQLException {
        return dao.contarUsuarios();
    }

    public List<Empleado> obtenerEmpleadosDisponibles() throws SQLException {
        return dao.obtenerEmpleadosDisponibles();
    }

    public void crearPrimerAdministrador(Empleado empleado, String usuario, char[] password) throws SQLException {
        dao.crearPrimerAdministrador(empleado, usuario, PasswordHasher.hash(password));
    }

    public Optional<SesionUsuario> iniciarSesion(String usuario, char[] password) throws SQLException {
        Optional<CredencialUsuario> credencial = dao.buscarUsuario(usuario);
        if (credencial.isEmpty()) {
            PasswordHasher.verify(password, "pbkdf2-sha256$600000$AAAAAAAAAAAAAAAAAAAAAA==$AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=");
            return Optional.empty();
        }
        CredencialUsuario encontrada = credencial.get();
        boolean passwordValida = PasswordHasher.verify(password, encontrada.hash());
        if (!passwordValida || !encontrada.activo()) {
            return Optional.empty();
        }
        return Optional.of(encontrada.sesion());
    }
}
