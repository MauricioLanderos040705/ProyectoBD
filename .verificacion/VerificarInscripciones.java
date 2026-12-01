import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.util.ConexionBD;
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

public class VerificarInscripciones {

    private static final InscripcionDAOImpl dao = new InscripcionDAOImpl();
    private static final GrupoDAOImpl grupos = new GrupoDAOImpl();
    private static final AlumnoDAOImpl alumnos = new AlumnoDAOImpl();
    private static final LocalDate FECHA = LocalDate.of(2026, 8, 18);
    private static Grupo base;
    private static Carrera carrera;
    private static Parent vista;
    private static int secuencia;

    public static void main(String[] args) throws Exception {
        base = grupos.listar().get(0);
        carrera = new CarreraDAOImpl().listar().get(0);
        comprobar(dao.listar().size() == 1 && dao.listar().get(0).getAlumno().getCorreo().equals("sofia.rivera@example.com"),
                "Debe leer la inscripción anterior a este módulo.");
        Alumno a = alumno("Carla_%! O'Connor");
        Alumno b = alumno("Beto");
        Alumno c = alumno("Celia");
        Alumno d = alumno("Diego");
        Alumno e = alumno("Elena");
        Grupo origen = grupo(2);
        Grupo destino = grupo(1);
        Grupo duplicado = grupo(2);
        Inscripcion primera = new Inscripcion(0, a, origen, FECHA);
        dao.guardar(primera);
        Inscripcion segunda = new Inscripcion(0, b, origen, FECHA);
        dao.guardar(segunda);
        comprobar(primera.getId() > 0 && contar(origen) == 2, "Debe dar de alta y contar las inscripciones.");
        esperarRechazo(() -> dao.guardar(new Inscripcion(0, a, origen, FECHA)), "ya está inscrito");
        esperarRechazo(() -> dao.guardar(new Inscripcion(0, c, origen, FECHA)), "cupo");
        comprobar(contar(origen) == 2, "Los rechazos deben conservar el cupo ocupado.");
        dao.actualizar(new Inscripcion(primera.getId(), a, origen, FECHA.plusDays(1)));
        dao.actualizar(new Inscripcion(primera.getId(), a, origen, FECHA.plusDays(1)));
        comprobar(inscripcion(primera.getId()).getFecha().equals(FECHA.plusDays(1)),
                "Debe permitir editar y guardar sin cambios en un grupo lleno.");
        comprobar(dao.buscar("%").size() == 1 && dao.buscar("_").size() == 1 && dao.buscar("O'Connor").size() == 1
                && dao.buscar("' OR 1=1 --").isEmpty(), "Debe buscar caracteres literales y parametrizar consultas.");
        comprobar(dao.buscar(null).size() == dao.listar().size()
                && dao.buscar(a.getCorreo().toUpperCase()).size() == 1, "Debe buscar sin filtro y por correo.");
        dao.actualizar(new Inscripcion(primera.getId(), c, origen, FECHA.plusDays(2)));
        Inscripcion existente = new Inscripcion(0, c, duplicado, FECHA);
        dao.guardar(existente);
        esperarRechazo(() -> dao.actualizar(new Inscripcion(primera.getId(), c, duplicado, FECHA)), "ya está inscrito");
        comprobar(inscripcion(primera.getId()).getGrupo().getId() == origen.getId()
                && contar(duplicado) == 1 && contar(origen) == 2, "La edición duplicada debe hacer rollback.");
        Inscripcion ocupaDestino = new Inscripcion(0, d, destino, FECHA);
        dao.guardar(ocupaDestino);
        esperarRechazo(() -> dao.actualizar(new Inscripcion(primera.getId(), c, destino, FECHA)), "cupo");
        comprobar(inscripcion(primera.getId()).getGrupo().getId() == origen.getId(), "No debe liberar el origen si el destino está lleno.");

        try (Connection conexion = ConexionBD.getConexion()) {
            try (PreparedStatement consulta = conexion.prepareStatement(
                    "INSERT INTO calificaciones (inscripcion_id, parcial, nota) VALUES (?, 1, 9)")) {
                consulta.setInt(1, primera.getId());
                consulta.executeUpdate();
            }
            try (PreparedStatement consulta = conexion.prepareStatement(
                    "INSERT INTO asistencias (inscripcion_id, fecha, presente) VALUES (?, '2026-08-18', 1)")) {
                consulta.setInt(1, primera.getId());
                consulta.executeUpdate();
            }
        }
        Grupo libre = grupo(1);
        dao.actualizar(new Inscripcion(primera.getId(), e, libre, FECHA.plusDays(3)));
        Inscripcion leida = inscripcion(primera.getId());
        comprobar(leida.getAlumno().getId() == e.getId() && leida.getGrupo().getId() == libre.getId()
                && leida.getFecha().equals(FECHA.plusDays(3)) && contar(origen) == 1 && contar(libre) == 1,
                "Debe editar los tres campos conservando el ID y trasladar el cupo.");
        dao.guardar(new Inscripcion(0, a, origen, FECHA));
        comprobar(contar(origen) == 2, "El traslado debe liberar un lugar en el grupo anterior.");
        Grupo vacio = grupo(2);
        Alumno inexistente = new Alumno(-1, "No", "Existe", LocalDate.of(2005, 1, 1), "no@example.com", carrera);
        esperarRechazo(() -> dao.actualizar(new Inscripcion(primera.getId(), inexistente, vacio, FECHA)), null);
        Inscripcion altaFallida = new Inscripcion(0, inexistente, vacio, FECHA);
        esperarRechazo(() -> dao.guardar(altaFallida), null);
        esperarRechazo(() -> dao.actualizar(new Inscripcion(Integer.MAX_VALUE, a, vacio, FECHA)), "ya no existe");
        esperarRechazo(() -> dao.guardar(new Inscripcion(0, a, vacio, LocalDate.of(999, 1, 1))), "año");
        comprobar(altaFallida.getId() == 0 && contar(vacio) == 0
                && inscripcion(primera.getId()).getGrupo().getId() == libre.getId(), "Los errores deben hacer rollback completo.");
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(
                     "SELECT (SELECT COUNT(*) FROM calificaciones WHERE inscripcion_id = ?) + "
                     + "(SELECT COUNT(*) FROM asistencias WHERE inscripcion_id = ?)")) {
            consulta.setInt(1, primera.getId());
            consulta.setInt(2, primera.getId());
            try (ResultSet resultado = consulta.executeQuery()) {
                resultado.next();
                comprobar(resultado.getInt(1) == 2, "La edición debe conservar los registros relacionados.");
            }
        }
        System.out.println("DAO verificado: listado, búsquedas, altas, edición, cupos, duplicados y rollback con relaciones existentes.");

