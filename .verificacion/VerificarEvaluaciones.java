import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.util.ConexionBD;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarEvaluaciones {

    private static final CalificacionDAOImpl calificaciones = new CalificacionDAOImpl();
    private static final AsistenciaDAOImpl asistencias = new AsistenciaDAOImpl();
    private static final InscripcionDAOImpl inscripciones = new InscripcionDAOImpl();
    private static final LocalDate FECHA = LocalDate.of(2026, 8, 18);
    private static Parent vista;
    private static TabPane pestanas;

    public static void main(String[] args) throws Exception {
        Inscripcion base = inscripciones.listar().get(0);
        Alumno alumnoB = new Alumno(0, "Carla_%! O'Connor", "Prueba", LocalDate.of(2005, 1, 1),
                "carla@example.com", base.getAlumno().getCarrera());
        Alumno alumnoC = new Alumno(0, "Elena", "Prueba", LocalDate.of(2005, 1, 1),
                "elena@example.com", base.getAlumno().getCarrera());
        new AlumnoDAOImpl().guardar(alumnoB);
        new AlumnoDAOImpl().guardar(alumnoC);
        Inscripcion segunda = new Inscripcion(0, alumnoB, base.getGrupo(), FECHA);
        Inscripcion tercera = new Inscripcion(0, alumnoC, base.getGrupo(), FECHA);
        inscripciones.guardar(segunda);
        inscripciones.guardar(tercera);
        comprobar(calificaciones.listar().isEmpty() && asistencias.listar().isEmpty(),
                "Los listados deben comenzar vacíos.");

        Calificacion primeraNota = new Calificacion(0, base, 1, new BigDecimal("8.50"));
        Calificacion otraNota = new Calificacion(0, base, 2, BigDecimal.ZERO);
        Calificacion notaSegunda = new Calificacion(0, segunda, 1, BigDecimal.TEN);
        calificaciones.guardar(primeraNota);
        calificaciones.guardar(otraNota);
        calificaciones.guardar(notaSegunda);
        comprobar(primeraNota.getId() > 0 && calificaciones.listar().size() == 3,
                "Debe dar de alta calificaciones y admitir 0 y 10.");
        rechazo(() -> calificaciones.guardar(new Calificacion(0, base, 1, BigDecimal.ONE)), "Ya existe");
        Calificacion editada = new Calificacion(primeraNota.getId(), tercera, 3, new BigDecimal("9.75"));
        calificaciones.actualizar(editada);
        calificaciones.actualizar(editada);
        Calificacion leida = nota(primeraNota.getId());
        comprobar(leida.getInscripcion().getId() == tercera.getId() && leida.getParcial() == 3
                && leida.getNota().compareTo(new BigDecimal("9.75")) == 0 && calificaciones.listar().size() == 3,
                "Debe editar los tres campos conservando el ID.");
        rechazo(() -> calificaciones.actualizar(new Calificacion(otraNota.getId(), segunda, 1, BigDecimal.ONE)), "Ya existe");
        comprobar(nota(otraNota.getId()).getInscripcion().getId() == base.getId()
                && nota(otraNota.getId()).getParcial() == 2
                && nota(otraNota.getId()).getNota().compareTo(BigDecimal.ZERO) == 0,
                "El conflicto de edición debe conservar la calificación original.");
        for (String valor : new String[]{"-0.01", "10.01", "8.555"}) {
            rechazo(() -> calificaciones.guardar(new Calificacion(0, base, 4, new BigDecimal(valor))), null);
        }
        rechazo(() -> calificaciones.guardar(new Calificacion(0, base, 0, BigDecimal.ONE)), "parcial");
        rechazo(() -> calificaciones.guardar(new Calificacion(0, base, 256, BigDecimal.ONE)), "parcial");
        rechazo(() -> calificaciones.guardar(new Calificacion(0, base, 4, null)), "nota");
        rechazo(() -> calificaciones.actualizar(new Calificacion(Integer.MAX_VALUE, base, 4, BigDecimal.ONE)), "ya no existe");

        Asistencia primeraAsistencia = new Asistencia(0, base, FECHA, true);
        Asistencia otraAsistencia = new Asistencia(0, base, FECHA.plusDays(1), false);
        Asistencia asistenciaSegunda = new Asistencia(0, segunda, FECHA, true);
        asistencias.guardar(primeraAsistencia);
        asistencias.guardar(otraAsistencia);
        asistencias.guardar(asistenciaSegunda);
        comprobar(primeraAsistencia.getId() > 0 && asistencias.listar().size() == 3
                && !asistencia(otraAsistencia.getId()).isPresente(), "Debe guardar presencias y ausencias.");
        rechazo(() -> asistencias.guardar(new Asistencia(0, base, FECHA, false)), "Ya existe");
        Asistencia asistenciaEditada = new Asistencia(primeraAsistencia.getId(), tercera, FECHA.plusDays(2), false);
        asistencias.actualizar(asistenciaEditada);
        asistencias.actualizar(asistenciaEditada);
        Asistencia recuperada = asistencia(primeraAsistencia.getId());
        comprobar(recuperada.getInscripcion().getId() == tercera.getId() && recuperada.getFecha().equals(FECHA.plusDays(2))
                && !recuperada.isPresente() && asistencias.listar().size() == 3,
                "Debe editar inscripción, fecha y presencia conservando el ID.");
        rechazo(() -> asistencias.actualizar(new Asistencia(otraAsistencia.getId(), segunda, FECHA, true)), "Ya existe");
        comprobar(asistencia(otraAsistencia.getId()).getInscripcion().getId() == base.getId()
                && asistencia(otraAsistencia.getId()).getFecha().equals(FECHA.plusDays(1))
                && !asistencia(otraAsistencia.getId()).isPresente(), "El conflicto debe conservar la asistencia original.");
        rechazo(() -> asistencias.guardar(new Asistencia(0, base, null, false)), "fecha");
        rechazo(() -> asistencias.guardar(new Asistencia(0, base, LocalDate.of(999, 1, 1), false)), "fecha");
        rechazo(() -> asistencias.actualizar(new Asistencia(Integer.MAX_VALUE, base, FECHA.plusDays(3), true)), "ya no existe");

        Inscripcion inexistente = new Inscripcion(Integer.MAX_VALUE, base.getAlumno(), base.getGrupo(), FECHA);
        Calificacion notaFallida = new Calificacion(0, inexistente, 4, BigDecimal.ONE);
        Asistencia asistenciaFallida = new Asistencia(0, inexistente, FECHA, true);
        rechazo(() -> calificaciones.guardar(notaFallida), null);
        rechazo(() -> asistencias.guardar(asistenciaFallida), null);
        rechazo(() -> calificaciones.actualizar(new Calificacion(otraNota.getId(), inexistente, 4, BigDecimal.ONE)), null);
        rechazo(() -> asistencias.actualizar(new Asistencia(otraAsistencia.getId(), inexistente, FECHA, true)), null);
        comprobar(notaFallida.getId() == 0 && asistenciaFallida.getId() == 0
                && calificaciones.listar().size() == 3 && asistencias.listar().size() == 3,
                "Los fallos por inscripción inexistente no deben guardar parcialmente.");
        comprobar(calificaciones.buscar("%").size() == 1 && asistencias.buscar("%").size() == 1
                && calificaciones.buscar("_").size() == 1 && asistencias.buscar("_").size() == 1
                && calificaciones.buscar("O'Connor").size() == 1 && asistencias.buscar("O'Connor").size() == 1,
                "Las búsquedas deben tratar caracteres especiales como texto literal.");
        comprobar(calificaciones.buscar("' OR 1=1 --").isEmpty() && asistencias.buscar("' OR 1=1 --").isEmpty()
                && calificaciones.buscar(null).size() == 3 && asistencias.buscar(null).size() == 3,
                "Debe parametrizar búsquedas y listar sin filtro.");
        comprobar(calificaciones.buscar(alumnoB.getCorreo().toUpperCase()).size() == 1
                && asistencias.buscar("2026-2").size() == 3, "Debe buscar por correo y periodo.");
        System.out.println("DAO verificados: altas, edición, precisión decimal, presencias, ausencias, búsquedas y rechazos sin pérdida de datos.");

        List<String> notasConcurrentes = competir(List.of(
                () -> calificaciones.guardar(new Calificacion(0, segunda, 50, new BigDecimal("6.50"))),
                () -> calificaciones.guardar(new Calificacion(0, segunda, 50, new BigDecimal("7.50")))));
        List<String> asistenciasConcurrentes = competir(List.of(
                () -> asistencias.guardar(new Asistencia(0, segunda, FECHA.plusDays(10), true)),
                () -> asistencias.guardar(new Asistencia(0, segunda, FECHA.plusDays(10), false))));
        comprobar(notasConcurrentes.stream().filter("OK"::equals).count() == 1
                && asistenciasConcurrentes.stream().filter("OK"::equals).count() == 1
                && calificaciones.listar().size() == 4 && asistencias.listar().size() == 4,
                "MySQL debe admitir un solo registro por clave incluso con altas simultáneas.");
        System.out.println("Duplicados concurrentes verificados en MySQL para parcial e inscripción-fecha.");

        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                Stage principal = new Stage();
                new App().start(principal);
                principal.getScene().getRoot().applyCss();
                principal.getScene().getRoot().layout();
                var ultimoControl = principal.getScene().lookup("#estadoConexion");
                comprobar(ultimoControl.localToScene(ultimoControl.getBoundsInLocal()).getMaxY()
                        <= principal.getScene().getHeight() + 1, "Los accesos de la ventana principal deben caber.");
                ((Button) principal.getScene().lookup("#botonEvaluaciones")).fire();
                ((Button) principal.getScene().lookup("#botonEvaluaciones")).fire();
                comprobar(Window.getWindows().stream().filter(w -> w instanceof Stage
                        && ((Stage) w).getTitle().equals("Calificaciones y asistencias")).count() == 1,
                        "Debe abrir una sola ventana del módulo.");
                pestanas = (TabPane) ventana("Calificaciones y asistencias").getScene().getRoot();
                vista = (Parent) pestanas.getTabs().get(0).getContent();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> tabla("tablaCalificaciones").getItems().size()) == calificaciones.listar().size(),
                    "Debe listar las calificaciones de MySQL.");
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona"), "Debe exigir inscripción.");
                elegir(segunda.getId());
                texto("campoParcial").setText("primero");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entero"), "Debe validar parcial entero.");
                texto("campoParcial").setText("0");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entre 1 y 255"), "Debe validar parcial positivo.");
                texto("campoParcial").setText("20");
                texto("campoNota").setText("nota");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("numérica"), "Debe validar nota numérica.");
                texto("campoNota").setText("10.01");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entre 0 y 10"), "Debe validar rango de nota.");
                texto("campoNota").setText("8.555");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("dos decimales"), "Debe validar precisión decimal.");
                texto("campoNota").setText("8,50");
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Calificacion notaUI = calificaciones.listar().stream()
                    .filter(n -> n.getInscripcion().getId() == segunda.getId() && n.getParcial() == 20).findFirst().orElseThrow();
            comprobar(calificaciones.listar().size() == 5 && notaUI.getNota().compareTo(new BigDecimal("8.50")) == 0,
                    "Debe guardar una sola calificación y aceptar coma decimal.");
            enFx(() -> {
                seleccionar("tablaCalificaciones", item -> ((Calificacion) item).getId() == notaUI.getId());
                comprobar(texto("campoParcial").getText().equals("20") && texto("campoNota").getText().equals("8.50"),
                        "La fila debe cargar parcial y nota.");
                elegir(tercera.getId());
                texto("campoParcial").setText("21");
                texto("campoNota").setText("9.25");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(nota(notaUI.getId()).getInscripcion().getId() == tercera.getId()
                    && nota(notaUI.getId()).getParcial() == 21
                    && nota(notaUI.getId()).getNota().compareTo(new BigDecimal("9.25")) == 0
                    && calificaciones.listar().size() == 5, "La edición visual debe persistir todos los campos.");
            enFx(() -> {
                elegir(tercera.getId());
                texto("campoParcial").setText("21");
                texto("campoNota").setText("7");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("Ya existe una calificación")
                    && nota(notaUI.getId()).getNota().compareTo(new BigDecimal("9.25")) == 0,
                    "Debe informar el duplicado y conservar la nota.");
            buscar(alumnoC.getCorreo());
            comprobar(enFx(() -> tabla("tablaCalificaciones").getItems().size()) == calificaciones.buscar(alumnoC.getCorreo()).size(),
                    "Debe buscar calificaciones por correo.");
            buscar("sin coincidencias");
            comprobar(enFx(() -> tabla("tablaCalificaciones").getItems().isEmpty()), "Debe mostrar búsquedas sin resultados.");
            buscar("");

            abrirPestana(1);
            comprobar(enFx(() -> tabla("tablaAsistencias").getItems().size()) == asistencias.listar().size(),
                    "Debe listar las asistencias de MySQL.");
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona"), "Debe exigir inscripción para asistencia.");
                elegir(segunda.getId());
                fecha().getEditor().setText("fecha incorrecta");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("fecha válida"), "Debe validar el texto de la fecha.");
                fecha().getEditor().clear();
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona una fecha"), "Debe exigir una fecha.");
                escribirFecha(FECHA.plusDays(20));
                presente().setSelected(false);
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Asistencia asistenciaUI = asistencias.listar().stream().filter(a -> a.getInscripcion().getId() == segunda.getId()
                    && a.getFecha().equals(FECHA.plusDays(20))).findFirst().orElseThrow();
            comprobar(asistencias.listar().size() == 5 && !asistenciaUI.isPresente(), "Debe guardar una sola ausencia.");
            enFx(() -> {
                seleccionar("tablaAsistencias", item -> ((Asistencia) item).getId() == asistenciaUI.getId());
                comprobar(!presente().isSelected() && fecha().getValue().equals(FECHA.plusDays(20)),
                        "La fila debe cargar fecha y ausencia.");
                elegir(tercera.getId());
                escribirFecha(FECHA.plusDays(21));
                presente().setSelected(true);
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(asistencia(asistenciaUI.getId()).getInscripcion().getId() == tercera.getId()
                    && asistencia(asistenciaUI.getId()).getFecha().equals(FECHA.plusDays(21))
                    && asistencia(asistenciaUI.getId()).isPresente() && asistencias.listar().size() == 5,
                    "La edición visual debe persistir todos los campos.");
            enFx(() -> {
                elegir(tercera.getId());
                escribirFecha(FECHA.plusDays(21));
                presente().setSelected(false);
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("Ya existe una asistencia")
                    && asistencia(asistenciaUI.getId()).isPresente(), "Debe rechazar el duplicado sin cambiar presencia.");

            Path ruta = Path.of("target/classes/config.properties");
            String config = Files.readString(ruta);
            enFx(() -> {
                fecha().getEditor().setText("incorrecta");
                boton("botonNuevo").fire();
                comprobar(combo().getValue() == null && presente().isSelected()
                        && fecha().getEditor().getText().equals(fecha().getConverter().toString(LocalDate.now())),
                        "Nuevo debe restaurar todos los controles, incluso después de una fecha inválida.");
                elegir(segunda.getId());
                escribirFecha(FECHA.plusDays(22));
                presente().setSelected(false);
                return null;
            });
            Files.writeString(ruta, config.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("No se pudo completar")
                    && enFx(() -> fecha().getValue()).equals(FECHA.plusDays(22))
                    && !enFx(() -> presente().isSelected()), "El error debe conservar los datos escritos.");
            Files.writeString(ruta, config);
            comprobar(asistencias.listar().size() == 5, "Un fallo de conexión no debe guardar parcialmente.");
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(asistencias.listar().size() == 6, "Debe permitir reintentar una sola alta.");
            buscar(alumnoC.getCorreo());
            comprobar(enFx(() -> tabla("tablaAsistencias").getItems().size()) == asistencias.buscar(alumnoC.getCorreo()).size(),
                    "Debe buscar asistencias por correo.");
            buscar("sin coincidencias");
            comprobar(enFx(() -> tabla("tablaAsistencias").getItems().isEmpty()), "Debe manejar resultados vacíos.");
            buscar("");
            enFx(() -> { boton("botonActualizar").fire(); return null; });
            esperarDisponible();
            System.out.println("JavaFX verificado: listado, búsqueda, alta, edición, validaciones, ausencia, duplicados y reintentos.");

            inscripciones.actualizar(new Inscripcion(base.getId(), base.getAlumno(), base.getGrupo(), FECHA.plusDays(40)));
            comprobar(nota(otraNota.getId()).getInscripcion().getFecha().equals(FECHA.plusDays(40))
                    && asistencia(otraAsistencia.getId()).getInscripcion().getFecha().equals(FECHA.plusDays(40))
                    && asistencia(otraAsistencia.getId()).getFecha().equals(FECHA.plusDays(1)),
                    "Debe distinguir la fecha de asistencia de la fecha de inscripción y conservar sus relaciones.");
            Parent inscripcionesVista = enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonInscripciones")).fire();
                return ventana("Inscripciones").getScene().getRoot();
            });
            esperar(() -> enFx(() -> !inscripcionesVista.lookup("#contenido").isDisabled()));
            comprobar(enFx(() -> ((TableView<?>) inscripcionesVista.lookup("#tablaInscripciones")).getItems().size()) == 3,
                    "Debe conservar el módulo de inscripciones después de reutilizar su lectura.");
            for (String modulo : new String[]{"Alumnos", "Profesores"}) {
                Parent anterior = enFx(() -> {
                    ((Button) ventana("Sistema Escolar").getScene().lookup("#boton" + modulo)).fire();
                    return ventana(modulo).getScene().getRoot();
                });
                esperar(() -> enFx(() -> !anterior.lookup("#contenido").isDisabled()));
                comprobar(enFx(() -> ((TableView<?>) anterior.lookup("#tabla" + modulo)).getItems().size()) > 0,
                        "Debe conservar " + modulo);
            }
            System.out.println("Navegación principal, inscripciones, alumnos y profesores verificados.");
        } finally {
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("CALIFICACIONES Y ASISTENCIAS VERIFICADAS CON MYSQL.");
    }

    private static Calificacion nota(int id) throws SQLException {
        return calificaciones.listar().stream().filter(n -> n.getId() == id).findFirst().orElseThrow();
    }

    private static Asistencia asistencia(int id) throws SQLException {
        return asistencias.listar().stream().filter(a -> a.getId() == id).findFirst().orElseThrow();
    }

    private static List<String> competir(List<Operacion> operaciones) throws Exception {
        ExecutorService ejecutor = Executors.newFixedThreadPool(operaciones.size());
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            List<Future<String>> resultados = new ArrayList<>();
            for (Operacion operacion : operaciones) {
                resultados.add(ejecutor.submit(() -> {
                    inicio.await(20, TimeUnit.SECONDS);
                    try {
                        operacion.ejecutar();
                        return "OK";
                    } catch (IllegalArgumentException esperado) {
                        return esperado.getMessage();
                    }
                }));
            }
            inicio.countDown();
            List<String> mensajes = new ArrayList<>();
            for (Future<String> resultado : resultados) {
                mensajes.add(resultado.get(30, TimeUnit.SECONDS));
            }
            return mensajes;
        } finally {
            inicio.countDown();
            ejecutor.shutdownNow();
        }
    }

    private static void rechazo(Operacion operacion, String texto) throws Exception {
        try {
            operacion.ejecutar();
        } catch (SQLException | IllegalArgumentException esperado) {
            comprobar(texto == null || esperado.getMessage().contains(texto), "Debe mostrar el motivo del rechazo.");
            return;
        }
        throw new AssertionError("Se debió rechazar la operación.");
    }

    private interface Operacion {
        void ejecutar() throws SQLException;
    }

    private static void abrirPestana(int indice) throws Exception {
        enFx(() -> {
            pestanas.getSelectionModel().select(indice);
            vista = (Parent) pestanas.getSelectionModel().getSelectedItem().getContent();
            return null;
        });
        esperarDisponible();
    }

    private static void buscar(String filtro) throws Exception {
        enFx(() -> {
            texto("campoBusqueda").setText(filtro);
            boton("botonBuscar").fire();
            return null;
        });
        esperarDisponible();
    }

    @SuppressWarnings("unchecked")
    private static TableView<Object> tabla(String id) {
        return (TableView<Object>) vista.lookup("#" + id);
    }

    private static void seleccionar(String id, Predicate<Object> filtro) {
        TableView<Object> tabla = tabla(id);
        tabla.getSelectionModel().select(tabla.getItems().stream().filter(filtro).findFirst().orElseThrow());
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<Inscripcion> combo() {
        return (ComboBox<Inscripcion>) vista.lookup("#comboInscripcion");
    }

    private static void elegir(int id) {
        combo().setValue(combo().getItems().stream().filter(i -> i.getId() == id).findFirst().orElseThrow());
    }

    private static void escribirFecha(LocalDate valor) {
        fecha().setValue(valor);
        fecha().getEditor().setText(fecha().getConverter().toString(valor));
    }

    private static Stage ventana(String titulo) {
        return (Stage) Window.getWindows().stream().filter(w -> w instanceof Stage
                && ((Stage) w).getTitle().equals(titulo)).findFirst().orElseThrow();
    }

    private static Button boton(String id) {
        return (Button) vista.lookup("#" + id);
    }

    private static TextField texto(String id) {
        return (TextField) vista.lookup("#" + id);
    }

    private static DatePicker fecha() {
        return (DatePicker) vista.lookup("#fechaAsistencia");
    }

    private static CheckBox presente() {
        return (CheckBox) vista.lookup("#casillaPresente");
    }

    private static String mensaje() {
        return ((Label) vista.lookup("#mensajeFormulario")).getText();
    }

    private static String estado() {
        return ((Label) vista.lookup("#estado")).getText();
    }

    private static void esperarDisponible() throws Exception {
        esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled()));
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
