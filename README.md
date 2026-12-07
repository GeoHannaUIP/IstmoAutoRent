# Istmo AutoRent — Base de Datos II

Aplicación de escritorio en Java Swing para gestionar clientes, vehículos, alquileres, ventas y órdenes de taller de una arrendadora.
Usa MySQL mediante JDBC e incluye acceso por roles, reportes y respaldo y recuperación en una sola ventana.

## Requisitos e instalación

- JDK **25** y Maven instalados. El proyecto usa `maven-compiler-plugin` 3.16.0, `exec-maven-plugin` 3.5.0 y MySQL Connector/J 9.7.0, definidos en [`pom.xml`](pom.xml).
- MySQL **8.0.16 o posterior**: el esquema usa restricciones `CHECK`. También se necesita el cliente `mysql` para importar el script.

1. Desde la raíz del proyecto, abre el cliente MySQL con una cuenta autorizada para crear la base y sus tablas:

   ```powershell
   mysql --user=root --password
   ```

2. En la consola de MySQL, ejecuta el **único** script SQL incluido. Este crea `arrendadora_db`, las tablas y los roles iniciales; no hay otros scripts que ordenar:

   ```sql
   SOURCE arrendadora_schema.sql;
   ```

3. Configura la conexión en un archivo `.env` en la raíz del proyecto, o mediante las mismas variables de entorno. Los valores siguientes son ejemplos; usa tus credenciales reales y no compartas el archivo:

   ```dotenv
   DB_URL="jdbc:mysql://localhost:3306/arrendadora_db?serverTimezone=America/Bogota"
   DB_USER="usuario_aplicacion"
   DB_PASSWORD="contrasena_de_ejemplo"
   ```

   La aplicación lee `DB_URL`, `DB_USER` y `DB_PASSWORD` desde el entorno o `.env`; las variables de entorno tienen prioridad. La cuenta necesita permisos de lectura y escritura sobre `arrendadora_db` para las operaciones de la aplicación.

4. Inicia la aplicación desde la raíz:

   ```powershell
   mvn clean compile exec:java
   ```

**Importante:** [`arrendadora_schema.sql`](arrendadora_schema.sql) no crea las vistas ni los procedimientos que requiere Reportes. Para usar ese módulo en una instalación nueva, esas fuentes deben existir previamente en MySQL; no se incluyen en esta entrega como scripts adicionales.

## Primer acceso y roles

Si la tabla `usuario` está vacía, al abrir la aplicación aparece el formulario de primera cuenta. Debe existir previamente un **empleado activo sin cuenta** en la base: selecciónalo, escribe un nombre de usuario y una contraseña de al menos 12 caracteres, confírmala y crea la cuenta. La aplicación le asigna `ADMINISTRADOR` y luego muestra el inicio de sesión. No crea empleados automáticamente. Si ya existen cuentas, aparece directamente el formulario de inicio de sesión; usa las credenciales de una cuenta activa.

| Rol | Acceso principal |
| --- | --- |
| `ADMINISTRADOR` | Todos los módulos, usuarios, los cuatro reportes y respaldo y recuperación. |
| `VENDEDOR` | Clientes, vehículos, alquileres, ventas y reportes de Alquileres, Ventas y Disponibilidad. |
| `TALLER` | Consulta de vehículos, órdenes y servicios de taller, y reporte de Costos de taller. |

## Reportes

Abre **Reportes** en el menú lateral, elige la consulta, completa sus filtros y pulsa **Consultar**. La tabla es de solo lectura. `ADMINISTRADOR` ve las cuatro consultas; `VENDEDOR` ve Alquileres, Ventas y Disponibilidad; `TALLER` ve solo Costos de taller.

| Consulta | Fuente MySQL | Filtros |
| --- | --- | --- |
| Alquileres | `vw_alquileres_detalle` | Fechas, placa y estado. |
| Ventas | `vw_ventas_detalle` | Fechas, placa y cliente. |
| Disponibilidad | `vw_vehiculos_disponibles_hoy` o `sp_vehiculos_disponibles` | Hoy o rango de fecha y hora. |
| Costos de taller | `vw_costos_taller` o `sp_costos_taller_rango` | General o rango de fechas de apertura. |

## Respaldo y archivos de entrega

Solo `ADMINISTRADOR` puede abrir **Respaldo y recuperación** desde el menú lateral. **Crear respaldo** requiere `mysqldump`; **Restaurar en prueba** requiere el cliente `mysql` y una instancia de MySQL **separada**, con un esquema vacío. Los ejecutables deben estar en `PATH` o indicarse en la pantalla; opcionalmente se pueden precargar con `MYSQLDUMP_EXE` y `MYSQL_EXE` en `.env`. Para restaurar, configura `TEST_DB_URL`, `TEST_DB_USER` y `TEST_DB_PASSWORD` para esa instancia de prueba. La aplicación bloquea restauraciones sobre su propia instancia.

Archivos incluidos: [script de base de datos](arrendadora_schema.sql), [configuración Maven](pom.xml) y [manual breve de usuario](docs/manual-usuario.md). No se incluye un archivo independiente de modelo de datos.