        Grupo ultimoLugar = grupo(1);
        List<Inscripcion> competidoras = new ArrayList<>();
        for (int indice = 0; indice < 6; indice++) {
            competidoras.add(new Inscripcion(0, alumno("Concurrente" + indice), ultimoLugar, FECHA));
        }
        List<String> altas = competir(competidoras.stream().<Operacion>map(i -> () -> dao.guardar(i)).toList());
        comprobar(exitos(altas) == 1 && contar(ultimoLugar) == 1
                && competidoras.stream().filter(i -> i.getId() > 0).count() == 1,
                "Solo una alta debe obtener el último lugar.");

        Grupo paraDuplicados = grupo(10);
        Alumno unico = alumno("Duplicados");
        List<Operacion> repetidas = new ArrayList<>();
        for (int indice = 0; indice < 4; indice++) {
            repetidas.add(() -> dao.guardar(new Inscripcion(0, unico, paraDuplicados, FECHA)));
        }
        List<String> duplicadas = competir(repetidas);
        comprobar(exitos(duplicadas) == 1 && contar(paraDuplicados) == 1
                && duplicadas.stream().filter(x -> x.contains("ya está inscrito")).count() == 3,
                "Las altas simultáneas del mismo alumno deben rechazar duplicados.");

        Grupo mixtoOrigen = grupo(2);
        Grupo mixtoDestino = grupo(1);
        Alumno seMueve = alumno("Mover");
        Alumno nuevo = alumno("Nuevo");
        Inscripcion movimiento = new Inscripcion(0, seMueve, mixtoOrigen, FECHA);
        dao.guardar(movimiento);
        List<String> mezcla = competir(List.of(
                () -> dao.actualizar(new Inscripcion(movimiento.getId(), seMueve, mixtoDestino, FECHA.plusDays(1))),
                () -> dao.guardar(new Inscripcion(0, nuevo, mixtoDestino, FECHA))));
        comprobar(exitos(mezcla) == 1 && contar(mixtoDestino) == 1, "Un alta y un traslado deben respetar el último lugar.");
        if (mezcla.get(0).equals("OK")) {
            comprobar(contar(mixtoOrigen) == 0, "El traslado confirmado debe liberar el origen.");
        } else {
            comprobar(contar(mixtoOrigen) == 1 && inscripcion(movimiento.getId()).getFecha().equals(FECHA),
                    "El traslado rechazado debe conservar el origen y su fecha.");
        }

