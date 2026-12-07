package com.istmo.autorrent.service;

import com.istmo.autorrent.dao.ClienteDAO;
import com.istmo.autorrent.model.Cliente;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;

import java.sql.SQLException;
import java.util.List;

public final class ClienteService {
    private final ClienteDAO dao;

    public ClienteService(ClienteDAO dao) {
        this.dao = dao;
    }

    public List<Cliente> buscar(SesionUsuario session, String filtro) throws SQLException {
        autorizar(session);
        return dao.buscar(filtro == null ? "" : filtro.trim());
    }

    public Cliente obtener(SesionUsuario session, int id) throws SQLException {
        autorizar(session);
        return dao.buscarPorId(id).orElseThrow(() -> new ClienteException("El cliente seleccionado ya no existe."));
    }

    public Cliente guardar(SesionUsuario session, Cliente cliente) throws SQLException {
        autorizar(session);
        normalizarYValidar(cliente);
        try {
            if (cliente.getIdCliente() == 0) dao.insertar(cliente);
            else dao.actualizar(cliente);
            return cliente;
        } catch (SQLException exception) {
            if ("23000".equals(exception.getSQLState())) {
                throw new ClienteException("Ya existe un cliente con ese tipo y número de identificación.");
            }
            throw exception;
        }
    }

    public void eliminar(SesionUsuario session, int id) throws SQLException {
        autorizar(session);
        if (dao.tieneOperaciones(id)) {
            throw new ClienteException("No se puede eliminar este cliente porque está asociado a un alquiler o una venta.");
        }
        try {
            dao.eliminar(id);
        } catch (SQLException exception) {
            if ("23000".equals(exception.getSQLState())) {
                throw new ClienteException("No se puede eliminar este cliente porque está asociado a un alquiler o una venta.");
            }
            throw exception;
        }
    }

    private void autorizar(SesionUsuario session) {
        ControlAcceso.exigirPermiso(session, ControlAcceso.Permiso.CLIENTES);
    }

    private void normalizarYValidar(Cliente cliente) {
        cliente.setTipoIdentificacion(limpiar(cliente.getTipoIdentificacion()));
        cliente.setNumeroIdentificacion(limpiar(cliente.getNumeroIdentificacion()));
        cliente.setNombres(limpiar(cliente.getNombres()));
        cliente.setApellidos(limpiar(cliente.getApellidos()));
        cliente.setTelefono(limpiar(cliente.getTelefono()));
        cliente.setCorreo(limpiar(cliente.getCorreo()));
        cliente.setDireccion(limpiar(cliente.getDireccion()));
        requerido("Tipo de identificación", cliente.getTipoIdentificacion(), 20);
        requerido("Número de identificación", cliente.getNumeroIdentificacion(), 30);
        requerido("Nombres", cliente.getNombres(), 80);
        requerido("Apellidos", cliente.getApellidos(), 80);
        maximo("Teléfono", cliente.getTelefono(), 25);
        maximo("Correo", cliente.getCorreo(), 100);
        maximo("Dirección", cliente.getDireccion(), 200);
        if (!cliente.getCorreo().isEmpty() && !cliente.getCorreo().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ClienteException("Ingresa un correo con formato válido.");
        }
    }

    private String limpiar(String value) {
        return value == null ? "" : value.trim();
    }

    private void requerido(String campo, String value, int maximo) {
        if (value.isEmpty()) throw new ClienteException(campo + " es obligatorio.");
        maximo(campo, value, maximo);
    }

    private void maximo(String campo, String value, int maximo) {
        if (value.codePointCount(0, value.length()) > maximo) {
            throw new ClienteException(campo + " no puede superar " + maximo + " caracteres.");
        }
    }

    public static final class ClienteException extends RuntimeException {
        public ClienteException(String message) { super(message); }
    }
}
