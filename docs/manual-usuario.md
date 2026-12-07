# Manual breve de usuario — Istmo AutoRent

Este manual explica las tareas habituales de la aplicación. La instalación y la configuración de MySQL se describen en el [README](../README.md).

## 1. Inicio y cierre de sesión

1. Si es el primer uso y todavía no hay cuentas, selecciona un empleado activo, escribe un nombre de usuario y una contraseña de al menos 12 caracteres, confírmala y pulsa **Crear administrador**. Si no aparece ningún empleado, primero debe existir uno activo; la aplicación no lo crea.
2. En los siguientes accesos, escribe tu nombre de usuario y contraseña y pulsa **Iniciar sesión**.
3. Usa el menú lateral para abrir los módulos disponibles para tu rol. Todo se muestra en la misma ventana; el menú conserva arriba el nombre de la aplicación y abajo tu usuario y rol.
4. Al terminar, pulsa **Cerrar sesión** en la parte inferior del menú. Volverás a la pantalla de acceso.

| Rol | Qué puede hacer |
| --- | --- |
| Administrador | Usar todos los módulos, administrar usuarios, consultar todos los reportes y crear o restaurar respaldos. |
| Vendedor | Gestionar Clientes, Vehículos, Alquileres y Ventas; consultar reportes de Alquileres, Ventas y Disponibilidad. |
| Taller | Consultar Vehículos; gestionar Órdenes de trabajo y Servicios de taller; consultar Costos de taller. |

## 2. Clientes y vehículos

### Clientes

1. Abre **Clientes** en el menú lateral. Escribe un nombre, apellido o número de identificación en la búsqueda y pulsa **Buscar**. **Actualizar** vuelve a cargar la lista.
2. Selecciona una fila y pulsa **Ver detalle** para abrir la ficha. **Volver a clientes** te devuelve a la lista.
3. Para registrar un cliente, pulsa **Nuevo cliente**, completa el tipo y número de identificación, nombres y apellidos, y pulsa **Guardar**. Teléfono, correo y dirección son opcionales.
4. Para corregirlo, abre su ficha, pulsa **Editar**, cambia los datos y pulsa **Guardar**.
5. Para eliminarlo, abre su ficha, pulsa **Eliminar** y confirma. Si tiene alquileres o ventas asociados, la aplicación no permite borrarlo y muestra el motivo.

### Vehículos

1. Abre **Vehículos**. Busca por placa, VIN, marca o modelo con **Buscar**; también puedes filtrar por estado. Selecciona una fila y pulsa **Ver detalle** para consultar la ficha completa.
2. Si tu rol permite cambios, pulsa **Nuevo vehículo**. Elige marca y modelo, completa placa, VIN, año, kilometraje, costo y fecha de adquisición, y pulsa **Guardar**. Al elegir la marca se muestran sus modelos.
3. Desde la ficha, **Editar** permite cambiar los datos y **Guardar** los conserva. El rol Taller solo puede consultar vehículos.

## 3. Alquileres y ventas

### Crear y gestionar una reserva

1. Abre **Alquileres** y pulsa **Nueva reserva**. También puedes usar **Nueva reserva** desde Inicio si tu rol lo permite.
2. Elige el cliente y selecciona el **Día** y la **Hora** de inicio y fin. El fin debe ser posterior al inicio. Los vehículos aptos se cargan para ese periodo; si cambias las fechas, se actualizan. Pulsa **Ver disponibles** si quieres repetir la consulta.
3. Elige un vehículo del desplegable, completa tarifa diaria, depósito y kilometraje de salida, y pulsa **Guardar**. La reserva aparece con estado Reservado. Si no hay vehículos aptos, la pantalla lo indica.
4. Para registrar la entrega, selecciona la reserva en la lista, pulsa **Ver detalle** y después **Marcar activo**. Confirma la operación.
5. Al recibir el vehículo, abre el detalle del alquiler Activo y pulsa **Finalizar**. Indica la fecha y hora real de devolución en formato `AAAA-MM-DD HH:mm` y el kilometraje de entrada; confirma. El registro pasa a Finalizado y permanece en el historial.

Una reserva aún en estado Reservado puede modificarse con **Editar** o anularse con **Cancelar reserva** desde su ficha.

### Registrar una venta

