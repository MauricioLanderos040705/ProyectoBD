import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.service.AutenticacionService;
import com.escuela.util.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

// Usa únicamente esquema.sql y datos_prueba.sql, sin preparar registros adicionales.
public class VerificarDatosPrueba {

    private static final AutenticacionService acceso = new AutenticacionService();
    private static final String CLAVE_ADMIN = "AdminPrueba2026!";
    private static final String CLAVE_ALUMNO = "AlumnoPrueba2026!";
    private static Stage principal;

    public static void main(String[] args) throws Exception {
        verificarBase();
        verificarReportes();
        verificarAlumnos();
        Sesion.cerrar();
        verificarPantalla();
        System.out.println("DOS SCRIPTS VERIFICADOS: estructura, datos, accesos, reportes y portal con MySQL y JavaFX.");
    }

    private static void verificarBase() throws Exception {
        try (var archivos = Files.list(Path.of("sql"))) {
            Set<String> nombres = new HashSet<>();
            archivos.forEach(p -> nombres.add(p.getFileName().toString()));
            comprobar(nombres.equals(Set.of("esquema.sql", "datos_prueba.sql")), "Solo dos archivos en sql.");
        }
        comprobar(numero("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_TYPE='BASE TABLE'") == 16,
                "Dieciséis tablas.");
        comprobar(numero("SELECT COUNT(*) FROM information_schema.VIEWS WHERE TABLE_SCHEMA=DATABASE()") == 3, "Tres vistas.");
        Map<String, Integer> cantidades = Map.ofEntries(
                Map.entry("carreras", 2), Map.entry("departamentos", 3), Map.entry("periodos", 1),
                Map.entry("aulas", 3), Map.entry("conceptos_pago", 3), Map.entry("alumnos", 3),
                Map.entry("profesores", 3), Map.entry("materias", 5), Map.entry("plan_estudios", 6),
                Map.entry("grupos", 5), Map.entry("horarios", 6), Map.entry("inscripciones", 8),
                Map.entry("calificaciones", 24), Map.entry("asistencias", 10), Map.entry("pagos", 7),
                Map.entry("usuarios", 4));
        for (var dato : cantidades.entrySet()) {
            comprobar(numero("SELECT COUNT(*) FROM " + dato.getKey()) == dato.getValue(), "Registros de " + dato.getKey());
        }
        comprobar(acceso.hayUsuarios(), "Las cuentas de ejemplo ya existen.");
        try {
            acceso.autenticar("admin", "incorrecta");
            throw new AssertionError("La contraseña incorrecta debe rechazarse.");
        } catch (IllegalArgumentException esperado) {
            // El hash se valida con el mismo servicio que utiliza el formulario.
        }
        Sesion.iniciar(acceso.autenticar("admin", CLAVE_ADMIN));
        ResumenDashboard resumen = new DashboardDAOImpl().obtenerResumen();
        comprobar(resumen.getAlumnos() == 3 && resumen.getProfesores() == 3 && resumen.getGrupos() == 5
                && resumen.getInscripciones() == 8 && resumen.getPagos() == 7, "Totales del dashboard.");
        importe(resumen.getImporteRecibido(), "5400.00");
    }

