# Sistema Escolar

Proyecto final de Base de Datos. Aplicación de escritorio con Java 17, JavaFX, Maven y MySQL por JDBC.

## Preparación

1. Instala JDK 17 o posterior, Maven y MySQL 8.0.16 o posterior.
2. Ejecuta `sql/esquema.sql` para crear la base `escuela`.
3. Para cargar los datos ficticios, ejecuta `sql/datos_prueba.sql` una vez en una base de pruebas.
4. Copia `src/main/resources/config.example.properties` como `src/main/resources/config.properties`.
5. Ajusta `db.url`, `db.usuario` y `db.password` con los datos de tu MySQL.

`config.properties` está excluido de Git porque contiene las credenciales.

## Ejecución

Desde la carpeta del proyecto, ejecuta `mvn clean javafx:run`.

La ventana inicial solicita el usuario y la contraseña. Para compilar el proyecto, ejecuta `mvn clean package`.

## Organización

- `model` contiene las entidades.
- `dao` y `dao/impl` contienen las interfaces y las implementaciones JDBC.
- `service` contiene las reglas de negocio.
- `controller` contiene los controladores de las vistas.
- `util` contiene `ConexionBD` y las utilidades.
- `src/main/resources` contiene FXML, CSS y la configuración.

`ConexionBD.getConexion()` devuelve una conexión nueva. Los DAO deberán cerrarla con `try-with-resources`.

## Alumnos

Abre el módulo con el botón `Alumnos` de la ventana principal.

- Busca por nombre, apellidos o correo. Una búsqueda vacía muestra todos los alumnos.
- Completa el formulario y selecciona una carrera para guardar un alumno.
- Selecciona una fila para editar sus datos y pulsa `Guardar cambios`.
- Usa `Nuevo` para limpiar el formulario o `Actualizar listado` para recargar los datos.

Las carreras se consultan desde MySQL. El script de datos de prueba incluye una carrera para comenzar.

## Profesores

Abre el módulo con el botón `Profesores` de la ventana principal.

- Busca por nombre, apellidos o correo. Una búsqueda vacía muestra todos los profesores.
- Completa el formulario y selecciona un departamento para guardar un profesor.
- Selecciona una fila para editar sus datos y pulsa `Guardar cambios`.
- Usa `Nuevo` para limpiar el formulario o `Actualizar listado` para recargar los datos.

Los departamentos se consultan desde MySQL. El script de datos de prueba incluye el departamento de Sistemas y un profesor para comenzar.

## Carreras, materias y plan de estudios

Abre `Carreras y materias` desde la ventana principal.

- En `Carreras`, busca por nombre y registra o edita el nombre y la duración en semestres.
- En `Materias`, busca por nombre o departamento y registra o edita el nombre, los créditos y el departamento.
- En `Plan de estudios`, busca por carrera o materia y asigna materias a una carrera indicando el semestre.
- Selecciona una fila para editarla. En el plan también puedes cambiar la carrera o la materia de la asignación.
- Usa `Nuevo` para limpiar el formulario. `Actualizar listado` recarga los datos de MySQL.

Los catálogos se recargan al cambiar de pestaña. Cada pareja de carrera y materia aparece una sola vez en el plan de estudios.

Los valores numéricos siguen los tipos del esquema SQL. La duración y el semestre admiten enteros de 1 a 255, y los créditos de 0 a 255.

## Grupos y horarios

Abre `Grupos y horarios` desde la ventana principal.

- En `Grupos`, busca por ID de grupo, materia, profesor, periodo o aula. Selecciona los cuatro catálogos e indica el cupo para dar de alta un grupo.
- En `Horarios`, busca por ID de grupo o materia. Selecciona el grupo y el día, y escribe las horas en formato `HH:mm` o `HH:mm:ss`.
- Selecciona una fila para editar todos sus datos. Usa `Nuevo` para limpiar el formulario y `Actualizar listado` para recargar MySQL.
- Cada grupo admite varios bloques de horario. La hora final debe ser posterior a la inicial dentro del mismo día. Una misma combinación de grupo, día y hora inicial se registra una sola vez.

El cupo debe ser un entero de 1 a 65535, respetar la capacidad del aula y alcanzar para los alumnos ya inscritos. El DAO valida estos datos dentro de una transacción.

Los catálogos se recargan al cambiar de pestaña. Los datos de prueba incluyen una materia, un profesor, un periodo, un aula y un grupo para comenzar.

