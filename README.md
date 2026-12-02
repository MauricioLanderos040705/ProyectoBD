# Sistema Escolar

Proyecto final de Base de Datos. Aplicación de escritorio para administrar alumnos, profesores, carreras, materias, grupos, horarios, inscripciones, calificaciones, asistencias y pagos.

Está desarrollada con Java 17, JavaFX, Maven y MySQL por JDBC, usando MVC y DAO. La base tiene **16 tablas y 3 vistas SQL**. Hay dos roles: **administrador** y **alumno**.

## 1. Requisitos

- [IntelliJ IDEA](https://www.jetbrains.com/idea/download/) con soporte para Java y Maven.
- JDK 17, que es la versión usada en las verificaciones.
- [MySQL Server](https://dev.mysql.com/downloads/mysql/) 8.4; elige esa versión en el selector de descarga. El esquema también admite MySQL 8.0.16 o posterior.
- [MySQL Workbench](https://dev.mysql.com/downloads/workbench/) para conectarte al servidor y ejecutar los scripts.
- Git para clonar el repositorio desde IntelliJ.

Instala el servidor y Workbench. Durante la configuración del servidor, conserva el usuario, la contraseña y el puerto elegidos: los usarás en Workbench y en la app. Mantén MySQL Server encendido mientras usas la aplicación.

## 2. Abrir el proyecto en IntelliJ

1. En la pantalla inicial de IntelliJ, selecciona **Get from VCS / Clone Repository**.
2. Usa esta dirección y selecciona una carpeta local:

   ```text
   https://github.com/MauricioLanderos040705/ProyectoBD.git
   ```

3. Trabaja en la rama `main`. Si ya tienes el repositorio, actualízalo con **Pull**.
4. Abre el proyecto como Maven. Si hace falta, usa **File → Open**, selecciona [pom.xml](pom.xml) y elige **Open as Project**.
5. En **File → Project Structure → Project SDK**, selecciona JDK 17. El selector permite descargarlo si aún no está instalado.
6. Espera a que Maven termine de sincronizar y descargar las dependencias.

IntelliJ incluye Maven. En **Settings → Build, Execution, Deployment → Build Tools → Maven** puedes usar **Bundled Maven**. En **Maven → Runner → JRE**, selecciona el mismo JDK 17.

JavaFX y el conector JDBC ya están definidos en `pom.xml`; Maven descarga esas dependencias. Consulta la [documentación de Maven en IntelliJ](https://www.jetbrains.com/help/idea/maven-support.html) y la [configuración del Runner](https://www.jetbrains.com/help/idea/maven-runner.html) si necesitas ubicar estas opciones.

## 3. Preparar MySQL y ejecutar los scripts

1. Abre Workbench y conéctate a tu MySQL, normalmente en `localhost`, puerto `3306`.
2. Abre el archivo SQL con **File → Open SQL Script** o el botón para abrir scripts.
3. Ejecuta el archivo completo con el botón de ejecución del script, con todo el contenido seleccionado o sin una selección parcial.
4. Revisa **Action Output** y continúa con el siguiente archivo cuando termine correctamente.
5. Actualiza el panel **SCHEMAS** para ver la base `escuela`.

Cada archivo incluye `USE escuela`. Workbench distingue entre ejecutar el script completo y ejecutar únicamente la instrucción donde está el cursor. [Referencia de Workbench](https://dev.mysql.com/doc/workbench/en/wb-sql-editor-toolbar.html).

La carpeta `sql` contiene únicamente estos dos archivos:

| Orden | Archivo | Uso |
| --- | --- | --- |
| 1 | [sql/esquema.sql](sql/esquema.sql) | Crea la base completa: 16 tablas, relaciones, restricciones, usuarios y tres vistas. |
| 2, opcional | [sql/datos_prueba.sql](sql/datos_prueba.sql) | Inserta ejemplos en las 16 tablas y cuentas para probar ambos roles. |

Para reemplazar tu base anterior, cierra la app y elimina la base `escuela` desde Workbench. Esto elimina sus registros; conserva primero cualquier dato que necesites. Después ejecuta `esquema.sql` y, si quieres los ejemplos, `datos_prueba.sql`.

`esquema.sql` construye la versión actual desde cero y no incluye un `DROP DATABASE`. No convierte estructuras antiguas. El segundo archivo se ejecuta **una sola vez sobre una base recién creada y vacía**, para evitar duplicados.

Los ejemplos incluyen dos carreras, tres alumnos, tres profesores, cinco materias y grupos, seis horarios y ocho inscripciones. Matemáticas pertenece a las dos carreras. Hay notas aprobadas, reprobadas y pendientes, asistencias y siete pagos recibidos por un total de **5400.00**.

| Alumno | Carrera | Saldo pendiente |
| --- | --- | --- |
| Sofía Rivera Luna, ID 1 | Ingeniería en Sistemas Computacionales | 700.00 |
| Luis Hernández Soto, ID 2 | Ingeniería en Sistemas Computacionales | 0.00 |
| Ana Martínez Díaz, ID 3 | Administración | 2300.00 |

Las inscripciones usan el periodo `2026-2`. Los horarios, notas y cuentas ya están listos para consultar desde la app. Para comenzar sin ejemplos, ejecuta solamente `esquema.sql` y captura los datos como administrador.

## 4. Configurar la conexión

En IntelliJ, dentro de `src/main/resources`:

1. Copia [config.example.properties](src/main/resources/config.example.properties).
2. Renombra la copia a `config.properties`, en la misma carpeta.
3. Ajusta los datos de tu servidor y guarda:

```properties
db.url=jdbc:mysql://localhost:3306/escuela?connectTimeout=5000&socketTimeout=10000
db.usuario=root
db.password=TU_CONTRASEÑA_MYSQL
```

Sustituye el usuario y la contraseña por los de tu instalación. Si tu cuenta tiene contraseña vacía, deja `db.password=`. Si usas otro puerto, ajusta la URL.

Esta cuenta de MySQL se utiliza para la conexión JDBC. Las cuentas `admin` y de alumnos pertenecen a la app; puedes usar las de demostración o crearlas desde el primer acceso. `config.properties` está excluido de Git porque contiene las credenciales.

## 5. Ejecutar desde IntelliJ

1. Abre el panel **Maven**. Puedes mostrarlo desde **View → Tool Windows → Maven**.
2. Expande **Plugins → javafx**.
3. Haz doble clic en **javafx:run**.
4. Espera a que se abra el acceso al Sistema Escolar.

Para compilar el proyecto desde el IDE, utiliza **Lifecycle → package** en el panel Maven.

También puedes ejecutarlo desde una terminal con Maven instalado, ubicado en la carpeta que contiene `pom.xml`:

```bash
mvn clean javafx:run
```

## 6. Primer acceso y cuentas

Si ejecutaste `datos_prueba.sql`, usa estas cuentas ficticias:

| Rol | Usuario | Contraseña |
| --- | --- | --- |
| Administrador | `admin` | `AdminPrueba2026!` |
| Alumna Sofía | `1` | `AlumnoPrueba2026!` |
| Alumno Luis | `2` | `AlumnoPrueba2026!` |
| Alumna Ana | `3` | `AlumnoPrueba2026!` |

Con estas cuentas puedes entrar directamente y cambiar de rol usando **Cerrar sesión**. Las contraseñas de ejemplo se insertan como hashes PBKDF2 con una sal diferente por cuenta.

Si ejecutaste solo el esquema, cuando no existen usuarios aparece **Crear administrador**. El usuario será `admin`; escribe y confirma una contraseña de 8 a 128 caracteres. Después inicia sesión con esos datos.

Si ya creaste el administrador, utiliza su contraseña existente. La aplicación guarda las contraseñas mediante hash con sal.

Para crear el acceso de un alumno:

1. Entra como administrador y registra al alumno con su carrera.
2. Abre **Cuentas de alumnos**.
3. Selecciona al alumno, escribe y confirma su contraseña y pulsa **Crear cuenta**.
4. Indícale su ID de alumno y la contraseña asignada. Por ejemplo, el alumno con ID `25` entra con usuario `25`.

Cada alumno tiene una sola cuenta. En ese módulo puedes buscarla, restablecer su contraseña o eliminarla con confirmación. Restablecer conserva el alumno vinculado y eliminar la cuenta conserva su registro escolar. La cuenta administrativa queda fuera de estas operaciones.

## 7. Guía del administrador

Este orden permite preparar una escuela desde una base vacía:

| Paso | Módulo | Qué registrar o consultar |
| --- | --- | --- |
| 1 | Catálogos | Departamentos, periodos, aulas y conceptos de pago. |
| 2 | Carreras y materias | Carreras, materias y su asignación al plan de estudios por semestre. |
| 3 | Profesores y Alumnos | Profesor con departamento y alumno con carrera. |
| 4 | Grupos y horarios | Materia, profesor, periodo, aula, cupo y bloques de horario. |
| 5 | Inscripciones | Alumno, grupo y fecha. |
| 6 | Cuentas de alumnos | Usuario generado con el ID y contraseña de acceso. |
| 7 | Calificaciones y asistencias | Parciales, notas y presencia o ausencia por fecha. |
| 8 | Pagos | Alumno, concepto, monto recibido y fecha. |
| 9 | Reportes y dashboard | Revisar boletas, listas, saldos y totales. |

### Operaciones de los módulos

- **Buscar** filtra los registros; una búsqueda vacía muestra el listado completo.
- **Nuevo** limpia el formulario para dar de alta otro registro.
- Selecciona una fila para editarla y pulsa **Guardar cambios**.
- **Actualizar listado** recarga los datos y catálogos del módulo.
- **Eliminar seleccionado** pide confirmación y respeta las relaciones entre tablas. El estado explica qué relación impide borrar.
- **Cerrar sesión** vuelve al acceso y cierra las ventanas secundarias.

En el plan de estudios, cada pareja de carrera y materia aparece una sola vez. Un horario usa un día de lunes a domingo y horas `HH:mm` o `HH:mm:ss`; la hora final debe ser posterior a la inicial.

### Inscripciones e historial

La materia del grupo debe pertenecer al plan de la carrera del alumno. Se validan cupos y duplicados dentro de una transacción. El cupo también debe respetar la capacidad del aula y la cantidad de inscritos.

Una inscripción con notas o asistencias conserva su alumno y grupo; puedes corregir la fecha. Cuando no tiene ese historial, se permiten cambios de alumno o grupo que cumplan las validaciones.

Un grupo con inscritos conserva su materia y periodo. Puedes editar profesor, aula y cupo con las validaciones existentes. Las eliminaciones conservan las restricciones de las llaves foráneas.

### Calificaciones

Cada inscripción tiene **cuatro parciales**, del 1 al 4, y una nota de **0 a 100** por parcial, con hasta dos decimales.

| Estado | Regla |
| --- | --- |
| Pendiente | Falta capturar al menos un parcial. |
| Aprobada | Los cuatro parciales tienen al menos 70. |
| Reprobada | Están los cuatro y alguno tiene menos de 70. |

El promedio simple usa las notas capturadas y se redondea a dos decimales. Por ejemplo, `100, 100, 100, 60` da promedio `90` y estado **Reprobada**. Una nota vacía está pendiente; una nota de cero cuenta como capturada.

### Pagos y reportes

Un alumno puede tener varios abonos del mismo concepto. El monto base del concepto se propone al registrar un pago y puedes ajustarlo al importe recibido.

| Reporte | Filtro y contenido |
| --- | --- |
| Boleta | Alumno y periodo; materia, grupo, cuatro parciales, promedio y estado. |
| Lista de grupo | Grupo; alumnos inscritos, correo, carrera y fecha de inscripción. |
| Pagos pendientes | Todos los alumnos o uno; monto base, pagado y saldo por concepto. |

Para los pendientes, **cada concepto aplica una vez a cada alumno**. El saldo es el monto base actual menos la suma de sus pagos del concepto. Se muestran saldos positivos. Cada concepto se calcula por separado. Cambiar el monto base modifica el saldo calculado y conserva los importes de los pagos anteriores. Esta regla no calcula mensualidades ni vencimientos.

En reportes, pulsa **Actualizar catálogos** para recargar alumnos, periodos y grupos; después elige los filtros y genera el reporte. Cambiar un filtro limpia su tabla. En el dashboard, pulsa **Actualizar totales** después de realizar operaciones.

## 8. Guía del alumno

1. Entra con tu ID de alumno como usuario y la contraseña asignada por el administrador.
2. Revisa tu nombre y carrera en la cabecera.
3. Consulta las seis pestañas:

| Pestaña | Contenido |
| --- | --- |
| Materias | Materias del plan de tu carrera, con semestre, créditos y departamento. |
| Profesores | Profesores que imparten grupos de las materias de tu carrera. |
| Grupos | Grupos de tu carrera, con profesor, periodo, aula y cupo. |
| Horarios | Días y horas registrados para esos grupos. |
| Mis materias | Tus inscripciones en materias del plan actual de tu carrera. |
| Mis calificaciones | Tus cuatro parciales, promedio y estado por materia inscrita. |

4. Pulsa **Actualizar** para consultar cambios.
5. Usa **Cerrar sesión** al terminar.

El portal es de consulta. La carrera se obtiene del registro actual en MySQL y las calificaciones corresponden a la sesión del alumno. Las materias compartidas aparecen en las carreras que las incluyen en su plan. Los grupos y horarios indican los periodos registrados.

Si falta una materia o inscripción, pide al administrador que revise la carrera, el plan de estudios y la inscripción. Las inscripciones anteriores fuera del plan actual se conservan en los reportes administrativos. Para recuperar el acceso, el administrador puede restablecer tu contraseña.

## 9. Problemas comunes

| Situación | Qué revisar |
| --- | --- |
| No aparece el panel Maven | Abre `pom.xml` como proyecto Maven y sincronízalo. |
| JavaFX no inicia | Usa el objetivo `javafx:run`, confirma JDK 17 en el proyecto y en Maven Runner y revisa la descarga de dependencias. |
| No conecta con MySQL | Servidor encendido, puerto, base `escuela` y valores de `config.properties`. Comprueba la misma conexión desde Workbench. |
| La app indica que la base está incompleta o tiene otra escala | Comprueba que usas la base actual creada con `esquema.sql`. Para reemplazar una base antigua, sigue el paso 3. |
| Los datos de prueba marcan IDs duplicados | El archivo se carga una sola vez en una base recién creada y vacía. |
| El portal muestra materias vacías | Asigna materias a la carrera en **Carreras y materias → Plan de estudios**. |
| No aparecen materias cargadas | Revisa que el alumno esté inscrito y que la materia pertenezca a su plan actual. |
| No se puede eliminar un registro | Revisa el mensaje sobre las relaciones que todavía lo utilizan. |
| Los totales o listados están anteriores a un cambio | Usa el botón de actualización del módulo o vuelve a generar el reporte. |

## 10. Organización y verificaciones

- `model`: entidades y resultados de consultas.
- `dao` y `dao/impl`: interfaces y consultas JDBC con `PreparedStatement`.
- `service`: validaciones y autenticación.
- `controller`: controladores JavaFX.
- `util`: conexión, sesión, tareas y diálogos.
- `src/main/resources`: FXML, CSS y configuración.
- `sql`: solo `esquema.sql` y `datos_prueba.sql`.

Las vistas son `v_materias_carrera`, `v_grupos_carrera` y `v_boleta_alumno`. Los DAO aplican los filtros de la sesión; la boleta administrativa y el portal comparten el cálculo de calificaciones. Los roles se validan dentro de la app y la conexión JDBC usa la cuenta configurada de MySQL.

Las pruebas están en [verificacion](verificacion) y sus ejecuciones en [GitHub Actions](https://github.com/MauricioLanderos040705/ProyectoBD/actions). Cubren dashboard, CRUD, relaciones, usuarios, reportes, calificaciones y portal.

La [prueba integral](verificacion/VerificarIntegracion.java), definida en [verificar-integracion.yml](.github/workflows/verificar-integracion.yml), usa una base nueva sin datos de ejemplo. Crea catálogos con los DAO y realiza operaciones mediante controles JavaFX, comprobando inscripciones concurrentes, historial, abonos, reportes, roles, portal y bajas por relaciones. Se verifica con JDK 17, MySQL 8.4 y JavaFX en Linux con Xvfb.

La [verificación de los dos scripts](verificacion/VerificarDatosPrueba.java), definida en [verificar-datos-prueba.yml](.github/workflows/verificar-datos-prueba.yml), carga el esquema y los ejemplos en MySQL. Comprueba las 16 tablas, las tres vistas, los totales, las boletas, los saldos, las cuatro cuentas y el acceso por JavaFX a ambos roles. También repite el esquema para comprobar que conserva los datos actuales.

Las verificaciones de cada módulo preparan sus casos pequeños con [DatosVerificacion.java](verificacion/DatosVerificacion.java). Estos registros son independientes de los ejemplos que cargas para usar la app.
