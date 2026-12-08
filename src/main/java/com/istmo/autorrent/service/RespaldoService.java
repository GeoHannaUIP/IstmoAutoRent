package com.istmo.autorrent.service;

import com.istmo.autorrent.config.DatabaseConnection;
import com.istmo.autorrent.dao.RespaldoDAO;
import com.istmo.autorrent.dao.RespaldoDAO.Objeto;
import com.istmo.autorrent.model.RespaldoException;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import java.io.BufferedReader;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.logging.Logger;

public final class RespaldoService {
    private static final Logger LOG = Logger.getLogger(RespaldoService.class.getName());
    private static final String MARCA = "-- ISTMO_AUTORENT_BACKUP_V1";
    private static final String FIN = "-- ISTMO_END";
    private final RespaldoDAO dao = new RespaldoDAO();

    public record Destino(String servidor, int puerto, String esquema) {
        @Override public String toString() { return servidor + ":" + puerto + " / " + esquema; }
    }

    public Path crear(SesionUsuario sesion, Path destino, String ejecutable) throws SQLException, IOException, InterruptedException {
        autorizar(sesion);
        Path archivo = archivoSql(destino);
        String programa = programa(ejecutable, "mysqldump");
        Endpoint origen = endpoint(configuracion("DB_URL"));
        String usuario = configuracion("DB_USER");
        String clave = configuracion("DB_PASSWORD");
        List<Objeto> objetos;
        try (Connection connection = DatabaseConnection.getConnection()) {
            objetos = dao.inventario(connection, origen.esquema());
        }
        if (objetos.stream().noneMatch(objeto -> objeto.tipo().equals("TABLE")))
            throw new RespaldoException("No se encontraron tablas en la base de origen.");
        Path temporal = Files.createTempFile(archivo.getParent(), ".istmo-respaldo-", ".part");
        try {
            Files.writeString(temporal, cabecera(objetos), StandardCharsets.UTF_8, StandardOpenOption.TRUNCATE_EXISTING);
            List<String> argumentos = new ArrayList<>(List.of(programa, "--protocol=TCP", "--host=" + origen.servidor(),
                    "--port=" + origen.puerto(), "--user=" + usuario, "--default-character-set=utf8mb4",
                    "--single-transaction", "--routines", "--triggers", "--events", "--no-tablespaces",
                    "--set-gtid-purged=OFF", "--skip-add-drop-table", origen.esquema()));
            Path errores = Files.createTempFile("istmo-dump-error-", ".tmp");
            try {
                ProcessBuilder proceso = new ProcessBuilder(argumentos);
                proceso.environment().put("MYSQL_PWD", clave);
                proceso.redirectOutput(ProcessBuilder.Redirect.appendTo(temporal.toFile()));
                proceso.redirectError(errores.toFile());
                int codigo = ejecutar(proceso);
                if (codigo != 0) {
                    LOG.warning("mysqldump terminó con código " + codigo);
                    throw new RespaldoException("No se pudo crear el respaldo. Revisa el ejecutable, la conexión y los permisos de MySQL.");
                }
            } finally { Files.deleteIfExists(errores); }
            if (Files.size(temporal) <= cabecera(objetos).getBytes(StandardCharsets.UTF_8).length)
                throw new RespaldoException("La exportación no produjo datos. No se publicó el archivo final.");
            publicar(temporal, archivo);
            return archivo;
        } finally { Files.deleteIfExists(temporal); }
    }

    public Destino prepararRestauracion(SesionUsuario sesion, Path respaldo) throws SQLException, IOException {
        autorizar(sesion);
        leerCabecera(archivoSql(respaldo));
        Endpoint origen = endpoint(configuracion("DB_URL"));
        Endpoint prueba = endpoint(configuracion("TEST_DB_URL"));
        if (origen.servidor().equalsIgnoreCase(prueba.servidor()) && origen.puerto() == prueba.puerto())
            throw new RespaldoException("El destino apunta a la misma instancia configurada para la aplicación.");
        try (Connection source = DatabaseConnection.getConnection();
             Connection target = conexionPrueba()) {
            if (dao.identificadorServidor(source).equals(dao.identificadorServidor(target)))
                throw new RespaldoException("El destino es la instancia de producción. Restauración bloqueada.");
            dao.exigirEsquemaVacio(target, prueba.esquema());
        }
        return new Destino(prueba.servidor(), prueba.puerto(), prueba.esquema());
    }