## Inscripciones

Abre `Inscripciones` desde la ventana principal.

- Busca por ID de inscripción o grupo, nombre o correo del alumno, materia o periodo.
- Selecciona alumno, grupo y fecha para dar de alta una inscripción. El formulario propone la fecha de hoy.
- Selecciona una fila para editarla conservando su ID. Si ya tiene calificaciones o asistencias, puedes corregir la fecha. Los cambios de alumno o grupo se permiten cuando no existe ese historial y la materia pertenece al plan de la carrera.
- Usa `Nuevo` para limpiar el formulario y `Actualizar listado` para recargar alumnos, grupos e inscripciones.

El DAO valida duplicados y cupos dentro de la misma transacción que guarda los datos. Bloquea los grupos por orden de ID y, al editar, excluye la propia inscripción del conteo. Así se puede modificar una inscripción existente aunque su grupo esté lleno.

Si la operación falla, se revierte la transacción y el formulario conserva los datos para corregirlos o reintentar.

## Calificaciones y asistencias

Abre `Calificaciones y asistencias` desde la ventana principal.

- En `Calificaciones`, selecciona una inscripción y uno de los cuatro parciales. Captura una nota de 0 a 100 con hasta dos decimales.
- En `Asistencias`, selecciona una inscripción y una fecha. Marca `Presente` para asistencia o desmárcalo para registrar ausencia. El formulario propone la fecha actual y presente al crear un registro.
- Busca por ID del registro, inscripción o grupo, nombre o correo del alumno, materia o periodo.
- Selecciona una fila para editar todos sus datos conservando su ID. Usa `Nuevo` para limpiar el formulario o `Actualizar listado` para recargar MySQL.

Cada inscripción tiene una sola calificación por parcial y una sola asistencia por fecha. Los duplicados se rechazan al crear o editar, y el formulario conserva los datos cuando ocurre un error.

## Pagos

Abre `Pagos` desde la ventana principal.

- Busca por ID del pago, nombre o correo del alumno, concepto o fecha. Para fechas usa `AAAA-MM-DD` o una parte, como `2026-12`.
- Selecciona alumno y concepto. El formulario propone el monto base del concepto y permite ajustarlo al importe recibido.
- Captura un monto positivo con hasta dos decimales y una fecha. El formulario propone la fecha de hoy.
- Selecciona una fila para editar alumno, concepto, monto o fecha conservando el ID del pago.
- Usa `Nuevo` para limpiar el formulario y `Actualizar listado` para recargar MySQL.

Un alumno puede registrar varios pagos del mismo concepto. Los importes se manejan con `BigDecimal` y admiten hasta `99999999.99`, según el esquema SQL.

El script de datos de prueba incluye dos conceptos con importes ficticios. Si ocurre un error de guardado, el formulario conserva los datos para reintentar.

## Catálogos

Abre `Catálogos` desde la ventana principal. Cada pestaña permite listar, buscar, dar de alta y editar registros conservando su ID.

- `Departamentos` registra nombres de hasta 120 caracteres.
- `Periodos` registra nombre, inicio y fin. La fecha final debe ser igual o posterior a la inicial. Puedes buscar fechas con `AAAA-MM-DD` o una parte de la fecha.
- `Aulas` registra edificio, número y capacidad de 1 a 65535. La capacidad debe alcanzar para el cupo de cada grupo asignado. Esta validación se realiza dentro de una transacción.
- `Conceptos de pago` registra descripción y monto base de 0 a 99999999.99 con hasta dos decimales.

Los nombres de departamentos y periodos son únicos. Cada combinación de edificio y número identifica una sola aula.

Selecciona una fila para editarla. Usa `Nuevo` para limpiar el formulario y `Actualizar listado` para recargar MySQL. En profesores, materias, grupos y pagos, usa su actualización de listado para cargar los cambios de estos catálogos.

El monto base sirve como sugerencia para nuevos pagos. Los importes recibidos de los pagos existentes conservan su valor.

## Dashboard

La pantalla principal muestra los totales de alumnos, profesores, grupos, inscripciones y pagos registrados. También muestra el importe recibido acumulado, calculado con los montos guardados en pagos.

Los totales se consultan al abrir la app. Pulsa `Actualizar totales` para refrescarlos después de trabajar en los módulos.

