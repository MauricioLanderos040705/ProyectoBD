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

La ventana inicial permite probar la conexión con MySQL. Para compilar el proyecto, ejecuta `mvn clean package`.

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
