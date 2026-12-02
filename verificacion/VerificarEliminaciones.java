import com.escuela.dao.impl.*;
import com.escuela.model.PlanEstudios;
import com.escuela.util.ConexionBD;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarEliminaciones {

    @FunctionalInterface
    private interface Accion {
        void ejecutar() throws Exception;
    }

    private record Caso(String tabla, String vista, boolean protegido, boolean cargaInicial,
                        Accion eliminar, Accion invalida, Accion inexistente) {
    }

    private static final List<Caso> casos = List.of(
        new Caso("alumnos", "tablaAlumnos", true, true,
                () -> new AlumnoDAOImpl().eliminar(1),
                () -> new AlumnoDAOImpl().eliminar(0),
                () -> new AlumnoDAOImpl().eliminar(999)),
        new Caso("profesores", "tablaProfesores", true, true,
                () -> new ProfesorDAOImpl().eliminar(1),
                () -> new ProfesorDAOImpl().eliminar(0),
                () -> new ProfesorDAOImpl().eliminar(999)),
        new Caso("carreras", "tablaCarreras", true, false,
                () -> new CarreraDAOImpl().eliminar(1),
                () -> new CarreraDAOImpl().eliminar(0),
                () -> new CarreraDAOImpl().eliminar(999)),
        new Caso("materias", "tablaMaterias", true, false,
                () -> new MateriaDAOImpl().eliminar(1),
                () -> new MateriaDAOImpl().eliminar(0),
                () -> new MateriaDAOImpl().eliminar(999)),
        new Caso("plan_estudios", "tablaPlan", false, false,
                () -> new PlanEstudiosDAOImpl().eliminar(1, 1),
                () -> new PlanEstudiosDAOImpl().eliminar(0, 1),
                () -> new PlanEstudiosDAOImpl().eliminar(999, 999)),
        new Caso("grupos", "tablaGrupos", true, false,
                () -> new GrupoDAOImpl().eliminar(1),
                () -> new GrupoDAOImpl().eliminar(0),
                () -> new GrupoDAOImpl().eliminar(999)),
        new Caso("horarios", "tablaHorarios", false, false,
                () -> new HorarioDAOImpl().eliminar(1),
                () -> new HorarioDAOImpl().eliminar(0),
                () -> new HorarioDAOImpl().eliminar(999)),
        new Caso("inscripciones", "tablaInscripciones", true, true,
                () -> new InscripcionDAOImpl().eliminar(1),
                () -> new InscripcionDAOImpl().eliminar(0),
                () -> new InscripcionDAOImpl().eliminar(999)),
        new Caso("calificaciones", "tablaCalificaciones", false, false,
                () -> new CalificacionDAOImpl().eliminar(1),
                () -> new CalificacionDAOImpl().eliminar(0),
                () -> new CalificacionDAOImpl().eliminar(999)),
        new Caso("asistencias", "tablaAsistencias", false, false,
                () -> new AsistenciaDAOImpl().eliminar(1),
                () -> new AsistenciaDAOImpl().eliminar(0),
                () -> new AsistenciaDAOImpl().eliminar(999)),
        new Caso("pagos", "tablaPagos", false, true,
                () -> new PagoDAOImpl().eliminar(1),
                () -> new PagoDAOImpl().eliminar(0),
                () -> new PagoDAOImpl().eliminar(999)),
        new Caso("departamentos", "tablaDepartamentos", true, false,
                () -> new DepartamentoDAOImpl().eliminar(1),
                () -> new DepartamentoDAOImpl().eliminar(0),
                () -> new DepartamentoDAOImpl().eliminar(999)),
        new Caso("periodos", "tablaPeriodos", true, false,
                () -> new PeriodoDAOImpl().eliminar(1),
                () -> new PeriodoDAOImpl().eliminar(0),
                () -> new PeriodoDAOImpl().eliminar(999)),
        new Caso("aulas", "tablaAulas", true, false,
                () -> new AulaDAOImpl().eliminar(1),
                () -> new AulaDAOImpl().eliminar(0),
                () -> new AulaDAOImpl().eliminar(999)),
        new Caso("conceptos_pago", "tablaConceptos", true, false,
                () -> new ConceptoPagoDAOImpl().eliminar(1),
                () -> new ConceptoPagoDAOImpl().eliminar(0),
                () -> new ConceptoPagoDAOImpl().eliminar(999))
    );
    private static Parent vista;
    private static Stage ventana;

    public static void main(String[] args) throws Exception {
        com.escuela.service.AutenticacionService acceso = new com.escuela.service.AutenticacionService();
        if (!acceso.hayUsuarios()) {
            acceso.crearPrimerAdministrador("PruebaAdmin2026!");
        }
        com.escuela.util.Sesion.iniciar(acceso.autenticar("admin", "PruebaAdmin2026!"));
        if (args.length > 0 && args[0].equals("vacia")) {
            for (Caso caso : casos) {
                esperarRechazo(caso.invalida(), "Selecciona");
                esperarRechazo(caso.inexistente(), "ya no existe");
            }
            esperarRechazo(() -> new PlanEstudiosDAOImpl().eliminar(1, 0), "Selecciona");
            System.out.println("Los 15 DAO rechazan claves inválidas y registros inexistentes.");
            return;
        }

        prepararDatos();
        Map<String, Long> antes = conteos();
        for (Caso caso : casos) {
            if (caso.protegido()) {
                esperarRelacion(caso.eliminar());
                comprobar(conteos().equals(antes), "Una eliminación bloqueada debe conservar todas las tablas.");
            }
        }
        System.out.println("MySQL verificado: diez tipos de registros protegidos por llaves foráneas, sin cascadas.");

        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            for (Caso caso : casos) {
                abrir(caso);
                enFx(() -> {
                    comprobar(boton("botonEliminar").isDisabled(), "Eliminar debe iniciar deshabilitado.");
                    seleccionar(caso, 1);
                    comprobar(!boton("botonEliminar").isDisabled(), "Seleccionar habilita Eliminar.");
                    responderConfirmacion(false);
                    comprobar(tabla(caso).getSelectionModel().getSelectedItem() != null, "Cancelar conserva la selección.");
                    return null;
                });
                comprobar(conteos().equals(antes), "Cancelar no cambia ninguna tabla.");
                if (caso.protegido()) {
                    String titulo = enFx(() -> texto("tituloFormulario"));
                    enFx(() -> { responderConfirmacion(true); return null; });
                    esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled()
                            && texto("estado").startsWith("No se puede eliminar")));
                    enFx(() -> {
                        comprobar(tabla(caso).getSelectionModel().getSelectedItem() != null
                                && texto("tituloFormulario").equals(titulo), "Una relación conserva la selección y el formulario.");
                        return null;
                    });
                    comprobar(conteos().equals(antes), "La interfaz conserva los datos al bloquear una relación.");
                }
                cerrar();
            }
            System.out.println("JavaFX verificado: los 15 módulos permiten cancelar y los diez padres explican sus relaciones.");

            String[] orden = {"calificaciones", "asistencias", "plan_estudios", "inscripciones", "horarios",
                    "pagos", "grupos", "alumnos", "profesores", "materias", "carreras",
                    "periodos", "aulas", "conceptos_pago", "departamentos"};
            for (String nombre : orden) {
                Caso caso = caso(nombre);
                abrir(caso);
                enFx(() -> {
                    seleccionar(caso, 1);
                    responderConfirmacion(true);
                    return null;
                });
                esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled()
                        && texto("mensajeFormulario").equals("Registro eliminado correctamente.")));
                enFx(() -> {
                    comprobar(tabla(caso).getSelectionModel().isEmpty() && boton("botonEliminar").isDisabled(),
                            "Eliminar limpia la selección y deshabilita el botón.");
                    comprobar(!contiene(caso, 1), "El listado debe recargarse sin el registro eliminado.");
                    return null;
                });
                comprobar(contar(nombre, nombre.equals("plan_estudios") ? "carrera_id = 1 AND materia_id = 1" : "id = 1") == 0,
                        "El registro debe desaparecer de MySQL.");
                comprobarDatosAjenos();
                cerrar();
                if (nombre.equals("calificaciones")) {
                    esperarRelacion(() -> new InscripcionDAOImpl().eliminar(1));
                }
                if (nombre.equals("plan_estudios")) {
                    comprobar(contar("plan_estudios", "carrera_id = 1 AND materia_id = 2") == 1
                            && contar("plan_estudios", "carrera_id = 2 AND materia_id = 1") == 1,
                            "La eliminación usa las dos partes de la clave del plan.");
                }
                if (nombre.equals("inscripciones")) {
                    esperarRelacion(() -> new GrupoDAOImpl().eliminar(1));
                    esperarRelacion(() -> new AlumnoDAOImpl().eliminar(1));
                }
                if (nombre.equals("grupos")) {
                    esperarRelacion(() -> new MateriaDAOImpl().eliminar(1));
                    new PlanEstudiosDAOImpl().eliminar(2, 1);
                }
                if (nombre.equals("alumnos")) {
                    esperarRelacion(() -> new CarreraDAOImpl().eliminar(1));
                    new PlanEstudiosDAOImpl().eliminar(1, 2);
                }
                if (nombre.equals("profesores")) {
                    esperarRelacion(() -> new DepartamentoDAOImpl().eliminar(1));
                }
            }
            System.out.println("Eliminación confirmada y recarga verificadas en las 15 pantallas, conservando registros ajenos.");
            verificarRegistroDesactualizado();
            verificarConexion();
        } finally {
            enFx(() -> {
                for (Window actual : Window.getWindows().toArray(Window[]::new)) {
                    actual.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("ELIMINACIONES VERIFICADAS CON MYSQL.");
    }

    private static void prepararDatos() throws Exception {
        // Base nueva del workflow: esquema.sql y datos_prueba.sql.
        try (Connection conexion = ConexionBD.getConexion(); Statement sql = conexion.createStatement()) {
            sql.executeUpdate("INSERT INTO carreras VALUES (2, 'Carrera conservada', 8)");
            sql.executeUpdate("INSERT INTO departamentos VALUES (2, 'Departamento conservado')");
            sql.executeUpdate("INSERT INTO periodos VALUES (2, 'Periodo conservado', '2027-01-01', '2027-06-30')");
            sql.executeUpdate("INSERT INTO aulas VALUES (2, 'B', '202', 30)");
            sql.executeUpdate("INSERT INTO conceptos_pago VALUES (3, 'Concepto conservado', 100.00)");
            sql.executeUpdate("INSERT INTO alumnos VALUES (2, 'Alumno', 'Conservado', '2005-01-01', 'conservado@example.com', 2)");
            sql.executeUpdate("INSERT INTO profesores VALUES (2, 'Profesor', 'Conservado', 'profesor.conservado@example.com', 2)");
            sql.executeUpdate("INSERT INTO materias VALUES (2, 'Materia conservada', 5, 2)");
            sql.executeUpdate("INSERT INTO plan_estudios VALUES (1, 1, 1), (2, 2, 1), (1, 2, 2), (2, 1, 2)");
            sql.executeUpdate("INSERT INTO grupos VALUES (2, 2, 2, 2, 2, 20)");
            sql.executeUpdate("INSERT INTO horarios VALUES (1, 1, 1, '08:00:00', '09:00:00'), (2, 2, 2, '09:00:00', '10:00:00')");
            sql.executeUpdate("INSERT INTO inscripciones VALUES (2, 2, 2, '2027-01-02')");
            sql.executeUpdate("INSERT INTO calificaciones VALUES (1, 1, 1, 8.00), (2, 2, 1, 9.00)");
            sql.executeUpdate("INSERT INTO asistencias VALUES (1, 1, '2026-08-18', 1), (2, 2, '2027-01-02', 1)");
            sql.executeUpdate("INSERT INTO pagos VALUES (1, 1, 1, 1500.00, '2026-08-18'), (2, 2, 3, 100.00, '2027-01-02')");
        }
    }

    private static void verificarRegistroDesactualizado() throws Exception {
        Caso caso = caso("conceptos_pago");
        abrir(caso);
        enFx(() -> { seleccionar(caso, 2); return null; });
        new ConceptoPagoDAOImpl().eliminar(2);
        enFx(() -> { responderConfirmacion(true); return null; });
        esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled() && texto("estado").contains("ya no existe")));
        comprobarDatosAjenos();
        cerrar();
        System.out.println("Un registro eliminado desde otra conexión informa que ya no existe.");
    }

    private static void verificarConexion() throws Exception {
        try (Connection conexion = ConexionBD.getConexion(); Statement sql = conexion.createStatement()) {
            sql.executeUpdate("INSERT INTO alumnos VALUES (3, 'Alumno', 'Reintento', '2005-01-01', 'reintento@example.com', 2)");
        }
        Caso caso = caso("alumnos");
        abrir(caso);
        enFx(() -> { seleccionar(caso, 3); return null; });
        Path ruta = Path.of("target/classes/config.properties");
        String configuracion = Files.readString(ruta);
        try {
            Files.writeString(ruta, configuracion.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { responderConfirmacion(true); return null; });
            esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled() && texto("estado").contains("No se pudo completar")));
            enFx(() -> {
                comprobar(tabla(caso).getSelectionModel().getSelectedItem() != null, "Un error conserva la selección.");
                return null;
            });
        } finally {
            Files.writeString(ruta, configuracion);
        }
        comprobar(contar("alumnos", "id = 3") == 1, "La conexión fallida no elimina datos.");
        enFx(() -> { responderConfirmacion(true); return null; });
        esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled()
                && texto("mensajeFormulario").equals("Registro eliminado correctamente.")));
        comprobar(contar("alumnos", "id = 3") == 0, "Se puede reintentar después de recuperar MySQL.");
        cerrar();
        System.out.println("Error de conexión y reintento de eliminación verificados.");
    }

    private static void abrir(Caso caso) throws Exception {
        enFx(() -> {
            FXMLLoader cargador = new FXMLLoader(VerificarEliminaciones.class.getResource("/fxml/" + caso.tabla() + ".fxml"));
            vista = cargador.load();
            ventana = new Stage();
            Scene escena = new Scene(vista, 1200, 750);
            escena.getStylesheets().add(VerificarEliminaciones.class.getResource("/css/estilos.css").toExternalForm());
            ventana.setScene(escena);
            ventana.show();
            if (!caso.cargaInicial()) {
                boton("botonActualizar").fire();
            }
            return null;
        });
        esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled() && !tabla(caso).getItems().isEmpty()));
    }

    private static void cerrar() throws Exception {
        enFx(() -> { ventana.close(); return null; });
    }

    private static void seleccionar(Caso caso, int id) throws Exception {
        TableView<?> tabla = tabla(caso);
        for (int fila = 0; fila < tabla.getItems().size(); fila++) {
            if (esRegistro(tabla.getItems().get(fila), id)) {
                tabla.getSelectionModel().select(fila);
                return;
            }
        }
        throw new AssertionError("No se encontró el registro " + id + " en " + caso.tabla());
    }

    private static boolean contiene(Caso caso, int id) throws Exception {
        for (Object fila : tabla(caso).getItems()) {
            if (esRegistro(fila, id)) {
                return true;
            }
        }
        return false;
    }

    private static boolean esRegistro(Object fila, int id) throws Exception {
        if (fila instanceof PlanEstudios plan) {
            return plan.getCarrera().getId() == id && plan.getMateria().getId() == id;
        }
        return ((Integer) fila.getClass().getMethod("getId").invoke(fila)) == id;
    }

    private static void responderConfirmacion(boolean confirmar) throws Exception {
        AtomicBoolean abierta = new AtomicBoolean();
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                DialogPane dialogo = (DialogPane) Window.getWindows().stream().map(w -> w.getScene().getRoot())
                        .filter(p -> p instanceof DialogPane).findFirst().orElseThrow();
                abierta.set(true);
                comprobar(dialogo.getHeaderText().contains("Eliminar"), "Debe pedir confirmación.");
                ButtonType cancelar = dialogo.getButtonTypes().stream().filter(b -> b.getText().equals("Cancelar")).findFirst().orElseThrow();
                comprobar(((Button) dialogo.lookupButton(cancelar)).isDefaultButton(), "Cancelar es la opción predeterminada.");
                ButtonType respuesta = dialogo.getButtonTypes().stream()
                        .filter(b -> b.getText().equals(confirmar ? "Eliminar" : "Cancelar")).findFirst().orElseThrow();
                ((Button) dialogo.lookupButton(respuesta)).fire();
            } catch (Throwable e) {
                error.set(e);
                for (Window actual : Window.getWindows().toArray(Window[]::new)) {
                    if (actual.getScene().getRoot() instanceof DialogPane) {
                        actual.hide();
                    }
                }
            }
        });
        boton("botonEliminar").fire();
        comprobar(abierta.get(), "Debe abrirse el diálogo antes de eliminar.");
        if (error.get() != null) {
            throw new AssertionError("Falló la confirmación.", error.get());
        }
    }

    private static void comprobarDatosAjenos() throws Exception {
        for (Caso caso : casos) {
            String condicion = caso.tabla().equals("plan_estudios") ? "carrera_id = 2 AND materia_id = 2"
                    : "id = " + (caso.tabla().equals("conceptos_pago") ? 3 : 2);
            comprobar(contar(caso.tabla(), condicion) == 1, "Se debe conservar el registro ajeno de " + caso.tabla());
        }
    }

    private static Map<String, Long> conteos() throws Exception {
        Map<String, Long> totales = new LinkedHashMap<>();
        for (Caso caso : casos) {
            totales.put(caso.tabla(), contar(caso.tabla(), "1 = 1"));
        }
        return totales;
    }

    private static long contar(String tabla, String condicion) throws Exception {
        // Nombres y condiciones definidos únicamente por esta verificación.
        try (Connection conexion = ConexionBD.getConexion(); Statement consulta = conexion.createStatement();
             ResultSet resultado = consulta.executeQuery("SELECT COUNT(*) FROM " + tabla + " WHERE " + condicion)) {
            resultado.next();
            return resultado.getLong(1);
        }
    }

    private static void esperarRelacion(Accion accion) throws Exception {
        try {
            accion.ejecutar();
            throw new AssertionError("MySQL debe rechazar un registro relacionado.");
        } catch (IllegalArgumentException e) {
            comprobar(e.getMessage().startsWith("No se puede eliminar") && e.getCause() instanceof SQLException
                    && ((SQLException) e.getCause()).getErrorCode() == 1451, "Debe informar la restricción de MySQL.");
        }
    }

    private static void esperarRechazo(Accion accion, String mensaje) throws Exception {
        try {
            accion.ejecutar();
            throw new AssertionError("La operación debe rechazarse.");
        } catch (IllegalArgumentException e) {
            comprobar(e.getMessage().contains(mensaje), "Mensaje de validación.");
        }
    }

    private static Caso caso(String tabla) {
        return casos.stream().filter(c -> c.tabla().equals(tabla)).findFirst().orElseThrow();
    }

    private static Button boton(String id) {
        return (Button) vista.lookup("#" + id);
    }

    private static TableView<?> tabla(Caso caso) {
        return (TableView<?>) vista.lookup("#" + caso.vista());
    }

    private static String texto(String id) {
        return ((Label) vista.lookup("#" + id)).getText();
    }

    private static void esperar(Callable<Boolean> condicion) throws Exception {
        for (int intento = 0; intento < 300; intento++) {
            if (condicion.call()) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("La operación agotó el tiempo de espera.");
    }

    private static <T> T enFx(Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get(30, TimeUnit.SECONDS);
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }
}
