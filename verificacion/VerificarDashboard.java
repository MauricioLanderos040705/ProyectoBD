import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarDashboard {

    private static final DashboardDAOImpl dashboard = new DashboardDAOImpl();
    private static Parent vista;

    public static void main(String[] args) throws Exception {
        com.escuela.service.AutenticacionService autenticacionPrueba = new com.escuela.service.AutenticacionService();
        if (!autenticacionPrueba.hayUsuarios()) {
            autenticacionPrueba.crearPrimerAdministrador("PruebaAdmin2026!");
        }
        com.escuela.util.Sesion.iniciar(autenticacionPrueba.autenticar("admin", "PruebaAdmin2026!"));
        if (args.length > 0 && args[0].equals("vacia")) {
            validarResumen(dashboard.obtenerResumen(), 0, 0, 0, 0, 0, "0.00");
            System.out.println("Dashboard verificado con base vacía.");
            return;
        }

        validarResumen(dashboard.obtenerResumen(), 1, 1, 1, 1, 0, "0.00");
        Grupo grupoBase = new GrupoDAOImpl().listar().get(0);
        Alumno alumno = new Alumno(0, "Alumno Dashboard", "Prueba", LocalDate.of(2005, 1, 1),
                "alumno.dashboard@example.com", new CarreraDAOImpl().listar().get(0));
        new AlumnoDAOImpl().guardar(alumno);
        Profesor profesor = new Profesor(0, "Docente Dashboard", "Prueba", "docente.dashboard@example.com",
                grupoBase.getProfesor().getDepartamento());
        new ProfesorDAOImpl().guardar(profesor);
        Grupo grupo = new Grupo(0, grupoBase.getMateria(), profesor, grupoBase.getPeriodo(), grupoBase.getAula(), 5);
        new GrupoDAOImpl().guardar(grupo);
        new InscripcionDAOImpl().guardar(new Inscripcion(0, alumno, grupo, LocalDate.of(2026, 8, 18)));
        ConceptoPago concepto = new ConceptoPagoDAOImpl().listar().get(0);
        Pago pago = new Pago(0, alumno, concepto, new BigDecimal("0.10"), LocalDate.of(2026, 8, 18));
        new PagoDAOImpl().guardar(pago);
        new PagoDAOImpl().guardar(new Pago(0, alumno, concepto, new BigDecimal("0.20"), LocalDate.of(2026, 8, 18)));
        validarResumen(dashboard.obtenerResumen(), 2, 2, 2, 2, 2, "0.30");
        new PagoDAOImpl().actualizar(new Pago(pago.getId(), alumno, concepto, new BigDecimal("5.55"), pago.getFecha()));
        validarResumen(dashboard.obtenerResumen(), 2, 2, 2, 2, 2, "5.75");
        new ConceptoPagoDAOImpl().actualizar(new ConceptoPago(concepto.getId(), concepto.getDescripcion(), new BigDecimal("999.99")));
        validarResumen(dashboard.obtenerResumen(), 2, 2, 2, 2, 2, "5.75");
        new PagoDAOImpl().guardar(new Pago(0, alumno, concepto, new BigDecimal("99999999.99"), pago.getFecha()));
        new PagoDAOImpl().guardar(new Pago(0, alumno, concepto, new BigDecimal("99999999.99"), pago.getFecha()));
        validarResumen(dashboard.obtenerResumen(), 2, 2, 2, 2, 4, "200000005.73");
        System.out.println("DAO verificado en MySQL: cinco conteos, actualizaciones e importe recibido exacto.");

        Path ruta = Path.of("target/classes/config.properties");
        String configuracion = Files.readString(ruta);
        Files.writeString(ruta, configuracion.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                Stage principal = new Stage();
                com.escuela.util.Ventanas.mostrarInicio(principal);
                vista = principal.getScene().getRoot();
                return null;
            });
            esperar(() -> enFx(() -> !boton("botonActualizar").isDisabled()
                    && texto("estadoDashboard").contains("No se pudo completar")));
            enFx(() -> {
                comprobar(texto("totalAlumnos").equals("—") && texto("totalPagos").equals("—"),
                        "Un error inicial debe mostrar los totales como pendientes.");
                for (String acceso : new String[]{"botonAlumnos", "botonProfesores", "botonAcademico", "botonGruposHorarios",
                        "botonInscripciones", "botonEvaluaciones", "botonPagos", "botonCatalogos"}) {
                    comprobar(!boton(acceso).isDisabled(), "Los accesos deben permanecer disponibles.");
                }
                return null;
            });
            Files.writeString(ruta, configuracion);
            actualizar();
            comprobarValores("2", "2", "2", "2", "4", "200000005.73");

            new AlumnoDAOImpl().guardar(new Alumno(0, "Otro alumno", "Dashboard", LocalDate.of(2005, 2, 1),
                    "otro.dashboard@example.com", alumno.getCarrera()));
            actualizar();
            comprobarValores("3", "2", "2", "2", "4", "200000005.73");

            Files.writeString(ruta, configuracion.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonActualizar").fire(); return null; });
            esperar(() -> enFx(() -> !boton("botonActualizar").isDisabled()
                    && texto("estadoDashboard").contains("No se pudo completar")));
            comprobarValores("3", "2", "2", "2", "4", "200000005.73");
            Files.writeString(ruta, configuracion);
            actualizar();
            System.out.println("JavaFX verificado: totales, actualización, error inicial y recuperación de conexión.");

            String[][] accesos = {
                {"botonAlumnos", "Alumnos"},
                {"botonProfesores", "Profesores"},
                {"botonAcademico", "Carreras y materias"},
                {"botonGruposHorarios", "Grupos y horarios"},
                {"botonInscripciones", "Inscripciones"},
                {"botonEvaluaciones", "Calificaciones y asistencias"},
                {"botonPagos", "Pagos"},
                {"botonCatalogos", "Catálogos"}
            };
            for (String[] acceso : accesos) {
                Parent modulo = enFx(() -> {
                    boton(acceso[0]).fire();
                    boton(acceso[0]).fire();
                    long ventanas = Window.getWindows().stream().filter(w -> w instanceof Stage
                            && ((Stage) w).getTitle().equals(acceso[1])).count();
                    comprobar(ventanas == 1, "Cada acceso debe abrir una sola ventana.");
                    return ventana(acceso[1]).getScene().getRoot();
                });
                Parent contenido = modulo instanceof TabPane ? enFx(() -> (Parent) ((TabPane) modulo)
                        .getSelectionModel().getSelectedItem().getContent()) : modulo;
                esperar(() -> enFx(() -> !contenido.lookup("#contenido").isDisabled()));
                enFx(() -> { ventana(acceso[1]).close(); return null; });
            }
            enFx(() -> {
                boton("botonConexion").fire();
                return null;
            });
            esperar(() -> enFx(() -> texto("estadoConexion").equals("Conexión con MySQL establecida.")));
            System.out.println("Ocho accesos rápidos y comprobación de conexión verificados.");
        } finally {
            Files.writeString(ruta, configuracion);
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("DASHBOARD VERIFICADO CON MYSQL.");
    }

    private static void validarResumen(ResumenDashboard resumen, long alumnos, long profesores, long grupos,
                                        long inscripciones, long pagos, String importe) {
        comprobar(resumen.getAlumnos() == alumnos && resumen.getProfesores() == profesores
                && resumen.getGrupos() == grupos && resumen.getInscripciones() == inscripciones
                && resumen.getPagos() == pagos && resumen.getImporteRecibido().compareTo(new BigDecimal(importe)) == 0,
                "Los totales deben coincidir con los registros de MySQL.");
    }

    private static void comprobarValores(String alumnos, String profesores, String grupos,
                                         String inscripciones, String pagos, String importe) throws Exception {
        enFx(() -> {
            comprobar(texto("totalAlumnos").equals(alumnos) && texto("totalProfesores").equals(profesores)
                    && texto("totalGrupos").equals(grupos) && texto("totalInscripciones").equals(inscripciones)
                    && texto("totalPagos").equals(pagos) && texto("importeRecibido").equals(importe),
                    "Los indicadores deben mostrar el resumen recibido.");
            return null;
        });
    }

    private static void actualizar() throws Exception {
        enFx(() -> { boton("botonActualizar").fire(); return null; });
        esperar(() -> enFx(() -> !boton("botonActualizar").isDisabled()
                && texto("estadoDashboard").equals("Totales actualizados.")));
    }

    private static Button boton(String id) {
        return (Button) vista.lookup("#" + id);
    }

    private static String texto(String id) {
        return ((Label) vista.lookup("#" + id)).getText();
    }

    private static Stage ventana(String titulo) {
        return (Stage) Window.getWindows().stream().filter(w -> w instanceof Stage
                && ((Stage) w).getTitle().equals(titulo)).findFirst().orElseThrow();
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