    private static void verificarReportes() throws Exception {
        ReporteDAOImpl reportes = new ReporteDAOImpl();
        List<FilaBoleta> sofia = reportes.obtenerBoleta(1, 1);
        List<FilaBoleta> luis = reportes.obtenerBoleta(2, 1);
        List<FilaBoleta> ana = reportes.obtenerBoleta(3, 1);
        comprobar(sofia.size() == 3 && luis.size() == 2 && ana.size() == 3, "Boletas por alumno.");
        nota(sofia, 1, "Aprobada", "87.50");
        nota(sofia, 2, "Reprobada", "90.00");
        nota(sofia, 3, "Pendiente", "77.50");
        nota(luis, 1, "Aprobada", "70.00");
        nota(luis, 3, "Pendiente", "32.50");
        nota(ana, 3, "Aprobada", "91.00");
        nota(ana, 4, "Aprobada", "82.50");
        FilaBoleta sinNotas = ana.stream().filter(n -> n.getGrupoId() == 5).findFirst().orElseThrow();
        comprobar(sinNotas.getPromedio() == null && sinNotas.getEstado().equals("Pendiente"), "Sin notas no hay promedio.");
        comprobar(reportes.obtenerListaGrupo(1).size() == 2 && reportes.obtenerListaGrupo(3).size() == 3,
                "Listas de grupo, incluida una materia compartida.");
        String[] saldos = {"700.00", "0.00", "2300.00"};
        for (int alumno = 1; alumno <= 3; alumno++) {
            BigDecimal saldo = reportes.obtenerPagosPendientes(alumno).stream()
                    .map(PagoPendiente::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
            importe(saldo, saldos[alumno - 1]);
        }
        var pendientes = reportes.obtenerPagosPendientes(0);
        comprobar(pendientes.size() == 5, "Cinco conceptos con saldo pendiente.");
        importe(pendientes.stream().map(PagoPendiente::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add), "3000.00");
    }

    private static void verificarAlumnos() throws Exception {
        PortalAlumnoDAOImpl portal = new PortalAlumnoDAOImpl();
        for (int alumno = 1; alumno <= 3; alumno++) {
            Sesion.iniciar(acceso.autenticar(String.valueOf(alumno), CLAVE_ALUMNO));
            PortalAlumno datos = portal.obtenerDatos();
            int carrera = alumno == 3 ? 2 : 1;
            int cargadas = alumno == 2 ? 2 : 3;
            Set<Integer> grupos = carrera == 1 ? Set.of(1, 2, 3) : Set.of(3, 4, 5);
            comprobar(datos.getAlumno().getId() == alumno && datos.getAlumno().getCarrera().getId() == carrera,
                    "Identidad y carrera de la cuenta.");
            comprobar(datos.getMaterias().size() == 3 && datos.getProfesores().size() == 2
                    && datos.getGrupos().size() == 3 && datos.getHorarios().size() == (carrera == 1 ? 4 : 3)
                    && datos.getCargadas().size() == cargadas, "Contenido del portal.");
            comprobar(datos.getGrupos().stream().allMatch(g -> grupos.contains(g.getId())), "Grupos de su carrera.");
            for (MateriaCargada materia : datos.getCargadas()) {
                comprobar(materia.getInscripcion().getAlumno().getId() == alumno, "Solo inscripciones propias.");
            }
            MateriaCargada matematicas = datos.getCargadas().stream()
                    .filter(m -> m.getInscripcion().getGrupo().getId() == 3).findFirst().orElseThrow();
            String[] notas = {"75.00", "0.00", "88.00"};
            importe(matematicas.getCalificaciones().getParcial1(), notas[alumno - 1]);
            try {
                new AlumnoDAOImpl().listar();
                throw new AssertionError("El alumno no debe acceder al módulo administrativo.");
            } catch (SecurityException esperado) {
                // El portal consulta la carrera y las notas de la sesión.
            }
        }
    }

    private static void nota(List<FilaBoleta> boleta, int grupo, String estado, String promedio) {
        FilaBoleta fila = boleta.stream().filter(n -> n.getGrupoId() == grupo).findFirst().orElseThrow();
        comprobar(fila.getEstado().equals(estado), "Estado de la materia.");
        importe(fila.getPromedio(), promedio);
    }

    private static void verificarPantalla() throws Exception {
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> { principal = new Stage(); new App().start(principal); return null; });
            esperarLogin();
            capturar("01-acceso");
            ingresar("admin", CLAVE_ADMIN);
            esperar(() -> enFx(() -> raiz().lookup("#botonAlumnos") != null
                    && !boton("botonCerrarSesion").isDisabled()));
            esperar(() -> enFx(() -> texto("estadoDashboard").equals("Totales actualizados.")));
            capturar("02-dashboard");
            enFx(() -> {
                boton("botonAlumnos").fire();
                return null;
            });
            esperar(() -> enFx(() -> {
                Stage alumnos = ventana("Alumnos");
                return alumnos != null && alumnos.getScene().getRoot().lookup("#tablaAlumnos") != null
                        && !alumnos.getScene().getRoot().lookup("#contenido").isDisabled();
            }));
            enFx(() -> {
                CapturasInterfaz.guardar(ventana("Alumnos"), "03-alumnos");
                ventana("Alumnos").hide();
                return null;
            });
            enFx(() -> {
                comprobar(raiz().lookup("#botonReportes") != null, "El administrador ve reportes.");
                boton("botonCerrarSesion").fire();
                return null;
            });
            esperarLogin();
            for (int alumno = 1; alumno <= 3; alumno++) {
                ingresar(String.valueOf(alumno), CLAVE_ALUMNO);
                esperarPortal();
                verificarPestanas(new int[]{3, 2, 3, alumno == 3 ? 3 : 4, alumno == 2 ? 2 : 3, alumno == 2 ? 2 : 3});
                if (alumno == 1) { capturar("04-calificaciones-alumno"); }
                enFx(() -> {
                    comprobar(raiz().lookup("#botonAlumnos") == null && raiz().lookup("#botonGuardar") == null
                            && raiz().lookup("#botonEliminar") == null, "Portal de consulta.");
                    boton("botonCerrarSesion").fire();
                    return null;
                });
                esperarLogin();
            }
        } finally {
            Sesion.cerrar();
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) { ventana.hide(); }
                return null;
            });
            Platform.exit();
        }
    }


    private static Stage ventana(String titulo) {
        return (Stage) Window.getWindows().stream()
                .filter(w -> w instanceof Stage && ((Stage) w).getTitle().equals(titulo)).findFirst().orElse(null);
    }

    private static void capturar(String nombre) throws Exception {
        enFx(() -> { CapturasInterfaz.guardar(principal, nombre); return null; });
    }

    private static void ingresar(String usuario, String clave) throws Exception {
        enFx(() -> {
            ((TextField) raiz().lookup("#campoUsuario")).setText(usuario);
            ((PasswordField) raiz().lookup("#campoClave")).setText(clave);
            boton("botonIngresar").fire();
            return null;
        });
    }

    private static int numero(String sql) throws Exception {
        try (Connection conexion = ConexionBD.getConexion();
             Statement consulta = conexion.createStatement();
             ResultSet resultado = consulta.executeQuery(sql)) {
            resultado.next();
            return resultado.getInt(1);
        }
    }

    private static void verificarPestanas(int[] cantidades) throws Exception {
        String[] tablas = {"tablaMaterias","tablaProfesores","tablaGrupos","tablaHorarios","tablaCargadas","tablaCalificaciones"};
        for (int i = 0; i < tablas.length; i++) {
            final int indice = i;
            enFx(() -> {
                pestaña(indice);
                TableView<?> tabla = (TableView<?>) raiz().lookup("#" + tablas[indice]);
                comprobar(!tabla.isEditable() && tabla.getItems().size() == cantidades[indice],
                        "Datos y consulta de " + tablas[indice]);
                return null;
            });
        }
    }

    private static void pestaña(int indice) {
        TabPane pestanas = (TabPane) raiz().lookup("#pestanasPortal");
        comprobar(pestanas.getTabs().size() == 6, "Seis pestañas.");
        pestanas.getSelectionModel().select(indice);
        raiz().applyCss();
        raiz().layout();
    }

    private static void esperarLogin() throws Exception {
        esperar(() -> enFx(() -> raiz().lookup("#campoUsuario") != null
                && !raiz().lookup("#contenido").isDisabled() && !boton("botonIngresar").isDisabled()));
    }

    private static void esperarPortal() throws Exception {
        esperar(() -> enFx(() -> raiz().lookup("#pestanasPortal") != null
                && !raiz().lookup("#contenido").isDisabled() && texto("estado").startsWith("Información actualizada.")));
    }

    private static Parent raiz() { return principal.getScene().getRoot(); }
    private static Button boton(String id) { return (Button) raiz().lookup("#" + id); }
    private static String texto(String id) { return ((Label) raiz().lookup("#" + id)).getText(); }

    private static void esperar(Callable<Boolean> condicion) throws Exception {
        for (int intento = 0; intento < 300; intento++) {
            if (condicion.call()) { return; }
            Thread.sleep(100);
        }
        throw new AssertionError("La operación agotó el tiempo de espera.");
    }

    private static <T> T enFx(Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get(30, TimeUnit.SECONDS);
    }

    private static void importe(BigDecimal actual, String esperado) {
        comprobar(actual != null && actual.compareTo(new BigDecimal(esperado)) == 0, "Importe esperado " + esperado);
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) { throw new AssertionError(mensaje); }
    }
}
