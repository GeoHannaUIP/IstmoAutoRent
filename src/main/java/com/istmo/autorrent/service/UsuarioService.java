package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.AutenticacionDAO;
import com.istmo.autorrent.dao.UsuarioDAO;
import com.istmo.autorrent.model.Empleado;
import com.istmo.autorrent.model.Rol;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.model.Usuario;
import com.istmo.autorrent.model.UsuarioException;
import com.istmo.autorrent.security.ControlAcceso;
import com.istmo.autorrent.security.PasswordHasher;

import java.sql.SQLException;
import java.util.List;

public final class UsuarioService {
    private final UsuarioDAO dao = new UsuarioDAO();
    private final AutenticacionDAO autenticacionDAO = new AutenticacionDAO();
    private final SesionUsuario sesion;

    public UsuarioService(SesionUsuario sesion) {
        this.sesion = sesion;
    }

    public List<Usuario> listar() throws SQLException {
        exigirAcceso();
        return dao.listar(sesion.idUsuario());
    }

    public List<Rol> roles() throws SQLException {
        exigirAcceso();
        return dao.roles(sesion.idUsuario());
    }

    public List<Empleado> empleadosDisponibles() throws SQLException {
        exigirAcceso();
        dao.verificarAdministrador(sesion.idUsuario());
        return autenticacionDAO.obtenerEmpleadosDisponibles();
    }

    public void crear(Empleado empleado, Rol rol, String nombreUsuario, char[] password,
                      char[] confirmation) throws SQLException {
        exigirAcceso();
        if (empleado == null) throw new UsuarioException("Primero debes registrar o activar un empleado");
        if (rol == null) throw new UsuarioException("Selecciona un rol.");
        String username = validarNombre(nombreUsuario);
        validarPassword(password, confirmation);
        dao.crear(sesion.idUsuario(), empleado.id(), rol.id(), username, PasswordHasher.hash(password));
    }

    public void cambiarRol(Usuario usuario, Rol rol) throws SQLException {
        exigirAcceso();
        if (usuario == null || rol == null) throw new UsuarioException("Selecciona una cuenta y un rol.");
        dao.cambiarRol(sesion.idUsuario(), usuario.id(), rol.id());
    }

    public void cambiarEstado(Usuario usuario, boolean activo) throws SQLException {
        exigirAcceso();
        if (usuario == null) throw new UsuarioException("Selecciona una cuenta.");
        dao.cambiarEstado(sesion.idUsuario(), usuario.id(), activo);
    }

    public void restablecerContrasena(Usuario usuario, char[] password, char[] confirmation) throws SQLException {
        exigirAcceso();
        if (usuario == null) throw new UsuarioException("Selecciona una cuenta.");
        validarPassword(password, confirmation);
        dao.restablecerContrasena(sesion.idUsuario(), usuario.id(), PasswordHasher.hash(password));
    }

    private void exigirAcceso() {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.USUARIOS);
    }

    private String validarNombre(String nombre) {
        String value = nombre == null ? "" : nombre.trim();
        if (value.length() < 3 || value.length() > 50)
            throw new UsuarioException("El nombre de usuario debe tener entre 3 y 50 caracteres.");
        return value;
    }

    private void validarPassword(char[] password, char[] confirmation) {
        if (password == null || password.length < 12)
            throw new UsuarioException("La contraseña debe tener al menos 12 caracteres.");
        if (confirmation == null || !java.util.Arrays.equals(password, confirmation))
            throw new UsuarioException("La contraseña y su confirmación no coinciden.");
    }
}