    public Destino restaurar(SesionUsuario sesion, Path respaldo, String ejecutable)
            throws SQLException, IOException, InterruptedException {
        autorizar(sesion);
        Path archivo = archivoSql(respaldo);
        List<Objeto> esperados = leerCabecera(archivo);
        Destino destino = prepararRestauracion(sesion, archivo);
        String programa = programa(ejecutable, "mysql");
        String usuario = configuracion("TEST_DB_USER");
        String clave = configuracion("TEST_DB_PASSWORD");
        Path errores = Files.createTempFile("istmo-restore-error-", ".tmp");
        try {
            ProcessBuilder proceso = new ProcessBuilder(programa, "--protocol=TCP", "--host=" + destino.servidor(),
                    "--port=" + destino.puerto(), "--user=" + usuario, "--default-character-set=utf8mb4",
                    "--database=" + destino.esquema());
            proceso.environment().put("MYSQL_PWD", clave);
            proceso.redirectInput(archivo.toFile());
            proceso.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            proceso.redirectError(errores.toFile());
            int codigo;
            try { codigo = ejecutar(proceso); }
            catch (IOException exception) {
                throw new RespaldoException("No se pudo iniciar mysql.exe. Indica su ruta completa en 'Ejecutable mysql' o agrégalo al PATH. No comenzó la importación.");
            }
            if (codigo != 0) {
                LOG.warning("mysql terminó con código " + codigo + " durante la restauración");
                throw new RespaldoException("Falló la importación. El esquema de prueba puede haber quedado incompleto; no lo reutilices.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new RespaldoException("Se interrumpió la importación. El destino puede haber quedado incompleto; no lo reutilices.");
        } finally { Files.deleteIfExists(errores); }
        try (Connection connection = conexionPrueba()) {
            dao.verificar(connection, destino.esquema(), esperados);
        } catch (SQLException exception) {
            registrarSql(exception);
            throw new RespaldoException("No se pudo verificar la restauración. El destino puede haber quedado incompleto.");
        }
        return destino;
    }

    private Connection conexionPrueba() throws SQLException {
        return DriverManager.getConnection(configuracion("TEST_DB_URL"), configuracion("TEST_DB_USER"),
                configuracion("TEST_DB_PASSWORD"));
    }

    private String cabecera(List<Objeto> objetos) {
        StringBuilder texto = new StringBuilder(MARCA).append('\n');
        for (Objeto objeto : objetos) texto.append("-- ISTMO_OBJECT ").append(objeto.tipo()).append(' ')
                .append(Base64.getUrlEncoder().withoutPadding().encodeToString(objeto.nombre().getBytes(StandardCharsets.UTF_8)))
                .append('\n');
        return texto.append(FIN).append('\n').toString();
    }

    private List<Objeto> leerCabecera(Path archivo) throws IOException {
        List<Objeto> objetos = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            if (!MARCA.equals(reader.readLine())) throw new RespaldoException("Selecciona un respaldo .sql generado por Istmo AutoRent.");
            for (int index = 0; index < 10000; index++) {
                String line = reader.readLine();
                if (FIN.equals(line)) {
                    if (objetos.stream().noneMatch(objeto -> objeto.tipo().equals("TABLE")))
                        throw new RespaldoException("El respaldo no contiene un inventario de tablas válido.");
                    return objetos;
                }
                if (line == null || line.length() > 4096 || !line.startsWith("-- ISTMO_OBJECT "))
                    throw new RespaldoException("La cabecera del respaldo no es válida.");
                String[] parts = line.split(" ", 4);
                if (parts.length != 4 || !List.of("TABLE", "VIEW", "PROCEDURE", "FUNCTION", "TRIGGER", "EVENT").contains(parts[2]))
                    throw new RespaldoException("La cabecera del respaldo no es válida.");
                try {
                    String nombre = new String(Base64.getUrlDecoder().decode(parts[3]), StandardCharsets.UTF_8);
                    if (nombre.isBlank() || nombre.length() > 128) throw new IllegalArgumentException();
                    objetos.add(new Objeto(parts[2], nombre));
                } catch (IllegalArgumentException exception) {
                    throw new RespaldoException("La cabecera del respaldo no es válida.");
                }
            }
        }
        throw new RespaldoException("La cabecera del respaldo es demasiado grande.");
    }

    private Endpoint endpoint(String jdbcUrl) {
        try {
            if (!jdbcUrl.startsWith("jdbc:mysql://")) throw new IllegalArgumentException();
            URI uri = URI.create(jdbcUrl.substring(5));
            String servidor = uri.getHost();
            String ruta = uri.getPath();
            if (servidor == null || servidor.isBlank() || ruta == null || ruta.length() < 2 || uri.getUserInfo() != null)
                throw new IllegalArgumentException();
            String esquema = ruta.substring(1);
            if (esquema.contains("/")) throw new IllegalArgumentException();
            int puerto = uri.getPort() == -1 ? 3306 : uri.getPort();
            if (puerto < 1 || puerto > 65535) throw new IllegalArgumentException();
            return new Endpoint(servidor, puerto, esquema);
        } catch (IllegalArgumentException exception) {
            throw new RespaldoException("La URL JDBC debe indicar host, puerto opcional y esquema MySQL.");
        }
    }

    private Path archivoSql(Path path) {
        if (path == null || !path.getFileName().toString().toLowerCase().endsWith(".sql"))
            throw new RespaldoException("Selecciona un archivo con extensión .sql.");
        return path.toAbsolutePath().normalize();
    }

    private String programa(String valor, String defecto) {
        return valor == null || valor.isBlank() ? defecto : valor.trim();
    }

    private String configuracion(String nombre) {
        String valor = DatabaseConnection.getConfiguredValue(nombre);
        if (valor == null || valor.isBlank()) throw new RespaldoException("Falta configurar " + nombre + ".");
        return valor;
    }

    private int ejecutar(ProcessBuilder builder) throws IOException, InterruptedException {
        Process process = builder.start();
        try { return process.waitFor(); }
        catch (InterruptedException exception) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw exception;
        }
    }

    private void publicar(Path temporal, Path finalPath) throws IOException {
        try { Files.move(temporal, finalPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
        catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporal, finalPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void autorizar(SesionUsuario sesion) {
        ControlAcceso.exigirPermiso(sesion, ControlAcceso.Permiso.RESPALDO_RECUPERACION);
    }

    private void registrarSql(SQLException exception) {
        LOG.warning("Error de verificación SQLSTATE=" + exception.getSQLState() + " CODE=" + exception.getErrorCode());
    }

    private record Endpoint(String servidor, int puerto, String esquema) { }
}