Los botones de acceso rápido abren alumnos, profesores, carreras y materias, grupos y horarios, inscripciones, calificaciones y asistencias, pagos, catálogos y reportes.

Las consultas se ejecutan en segundo plano. El estado de actualización informa los errores de conexión y permite reintentar con el mismo botón.

La verificación del dashboard está en `verificacion/VerificarDashboard.java` y se ejecuta con MySQL en GitHub Actions mediante `.github/workflows/verificar-dashboard.yml`.

## Reportes

Abre `Reportes` desde el dashboard. El módulo consulta MySQL y muestra los resultados en tres pestañas.

- `Boleta` requiere alumno y periodo. Muestra una fila por inscripción con grupo, materia, cuatro parciales, promedio de las notas capturadas y estado. Las notas pendientes quedan vacías. La materia se aprueba únicamente cuando sus cuatro parciales tienen al menos 70.
- `Lista de grupo` muestra únicamente sus alumnos inscritos, ordenados por apellidos y nombre, con ID, correo, carrera y fecha de inscripción. El encabezado identifica materia, periodo, profesor, aula y cantidad de inscritos.
- `Pagos pendientes` permite consultar todos los alumnos o uno en particular. Cada concepto aplica una sola vez a cada alumno. El saldo es el monto base actual menos la suma de todos sus pagos para ese concepto. Solo aparecen saldos positivos. Un saldo cubierto o un excedente no se traslada a otro concepto.

Esta regla de pagos no distingue meses, vencimientos ni periodos. Editar el monto base de un concepto cambia el saldo calculado. Los pagos ya registrados conservan su importe.

Pulsa `Actualizar catálogos` para cargar cambios en alumnos, periodos y grupos. Esto reinicia los filtros y limpia los reportes. Después selecciona los filtros y vuelve a generar el reporte para consultar datos recientes. Cambiar un filtro limpia su tabla para evitar mostrar resultados del filtro anterior.

Las consultas se ejecutan en segundo plano usando `TareasBD`. Los errores se muestran en el estado y permiten reintentar. Las consultas SQL se encuentran en `ReporteDAOImpl`.

La verificación está en `verificacion/VerificarReportes.java` y se ejecuta con MySQL y JavaFX en GitHub Actions mediante `.github/workflows/verificar-reportes.yml`.

## Eliminar registros

Los 15 módulos de captura incluyen `Eliminar seleccionado`. Selecciona una fila y confirma la eliminación. El botón permanece deshabilitado cuando no hay una selección y durante las consultas. Cancelar el diálogo conserva el registro.

La eliminación respeta las relaciones de MySQL. Si el registro está relacionado con otros, la operación se rechaza y el estado explica el motivo. Por ejemplo, un alumno con inscripciones o pagos, un grupo con inscripciones u horarios y una inscripción con calificaciones o asistencias no se pueden eliminar mientras existan esas relaciones.

No se eliminan registros relacionados en cascada. Después de una eliminación permitida, el formulario se limpia y se actualiza el listado conservando la búsqueda. Si ocurre un error, se conservan la selección y los datos del formulario.

En plan de estudios, la asignación se identifica por carrera y materia. Eliminar una asignación conserva la carrera y la materia.

Los catálogos abiertos en otras ventanas se refrescan con su botón de actualización. Dashboard y reportes consultan los cambios al actualizar o volver a generar sus resultados.

Esta entrega no requiere cambios en el esquema SQL. La verificación está en `verificacion/VerificarEliminaciones.java` y se ejecuta con MySQL y JavaFX mediante `.github/workflows/verificar-eliminaciones.yml`.

## Usuarios e inicio de sesión

La base ahora tiene 16 tablas. Si ya usabas la aplicación, ejecuta `sql/actualizacion_usuarios.sql` en tu base `escuela` antes de abrir esta versión. El script agrega la tabla de usuarios y conserva los registros escolares. Para una instalación nueva basta `sql/esquema.sql`, que ya incluye la tabla.

Cuando no existen usuarios, la pantalla de acceso permite crear el primer administrador. Su usuario es `admin` y tú defines y confirmas la contraseña. Después, la app muestra el inicio de sesión normal. No se incluye una contraseña de administrador predeterminada.

El administrador conserva el dashboard y los módulos actuales. En `Cuentas de alumnos` puede:

