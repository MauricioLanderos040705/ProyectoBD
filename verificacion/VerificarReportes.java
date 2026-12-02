import com.escuela.App;
import com.escuela.dao.impl.ReporteDAOImpl;
import com.escuela.model.*;
import com.escuela.util.ConexionBD;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.util.List;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarReportes {

    private static final ReporteDAOImpl dao = new ReporteDAOImpl();
    private static Parent vista;

    public static void main(String[] args) throws Exception {
        com.escuela.service.AutenticacionService acceso = new com.escuela.service.AutenticacionService();
        if (!acceso.hayUsuarios()) {
            acceso.crearPrimerAdministrador("PruebaAdmin2026!");
        }
        com.escuela.util.Sesion.iniciar(acceso.autenticar("admin", "PruebaAdmin2026!"));
        if (args.length > 0 && args[0].equals("vacia")) {
            comprobar(dao.obtenerBoleta(1, 1).isEmpty(), "Boleta vacía.");
            comprobar(dao.obtenerListaGrupo(1).isEmpty(), "Lista vacía.");
            comprobar(dao.obtenerPagosPendientes(0).isEmpty(), "Saldos vacíos.");
            System.out.println("Reportes verificados con base vacía.");
            return;
        }

        List<FilaBoleta> sinNotas = dao.obtenerBoleta(1, 1);
        comprobar(sinNotas.size() == 1 && sinNotas.get(0).getParcial() == null
                && sinNotas.get(0).getNota() == null && sinNotas.get(0).getPromedio() == null,
                "Una inscripción sin calificaciones debe aparecer sin inventar ceros.");
        comprobar(dao.obtenerPagosPendientes(1).size() == 2, "Deben incluirse conceptos sin pagos.");
        prepararDatos();
        verificarConsultas();
        verificarPantalla();
        System.out.println("REPORTES VERIFICADOS CON MYSQL.");
    }

    private static void prepararDatos() throws Exception {
        // La verificación usa una base nueva creada por el workflow y el archivo datos_prueba.sql.
        try (Connection conexion = ConexionBD.getConexion(); Statement consulta = conexion.createStatement()) {
            consulta.executeUpdate("""
                    INSERT INTO alumnos (id, nombre, apellidos, fecha_nacimiento, correo, carrera_id)
                    VALUES (2, 'Luis', 'Zapata', '2005-01-01', 'luis.reportes@example.com', 1)
                    """);
            consulta.executeUpdate("""
                    INSERT INTO periodos (id, nombre, inicio, fin)
                    VALUES (2, '2027-1', '2027-01-11', '2027-06-11')
                    """);
            consulta.executeUpdate("""
                    INSERT INTO grupos (id, materia_id, profesor_id, periodo_id, aula_id, cupo)
                    VALUES (2, 1, 1, 1, 1, 10), (3, 1, 1, 2, 1, 10)
                    """);
            consulta.executeUpdate("""
                    INSERT INTO inscripciones (id, alumno_id, grupo_id, fecha)
                    VALUES (2, 2, 1, '2026-08-18'), (3, 1, 2, '2026-08-19'), (4, 1, 3, '2027-01-12')
                    """);
            consulta.executeUpdate("""
                    INSERT INTO calificaciones (inscripcion_id, parcial, nota)
                    VALUES (1, 1, 8.00), (1, 2, 9.01), (2, 1, 7.00), (4, 1, 0.00)
                    """);
            consulta.executeUpdate("""
                    INSERT INTO conceptos_pago (descripcion, monto_base) VALUES ('Sin costo', 0.00)
                    """);
            consulta.executeUpdate("""
                    INSERT INTO pagos (alumno_id, concepto_id, monto, fecha)
                    VALUES (1, 1, 0.10, '2026-08-18'), (1, 1, 0.20, '2026-08-19'),
                           (1, 2, 1199.99, '2026-08-18'), (1, 2, 0.01, '2026-08-19'),
                           (2, 1, 1500.01, '2026-08-18')
                    """);
        }
    }

    private static void verificarConsultas() throws Exception {
        List<FilaBoleta> boleta = dao.obtenerBoleta(1, 1);
        comprobar(boleta.size() == 3, "Dos parciales y una inscripción sin notas.");
        comprobar(boleta.get(0).getGrupoId() == 1 && boleta.get(0).getParcial() == 1
                && boleta.get(1).getParcial() == 2, "Orden de grupo y parcial.");
        importe(boleta.get(0).getNota(), "8.00");
        importe(boleta.get(1).getNota(), "9.01");
        importe(boleta.get(0).getPromedio(), "8.51");
        importe(boleta.get(1).getPromedio(), "8.51");
        comprobar(boleta.get(2).getGrupoId() == 2 && boleta.get(2).getPromedio() == null,
                "Cada inscripción tiene su propio promedio.");
        List<FilaBoleta> otroPeriodo = dao.obtenerBoleta(1, 2);
        comprobar(otroPeriodo.size() == 1 && otroPeriodo.get(0).getGrupoId() == 3, "Filtro de periodo.");
        importe(otroPeriodo.get(0).getNota(), "0.00");
        importe(otroPeriodo.get(0).getPromedio(), "0.00");
        importe(dao.obtenerBoleta(2, 1).get(0).getPromedio(), "7.00");
        comprobar(dao.obtenerBoleta(999, 1).isEmpty(), "Alumno sin inscripciones.");

        List<AlumnoGrupo> grupo = dao.obtenerListaGrupo(1);
        comprobar(grupo.size() == 2 && grupo.get(0).getAlumnoId() == 1 && grupo.get(1).getAlumnoId() == 2,
                "Lista ordenada sin duplicar alumnos por sus parciales.");
        comprobar(grupo.get(0).getCorreo().equals("sofia.rivera@example.com")
                && grupo.get(0).getCarrera().equals("Ingeniería en Sistemas Computacionales")
                && grupo.get(0).getFechaInscripcion().toString().equals("2026-08-18"), "Datos de la inscripción.");
        comprobar(dao.obtenerListaGrupo(2).size() == 1 && dao.obtenerListaGrupo(999).isEmpty(), "Filtro de grupo.");

        List<PagoPendiente> pendientes = dao.obtenerPagosPendientes(0);
        comprobar(pendientes.size() == 2, "Se excluyen pagos completos, excedentes y conceptos gratuitos.");
        PagoPendiente saldo = pendientes.get(0);
        comprobar(saldo.getAlumnoId() == 1 && saldo.getConceptoId() == 1, "Saldo del alumno y concepto correctos.");
        importe(saldo.getMontoBase(), "1500.00");
        importe(saldo.getPagado(), "0.30");
        importe(saldo.getSaldo(), "1499.70");
        comprobar(pendientes.get(1).getAlumnoId() == 2 && pendientes.get(1).getConceptoId() == 2,
                "Un excedente no cubre otro concepto.");
        importe(pendientes.get(1).getSaldo(), "1200.00");
        comprobar(dao.obtenerPagosPendientes(1).size() == 1
                && dao.obtenerPagosPendientes(2).get(0).getAlumnoId() == 2
                && dao.obtenerPagosPendientes(999).isEmpty(), "Filtro de alumno en saldos.");
        System.out.println("DAO verificado: boletas, periodos, notas pendientes, cero real, redondeo, listas y saldos exactos.");
    }

    private static void verificarPantalla() throws Exception {
        Path ruta = Path.of("target/classes/config.properties");
        String configuracion = Files.readString(ruta);
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                Stage principal = new Stage();
                com.escuela.util.Ventanas.mostrarInicio(principal);
                Parent inicio = principal.getScene().getRoot();
                ((Button) inicio.lookup("#botonReportes")).fire();
                ((Button) inicio.lookup("#botonReportes")).fire();
                comprobar(Window.getWindows().stream().filter(w -> w instanceof Stage
                        && ((Stage) w).getTitle().equals("Reportes")).count() == 1, "Un solo módulo de reportes.");
                vista = ventanaReportes().getScene().getRoot();
                return null;
            });
            esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled()));
            enFx(() -> {
                seleccionarAlumno("comboAlumnoBoleta", 1);
                seleccionarPeriodo(1);
                boton("botonBoleta").fire();
                return null;
            });
            esperarEstado("Boleta generada.");
            enFx(() -> {
                comprobar(tabla("tablaBoleta").getItems().size() == 3, "Filas de boleta en pantalla.");
                TableView<FilaBoleta> tabla = (TableView<FilaBoleta>) vista.lookup("#tablaBoleta");
                importe((BigDecimal) tabla.getColumns().get(4).getCellData(0), "8.51");
                comprobar(tabla.getColumns().get(2).getCellData(2) == null, "Una nota pendiente no se muestra como cero.");
                seleccionarPeriodo(2);
                comprobar(tabla.getItems().isEmpty(), "Cambiar periodo limpia el reporte anterior.");
                boton("botonBoleta").fire();
                return null;
            });
            esperarEstado("Boleta generada.");
            enFx(() -> {
                comprobar(tabla("tablaBoleta").getItems().size() == 1, "Nuevo periodo aplicado.");
                return null;
            });

            Files.writeString(ruta, configuracion.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonBoleta").fire(); return null; });
            esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled()
                    && texto("estado").contains("No se pudo completar")));
            enFx(() -> {
                comprobar(tabla("tablaBoleta").getItems().size() == 1, "Un error conserva el último resultado del mismo filtro.");
                return null;
            });
            Files.writeString(ruta, configuracion);
            enFx(() -> { boton("botonBoleta").fire(); return null; });
            esperarEstado("Boleta generada.");

            enFx(() -> {
                pestaña(1);
                ComboBox<Grupo> grupos = (ComboBox<Grupo>) vista.lookup("#comboGrupo");
                grupos.getSelectionModel().select(grupos.getItems().stream().filter(g -> g.getId() == 1).findFirst().orElseThrow());
                boton("botonListaGrupo").fire();
                return null;
            });
            esperarEstado("Lista de grupo generada.");
            enFx(() -> {
                comprobar(tabla("tablaGrupo").getItems().size() == 2 && texto("resumenGrupo").contains("Inscritos: 2"),
                        "Lista y encabezado del grupo.");
                pestaña(2);
                boton("botonPendientes").fire();
                return null;
            });
            esperarEstado("Pagos pendientes generados.");
            enFx(() -> {
                comprobar(tabla("tablaPendientes").getItems().size() == 2
                        && texto("resumenPendientes").contains("2699.70"), "Resumen de todos los saldos.");
                ((CheckBox) vista.lookup("#todosAlumnos")).setSelected(false);
                seleccionarAlumno("comboAlumnoPagos", 1);
                comprobar(tabla("tablaPendientes").getItems().isEmpty(), "Cambiar alumno limpia los saldos.");
                boton("botonPendientes").fire();
                return null;
            });
            esperarEstado("Pagos pendientes generados.");
            enFx(() -> {
                comprobar(tabla("tablaPendientes").getItems().size() == 1
                        && texto("resumenPendientes").contains("1499.70"), "Saldo individual.");
                ((ComboBox<?>) vista.lookup("#comboAlumnoPagos")).getSelectionModel().clearSelection();
                boton("botonPendientes").fire();
                comprobar(texto("estado").startsWith("Selecciona un alumno"), "Validación de alumno requerido.");
                boton("botonActualizar").fire();
                return null;
            });
            esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled() && texto("estado").startsWith("Catálogos actualizados")));
            enFx(() -> {
                comprobar(tabla("tablaPendientes").getItems().isEmpty(), "Actualizar catálogos limpia los resultados.");
                pestaña(0);
                comprobar(tabla("tablaBoleta").getItems().isEmpty(), "La recarga limpia la boleta.");
                ((ComboBox<?>) vista.lookup("#comboAlumnoBoleta")).getSelectionModel().clearSelection();
                boton("botonBoleta").fire();
                comprobar(texto("estado").equals("Selecciona un alumno y un periodo."), "Validación de filtros de boleta.");
                return null;
            });
            System.out.println("JavaFX verificado: acceso desde dashboard, tres pestañas, filtros, tablas, validaciones y recuperación de conexión.");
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
    }

    private static void seleccionarAlumno(String id, int alumnoId) {
        ComboBox<Alumno> combo = (ComboBox<Alumno>) vista.lookup("#" + id);
        combo.getSelectionModel().select(combo.getItems().stream()
                .filter(a -> a.getId() == alumnoId).findFirst().orElseThrow());
    }

    private static void seleccionarPeriodo(int periodoId) {
        ComboBox<Periodo> combo = (ComboBox<Periodo>) vista.lookup("#comboPeriodo");
        combo.getSelectionModel().select(combo.getItems().stream()
                .filter(p -> p.getId() == periodoId).findFirst().orElseThrow());
    }

    private static void pestaña(int indice) {
        ((TabPane) vista.lookup("#pestanasReportes")).getSelectionModel().select(indice);
        vista.applyCss();
        vista.layout();
    }

    private static Stage ventanaReportes() {
        return (Stage) Window.getWindows().stream().filter(w -> w instanceof Stage
                && ((Stage) w).getTitle().equals("Reportes")).findFirst().orElseThrow();
    }

    private static Button boton(String id) {
        return (Button) vista.lookup("#" + id);
    }

    private static TableView<?> tabla(String id) {
        return (TableView<?>) vista.lookup("#" + id);
    }

    private static String texto(String id) {
        return ((Label) vista.lookup("#" + id)).getText();
    }

    private static void esperarEstado(String mensaje) throws Exception {
        esperar(() -> enFx(() -> !vista.lookup("#contenido").isDisabled() && texto("estado").equals(mensaje)));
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

    private static void importe(BigDecimal actual, String esperado) {
        comprobar(actual != null && actual.compareTo(new BigDecimal(esperado)) == 0, "Importe esperado " + esperado + ", obtenido " + actual);
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }
}