1. Abre **Ventas** y pulsa **Registrar venta**.
2. Selecciona el cliente y un vehículo disponible. Si necesitas volver a consultar la lista, pulsa **Actualizar disponibles**.
3. Escribe el precio y pulsa **Confirmar venta**. Revisa la confirmación antes de aceptarla. La venta queda en el historial y el vehículo pasa a Vendido.
4. Para consultar una operación, selecciónala en la lista y pulsa **Ver detalle**; las ventas registradas no se editan desde esta pantalla.

## 4. Taller

1. Abre **Órdenes de trabajo** y pulsa **Nueva orden**. Elige un vehículo disponible, describe el problema y, si lo conoces, escribe un diagnóstico. Pulsa **Abrir orden**.
2. Selecciona la orden y pulsa **Ver detalle**. En Servicios y mano de obra, elige un servicio, indica **Cantidad** y **Costo unitario**, y pulsa **Agregar servicio**. La tabla se recarga y **Total de servicios registrados** muestra la suma guardada con dos decimales.
3. Si el servicio no está en el catálogo, abre **Servicios de taller**, pulsa **Nuevo servicio**, completa servicio y categoría, y pulsa **Guardar**. Al volver a la orden, usa **Actualizar servicios**.
4. Si hace falta, escribe o corrige el diagnóstico y pulsa **Guardar diagnóstico**. Pulsa **Avanzar estado** para pasar de Abierta a Diagnóstico, luego a En proceso y finalmente a Finalizada. Confirma el último avance. La orden cerrada sigue disponible para consulta.

## 5. Reportes

1. Abre **Reportes** en el menú lateral y elige el **Tipo de reporte**: Alquileres, Ventas, Disponibilidad o Costos de taller. Solo aparecen los permitidos para tu rol.
2. Completa los filtros de ese reporte y pulsa **Consultar**. Los resultados se muestran en una tabla de solo lectura. **Limpiar filtros** borra los valores para una nueva consulta.
3. Por ejemplo, para consultar Disponibilidad por fechas, elige **Disponibilidad**, cambia **Consulta** de Hoy a Rango, escribe **Inicio** y **Fin** con formato `AAAA-MM-DD HH:mm` y pulsa **Consultar**. El fin debe ser posterior al inicio.

Si no hay coincidencias, aparece «No se encontraron resultados para los filtros seleccionados». Un error de consulta se muestra con un mensaje diferente.

## 6. Administración

Estas opciones solo aparecen para el rol Administrador.

### Crear una cuenta

1. Abre **Usuarios** y pulsa **Nuevo usuario**.
2. Selecciona un empleado activo que todavía no tenga cuenta, escribe un nombre de usuario, elige el rol, introduce la contraseña inicial y confírmala. La contraseña debe tener al menos 12 caracteres.
3. Pulsa **Crear cuenta**. Si no hay empleados disponibles, la pantalla pide registrar o activar uno antes.

Para cambiar una cuenta existente, selecciónala y pulsa **Administrar cuenta**. Allí puedes usar **Guardar rol**, **Activar cuenta** o **Desactivar cuenta**, y **Restablecer contraseña**. La aplicación protege al último administrador activo.

### Crear y restaurar un respaldo

1. Abre **Respaldo y recuperación**. En Crear respaldo, pulsa **Elegir carpeta** y selecciona dónde guardar la copia. La aplicación propone un nombre nuevo terminado en `.sql`; no tienes que seleccionar un archivo existente.
2. Pulsa **Crear respaldo**. Espera el mensaje que indica la ruta del archivo generado. La tarea se ejecuta sin bloquear la ventana.
3. Para recuperar una copia, prepara antes una instancia MySQL de prueba **separada** de la aplicación y con el esquema vacío. En Restaurar copia en prueba, pulsa **Seleccionar respaldo** y elige un `.sql` generado por Istmo AutoRent.
4. Pulsa **Restaurar en prueba**, revisa el servidor y esquema de destino que muestra la confirmación y acepta solo si son los de prueba. La aplicación bloquea la restauración sobre su propia instancia y comprueba los objetos al terminar.

Los ejecutables `mysqldump` y `mysql` deben estar disponibles para estas tareas. Si no lo están, puedes indicar su ruta en los campos **Ejecutable mysqldump** y **Ejecutable mysql**. Consulta el [README](../README.md) para la configuración técnica de la instancia de prueba.