- Seleccionar un alumno registrado y crear su cuenta. El usuario se genera con el ID del alumno, por ejemplo `25`.
- Buscar cuentas por ID del alumno o nombre.
- Seleccionar una cuenta para restablecer su contraseña. El alumno vinculado se conserva.
- Eliminar una cuenta con confirmación. Esto conserva al alumno y sus registros escolares.

Cada alumno tiene una sola cuenta. La cuenta del administrador queda fuera de este listado y no puede eliminarse ni restablecerse desde las operaciones de alumnos. Para eliminar el registro escolar de un alumno, primero deben retirarse su cuenta y sus demás relaciones.

Las contraseñas admiten de 8 a 128 caracteres y se guardan con PBKDF2-HMAC-SHA256, 600000 iteraciones y una sal aleatoria por contraseña. Los listados no incluyen contraseñas ni sus hashes.

El alumno entra con su ID y la contraseña que le asignó el administrador. Su portal muestra información de su carrera y sus propias inscripciones y calificaciones.

Los controladores y DAO administrativos comprueban el rol. `Cerrar sesión` limpia la sesión, cierra las ventanas secundarias y vuelve al acceso. Los resultados de tareas iniciadas en una sesión anterior se descartan al cambiar de sesión.

Los roles se aplican dentro de la aplicación. `config.properties` sigue usando una cuenta de MySQL para la conexión JDBC y debe conservarse en el equipo de administración.

La verificación está en `verificacion/VerificarUsuarios.java` y se ejecuta con MySQL y JavaFX mediante `.github/workflows/verificar-usuarios.yml`.

## Cuatro parciales y escala de 0 a 100

Cada inscripción admite los parciales 1, 2, 3 y 4, con una sola calificación por parcial. Las validaciones se aplican en Java y en MySQL. El formulario usa un selector de parcial.

La boleta determina el estado de cada materia inscrita:

- `Pendiente` mientras falte algún parcial, incluso si una nota capturada es menor de 70.
- `Aprobada` cuando los cuatro parciales tienen al menos 70.
- `Reprobada` cuando están los cuatro y alguno es menor de 70.

El promedio simple se calcula con las notas capturadas y se redondea a dos decimales. No cambia la regla de aprobación. Por ejemplo, 100, 100, 100 y 60 da promedio 90 y estado Reprobada. Una nota de cero es una calificación capturada y se distingue de una nota pendiente.

### Actualizar una base existente

Cierra la app y ejecuta `sql/actualizacion_calificaciones.sql` completo en MySQL Workbench antes de usar esta versión. El script requiere permisos para crear procedimientos y modificar la tabla. Para instalaciones nuevas, `sql/esquema.sql` ya incluye la estructura actual.

El script convierte las notas anteriores multiplicando por diez, por ejemplo 8.50 pasa a 85.00 y 10.00 a 100.00. Conserva los IDs, las inscripciones y las demás tablas. Repetirlo después de terminar conserva las notas actuales, incluso una nota nueva de 8.00 sobre 100.

Si encuentra parciales fuera del rango 1 a 4, se detiene antes de modificar los datos. Puedes identificarlos con `SELECT * FROM calificaciones WHERE parcial NOT BETWEEN 1 AND 4;`, revisarlos y corregirlos antes de ejecutar de nuevo el script. No se eliminan ni se reasignan automáticamente.

La conversión usa una columna auxiliar para conservar los originales hasta el cambio final. Si se interrumpe antes de ese cambio, puede ejecutarse de nuevo. Mantén la app cerrada durante la actualización.

La aplicación informa cuando la tabla todavía usa la escala anterior e impide consultar o guardar calificaciones y boletas con escalas mezcladas.

La verificación está en `verificacion/VerificarCalificaciones.java` y se ejecuta con MySQL y JavaFX mediante `.github/workflows/verificar-calificaciones.yml`.

## Vistas SQL y portal del alumno

Con la app cerrada y las actualizaciones de usuarios y calificaciones aplicadas, ejecuta `sql/vistas_alumno.sql` completo en MySQL Workbench. Se puede repetir y conserva los registros escolares. Para una instalación nueva, `sql/esquema.sql` ya crea las tres vistas. La base conserva sus 16 tablas.

- `v_materias_carrera` relaciona materias y semestres con el plan de cada carrera.
- `v_grupos_carrera` relaciona esos planes con grupos, profesores, periodos y aulas.
- `v_boleta_alumno` reúne cada inscripción con cuatro parciales, promedio y estado. La boleta administrativa y el portal comparten esta consulta.