        Grupo cruzadoA = grupo(2);
        Grupo cruzadoB = grupo(2);
        Inscripcion cruzadaA = new Inscripcion(0, alumno("CruzadaA"), cruzadoA, FECHA);
        Inscripcion cruzadaB = new Inscripcion(0, alumno("CruzadaB"), cruzadoB, FECHA);
        dao.guardar(cruzadaA);
        dao.guardar(cruzadaB);
        List<String> cruces = competir(List.of(
                () -> dao.actualizar(new Inscripcion(cruzadaA.getId(), cruzadaA.getAlumno(), cruzadoB, FECHA)),
                () -> dao.actualizar(new Inscripcion(cruzadaB.getId(), cruzadaB.getAlumno(), cruzadoA, FECHA))));
        comprobar(exitos(cruces) == 2 && contar(cruzadoA) == 1 && contar(cruzadoB) == 1
                && inscripcion(cruzadaA.getId()).getGrupo().getId() == cruzadoB.getId()
                && inscripcion(cruzadaB.getId()).getGrupo().getId() == cruzadoA.getId(),
                "Los traslados cruzados deben respetar el orden de bloqueo.");

        Grupo reduccion = grupo(2);
        dao.guardar(new Inscripcion(0, alumno("YaInscrito"), reduccion, FECHA));
        Alumno intentaEntrar = alumno("IntentaEntrar");
        List<String> cupos = competir(List.of(
                () -> dao.guardar(new Inscripcion(0, intentaEntrar, reduccion, FECHA)),
                () -> grupos.actualizar(new Grupo(reduccion.getId(), reduccion.getMateria(), reduccion.getProfesor(),
                        reduccion.getPeriodo(), reduccion.getAula(), 1))));
        int cupoFinal = grupos.listar().stream().filter(g -> g.getId() == reduccion.getId()).findFirst().orElseThrow().getCupo();
        comprobar(exitos(cupos) == 1 && contar(reduccion) <= cupoFinal,
                "Reducir el cupo e inscribir al mismo tiempo debe mantener un estado válido.");
        System.out.println("Concurrencia verificada: último lugar, duplicados, alta contra edición, traslados cruzados y cambio de cupo.");