Al entrar como alumno se cargan seis pestañas de consulta:

- `Materias` muestra todo su plan, incluyendo materias que todavía no tienen grupos.
- `Profesores` muestra una sola vez a cada profesor que imparte grupos de las materias de su carrera.
- `Grupos` y `Horarios` muestran la oferta de su carrera, identificando el periodo. Se incluyen los periodos registrados.
- `Mis materias` muestra únicamente sus inscripciones en materias del plan actual de su carrera.
- `Mis calificaciones` muestra esas mismas inscripciones con los cuatro parciales, promedio y estado. Las notas pendientes quedan vacías.

El filtro utiliza la identidad de la sesión y consulta en MySQL la carrera actual del alumno. Una materia compartida aparece en las carreras que la incluyen en su plan. El departamento no determina la carrera. Las inscripciones fuera del plan actual quedan fuera del portal; el administrador conserva su consulta completa en reportes.

El DAO comprueba que la cuenta siga vinculada al alumno y carga los datos con una conexión en una transacción de lectura. Los permisos administrativos permanecen restringidos. Las vistas se usan junto con los filtros del DAO; los roles de la app siguen siendo diferentes de la cuenta JDBC de MySQL.

Pulsa `Actualizar` para cargar cambios de materias, grupos, horarios, inscripciones, carrera o notas. Al actualizar se limpian las tablas y, si ocurre un error, se informa el motivo y se permite reintentar. Cerrar sesión permanece disponible durante la carga.

En una base existente, completa los planes desde el módulo administrativo de carreras y materias. Las vistas no agregan asignaciones automáticamente. Los datos de prueba nuevos ya asignan Bases de Datos al primer semestre de Sistemas.

La verificación está en `verificacion/VerificarPortalAlumno.java` y se ejecuta con MySQL y JavaFX mediante `.github/workflows/verificar-portal-alumno.yml`.

## Pruebas integrales de administrador y alumno

`verificacion/VerificarIntegracion.java` recorre los flujos con MySQL y las vistas JavaFX en `.github/workflows/verificar-integracion.yml`. Usa una base de pruebas nueva creada con el esquema actual, sin cargar datos de prueba. Crea los catálogos con los DAO y realiza las altas operativas y consultas mediante los controles JavaFX.

La verificación cubre:

- Creación inicial del administrador y altas de alumnos, grupo y cuenta de alumno.
- Inscripción, duplicados, plan de carrera, rechazo por cupo y dos intentos concurrentes por el último lugar.
- Cambio de grupo sin historial, corrección de fecha y protección de notas y asistencias al editar una inscripción.
- Captura de cuatro parciales y asistencia, boleta por alumno y periodo y lista de grupo sin duplicar alumnos.
- Alta, edición y eliminación de pagos con varios abonos y saldos exactos por concepto.
- Totales del dashboard y coincidencia de las calificaciones entre boleta administrativa y portal.
- Cierre de las ventanas al salir, privacidad entre alumnos y restablecimiento de contraseña.
- Error y recuperación de MySQL, y bajas en el orden permitido por las relaciones hasta dejar los reportes vacíos.

Las pruebas usan JDK 17, MySQL 8.4 y JavaFX en Linux con Xvfb. La prueba automatizada invoca los controles y comprueba los datos guardados. Para la revisión manual en IntelliJ puedes seguir el mismo recorrido con registros ficticios y comparar la boleta, el portal y los saldos después de cada cambio.

### Reglas para conservar el historial

Las nuevas inscripciones y los cambios de alumno o grupo comprueban en MySQL que la materia pertenezca al plan de la carrera actual del alumno. La validación forma parte de la misma transacción que revisa duplicados y cupos.

Una inscripción con calificaciones o asistencias conserva su alumno y grupo. La fecha sigue siendo editable. Así no se transfieren las notas ni la asistencia de una persona o materia al corregir una inscripción.

Un grupo con alumnos inscritos conserva su materia y periodo. Puedes actualizar profesor, aula y cupo con las validaciones existentes.

Los datos anteriores no se reasignan ni se eliminan automáticamente. Las inscripciones anteriores fuera del plan siguen disponibles en los reportes administrativos. Para esta entrega basta actualizar el código; no se requiere otro script SQL.