        Alumno uiA = alumno("UIUno");
        Alumno uiB = alumno("UIDos");
        Alumno uiC = alumno("UITres");
        Grupo uiOrigen = grupo(2);
        Grupo uiDestino = grupo(1);
        Grupo uiLleno = grupo(1);
        dao.guardar(new Inscripcion(0, alumno("OcupanteUI"), uiLleno, FECHA));

        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                Stage principal = new Stage();
                new App().start(principal);
                ((Button) principal.getScene().lookup("#botonInscripciones")).fire();
                ((Button) principal.getScene().lookup("#botonInscripciones")).fire();
                comprobar(Window.getWindows().stream().filter(w -> w instanceof Stage
                        && ((Stage) w).getTitle().equals("Inscripciones")).count() == 1, "Debe abrir una sola ventana.");
                vista = ventana("Inscripciones").getScene().getRoot();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> tabla().getItems().size()) == dao.listar().size(), "Debe listar las inscripciones.");
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona"), "Debe exigir alumno y grupo.");
                llenar(uiA, uiOrigen, FECHA);
                fecha().getEditor().setText("fecha incorrecta");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("fecha válida"), "Debe validar el texto de la fecha.");
                fecha().getEditor().clear();
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona una fecha"), "Debe exigir la fecha.");
                fecha().getEditor().setText(fecha().getConverter().toString(FECHA));
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Inscripcion ui = dao.buscar(uiA.getCorreo()).get(0);
            comprobar(contar(uiOrigen) == 1, "La interfaz debe dar de alta una sola vez.");
            enFx(() -> {
                seleccionar(item -> item.getId() == ui.getId());
                comprobar(fecha().getValue().equals(FECHA) && ((Alumno) combo("comboAlumno").getValue()).getId() == uiA.getId(),
                        "La fila debe cargar el formulario.");
                llenar(uiB, uiDestino, FECHA.plusDays(5));
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Inscripcion uiEditada = inscripcion(ui.getId());
            comprobar(uiEditada.getAlumno().getId() == uiB.getId() && uiEditada.getGrupo().getId() == uiDestino.getId()
                    && uiEditada.getFecha().equals(FECHA.plusDays(5)) && contar(uiOrigen) == 0 && contar(uiDestino) == 1,
                    "La edición visual debe guardar los tres campos y conservar el ID.");
            enFx(() -> {
                seleccionar(item -> item.getId() == ui.getId());
                fecha().setValue(FECHA.plusDays(6));
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(inscripcion(ui.getId()).getFecha().equals(FECHA.plusDays(6)), "Debe editar dentro de un grupo lleno.");
            enFx(() -> {
                llenar(uiB, uiDestino, FECHA);
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("ya está inscrito") && contar(uiDestino) == 1,
                    "Debe informar el duplicado desde la ventana.");
            enFx(() -> {
                llenar(uiC, uiDestino, FECHA);
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("cupo") && contar(uiDestino) == 1, "Debe informar que el grupo está lleno.");

            buscar(uiB.getCorreo());
            comprobar(enFx(() -> tabla().getItems().size()) == 1, "Debe buscar por correo desde la ventana.");
            enFx(() -> {
                seleccionar(item -> item.getId() == ui.getId());
                llenar(uiB, uiLleno, FECHA.plusDays(7));
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("cupo") && inscripcion(ui.getId()).getGrupo().getId() == uiDestino.getId(),
                    "Una edición sin cupo debe conservar la inscripción original.");
            buscar("sin coincidencias");
            comprobar(enFx(() -> tabla().getItems().isEmpty()), "Debe manejar búsquedas sin resultados.");
            buscar("");

            Path ruta = Path.of("target/classes/config.properties");
            String config = Files.readString(ruta);
            enFx(() -> {
                boton("botonNuevo").fire();
                comprobar(combo("comboAlumno").getValue() == null && combo("comboGrupo").getValue() == null,
                        "Nuevo debe limpiar las selecciones.");
                llenar(uiC, uiOrigen, FECHA);
                return null;
            });
            Files.writeString(ruta, config.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("No se pudo completar")
                    && enFx(() -> ((Alumno) combo("comboAlumno").getValue()).getId()) == uiC.getId(),
                    "El error de conexión debe conservar el formulario.");
            Files.writeString(ruta, config);
            comprobar(contar(uiOrigen) == 0, "El fallo de conexión no debe guardar parcialmente.");
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(contar(uiOrigen) == 1 && dao.buscar(uiC.getCorreo()).size() == 1, "El reintento debe dar de alta una sola vez.");
            buscar("Bases de Datos");
            comprobar(enFx(() -> tabla().getItems().size()) == dao.buscar("Bases de Datos").size(),
                    "Debe buscar por materia desde la ventana.");
            enFx(() -> { boton("botonActualizar").fire(); return null; });
            esperarDisponible();
            System.out.println("JavaFX verificado: navegación, listado, búsqueda, alta, edición, cupos, duplicados, fechas y reintentos.");

            for (String modulo : new String[]{"Alumnos", "Profesores"}) {
                Parent anterior = enFx(() -> {
                    ((Button) ventana("Sistema Escolar").getScene().lookup("#boton" + modulo)).fire();
                    return ventana(modulo).getScene().getRoot();
                });
                esperar(() -> enFx(() -> !anterior.lookup("#contenido").isDisabled()));
                comprobar(enFx(() -> ((TableView<?>) anterior.lookup("#tabla" + modulo)).getItems().size()) > 0,
                        "Debe conservar " + modulo);
            }
            TabPane gruposPane = enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonGruposHorarios")).fire();
                return (TabPane) ventana("Grupos y horarios").getScene().getRoot();
            });
            Parent gruposVista = enFx(() -> (Parent) gruposPane.getTabs().get(0).getContent());
            esperar(() -> enFx(() -> !gruposVista.lookup("#contenido").isDisabled()));
            comprobar(enFx(() -> ((TableView<?>) gruposVista.lookup("#tablaGrupos")).getItems().size()) == grupos.listar().size(),
                    "Debe conservar grupos y horarios.");
            System.out.println("Compatibilidad con alumnos, profesores y grupos verificada.");
        } finally {
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("INSCRIPCIONES VERIFICADAS CON MYSQL.");
    }

    private static Alumno alumno(String nombre) throws SQLException {
        Alumno alumno = new Alumno(0, nombre, "Prueba", LocalDate.of(2005, 1, 1),
                "alumno" + (++secuencia) + "@example.com", carrera);
        alumnos.guardar(alumno);
        return alumno;
    }

    private static Grupo grupo(int cupo) throws SQLException {
        Grupo grupo = new Grupo(0, base.getMateria(), base.getProfesor(), base.getPeriodo(), base.getAula(), cupo);
        grupos.guardar(grupo);
        return grupo;
    }

    private static Inscripcion inscripcion(int id) throws SQLException {
        return dao.listar().stream().filter(i -> i.getId() == id).findFirst().orElseThrow();
    }

    private static int contar(Grupo grupo) throws SQLException {
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement("SELECT COUNT(*) FROM inscripciones WHERE grupo_id = ?")) {
            consulta.setInt(1, grupo.getId());
            try (ResultSet resultado = consulta.executeQuery()) {
                resultado.next();
                return resultado.getInt(1);
            }
        }
    }

    private static List<String> competir(List<Operacion> operaciones) throws Exception {
        ExecutorService ejecutor = Executors.newFixedThreadPool(operaciones.size());
        CountDownLatch listos = new CountDownLatch(operaciones.size());
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            List<Future<String>> resultados = new ArrayList<>();
            for (Operacion operacion : operaciones) {
                resultados.add(ejecutor.submit(() -> {
                    listos.countDown();
                    inicio.await(20, TimeUnit.SECONDS);
                    try {
                        operacion.ejecutar();
                        return "OK";
                    } catch (IllegalArgumentException esperado) {
                        return esperado.getMessage();
                    }
                }));
            }
            comprobar(listos.await(20, TimeUnit.SECONDS), "Deben iniciar las operaciones concurrentes.");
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

    private static long exitos(List<String> resultados) {
        return resultados.stream().filter("OK"::equals).count();
    }

    private static void esperarRechazo(Operacion operacion, String texto) throws Exception {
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

    private static void llenar(Alumno alumno, Grupo grupo, LocalDate fecha) {
        elegir("comboAlumno", alumno.getId());
        elegir("comboGrupo", grupo.getId());
        fecha().setValue(fecha);
    }

    private static void buscar(String filtro) throws Exception {
        enFx(() -> {
            ((TextField) vista.lookup("#campoBusqueda")).setText(filtro);
            boton("botonBuscar").fire();
            return null;
        });
        esperarDisponible();
    }

    @SuppressWarnings("unchecked")
    private static TableView<Inscripcion> tabla() {
        return (TableView<Inscripcion>) vista.lookup("#tablaInscripciones");
    }

    private static void seleccionar(Predicate<Inscripcion> filtro) {
        tabla().getSelectionModel().select(tabla().getItems().stream().filter(filtro).findFirst().orElseThrow());
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<Object> combo(String id) {
        return (ComboBox<Object>) vista.lookup("#" + id);
    }

    private static void elegir(String id, int clave) {
        ComboBox<Object> combo = combo(id);
        for (Object item : combo.getItems()) {
            int valor = item instanceof Alumno alumno ? alumno.getId() : ((Grupo) item).getId();
            if (valor == clave) {
                combo.setValue(item);
                return;
            }
        }
        throw new AssertionError("Falta el catálogo " + id + " con ID " + clave);
    }

    private static Stage ventana(String titulo) {
        return (Stage) Window.getWindows().stream().filter(w -> w instanceof Stage
                && ((Stage) w).getTitle().equals(titulo)).findFirst().orElseThrow();
    }

    private static Button boton(String id) {
        return (Button) vista.lookup("#" + id);
    }

    private static DatePicker fecha() {
        return (DatePicker) vista.lookup("#fechaInscripcion");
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
