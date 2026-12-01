import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.util.ConexionBD;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.concurrent.*;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarPagos {

    private static final PagoDAOImpl pagos = new PagoDAOImpl();
    private static final ConceptoPagoDAOImpl conceptos = new ConceptoPagoDAOImpl();
    private static final LocalDate FECHA = LocalDate.of(2026, 8, 18);
    private static Parent vista;

    public static void main(String[] args) throws Exception {
        Alumno alumno = new AlumnoDAOImpl().listar().get(0);
        ConceptoPago inscripcion = conceptos.listar().stream().filter(c -> c.getDescripcion().equals("Inscripción"))
                .findFirst().orElseThrow();
        ConceptoPago colegiatura = conceptos.listar().stream().filter(c -> c.getDescripcion().equals("Colegiatura"))
                .findFirst().orElseThrow();
        comprobar(conceptos.listar().size() == 2
                && inscripcion.getMontoBase().compareTo(new BigDecimal("1500.00")) == 0
                && colegiatura.getMontoBase().compareTo(new BigDecimal("1200.00")) == 0,
                "El script debe cargar los dos conceptos ficticios.");
        comprobar(pagos.listar().isEmpty(), "Debe manejar un listado sin pagos.");
        Alumno otroAlumno = new Alumno(0, "Carla_%! O'Connor", "Prueba", LocalDate.of(2005, 1, 1),
                "carla@example.com", alumno.getCarrera());
        new AlumnoDAOImpl().guardar(otroAlumno);
        int conceptoId;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(
                     "INSERT INTO conceptos_pago (descripcion, monto_base) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, "Cuota O'Connor_%!");
            consulta.setBigDecimal(2, BigDecimal.ZERO);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                claves.next();
                conceptoId = claves.getInt(1);
            }
        }
        ConceptoPago especial = conceptos.listar().stream().filter(c -> c.getId() == conceptoId).findFirst().orElseThrow();
        Pago primero = new Pago(0, alumno, inscripcion, new BigDecimal("0.01"), FECHA);
        Pago segundo = new Pago(0, alumno, inscripcion, new BigDecimal("0.01"), FECHA);
        Pago tercero = new Pago(0, otroAlumno, especial, new BigDecimal("250.50"), FECHA.plusDays(1));
        pagos.guardar(primero);
        pagos.guardar(segundo);
        pagos.guardar(tercero);
        comprobar(primero.getId() > 0 && segundo.getId() != primero.getId() && pagos.listar().size() == 3,
                "Debe permitir varios pagos del mismo alumno y concepto.");
        comprobar(pago(primero.getId()).getMonto().compareTo(new BigDecimal("0.01")) == 0,
                "Debe guardar centavos exactamente.");
        Pago editado = new Pago(primero.getId(), otroAlumno, colegiatura, new BigDecimal("99999999.99"), FECHA.plusDays(2));
        pagos.actualizar(editado);
        pagos.actualizar(editado);
        Pago leido = pago(primero.getId());
        comprobar(leido.getAlumno().getId() == otroAlumno.getId()
                && leido.getConcepto().getId() == colegiatura.getId()
                && leido.getMonto().compareTo(new BigDecimal("99999999.99")) == 0
                && leido.getFecha().equals(FECHA.plusDays(2)) && pagos.listar().size() == 3,
                "Debe editar todos los campos conservando el ID y admitir el máximo del esquema.");
        comprobar(leido.getConcepto().getMontoBase().compareTo(new BigDecimal("1200.00")) == 0
                && leido.getAlumno().getCarrera().getId() == alumno.getCarrera().getId(),
                "Debe recuperar los datos relacionados completos.");
        for (String monto : new String[]{"0", "-1", "100000000.00", "0.001", "1.234"}) {
            rechazo(() -> pagos.guardar(new Pago(0, alumno, inscripcion, new BigDecimal(monto), FECHA)), "monto");
        }
        rechazo(() -> pagos.guardar(new Pago(0, alumno, inscripcion, null, FECHA)), "monto");
        rechazo(() -> pagos.guardar(new Pago(0, null, inscripcion, BigDecimal.ONE, FECHA)), "Selecciona");
        rechazo(() -> pagos.guardar(new Pago(0, alumno, null, BigDecimal.ONE, FECHA)), "Selecciona");
        rechazo(() -> pagos.guardar(new Pago(0, alumno, inscripcion, BigDecimal.ONE, null)), "fecha");
        rechazo(() -> pagos.guardar(new Pago(0, alumno, inscripcion, BigDecimal.ONE, LocalDate.of(999, 1, 1))), "fecha");
        rechazo(() -> pagos.actualizar(new Pago(Integer.MAX_VALUE, alumno, inscripcion, BigDecimal.ONE, FECHA)), "ya no existe");

        Alumno alumnoInexistente = new Alumno(Integer.MAX_VALUE, "No", "Existe", LocalDate.of(2005, 1, 1),
                "no@example.com", alumno.getCarrera());
        ConceptoPago conceptoInexistente = new ConceptoPago(Integer.MAX_VALUE, "No existe", BigDecimal.ONE);
        Pago altaFallida = new Pago(0, alumnoInexistente, inscripcion, BigDecimal.ONE, FECHA);
        rechazo(() -> pagos.guardar(altaFallida), null);
        rechazo(() -> pagos.guardar(new Pago(0, alumno, conceptoInexistente, BigDecimal.ONE, FECHA)), null);
        rechazo(() -> pagos.actualizar(new Pago(tercero.getId(), alumno, conceptoInexistente, BigDecimal.ONE, FECHA)), null);
        comprobar(altaFallida.getId() == 0 && pagos.listar().size() == 3
                && pago(tercero.getId()).getAlumno().getId() == otroAlumno.getId()
                && pago(tercero.getId()).getConcepto().getId() == especial.getId()
                && pago(tercero.getId()).getMonto().compareTo(new BigDecimal("250.50")) == 0,
                "Las claves foráneas inválidas deben conservar los datos originales.");
        comprobar(pagos.buscar("%").size() == 2 && pagos.buscar("_").size() == 2
                && pagos.buscar("O'Connor").size() == 2 && pagos.buscar("' OR 1=1 --").isEmpty(),
                "Debe buscar caracteres especiales como texto y parametrizar consultas.");
        comprobar(pagos.buscar(otroAlumno.getCorreo().toUpperCase()).size() == 2
                && pagos.buscar("Colegiatura").size() == 1
                && pagos.buscar(FECHA.plusDays(2).toString()).size() == 1
                && pagos.buscar("2026-08").size() == 3 && pagos.buscar(null).size() == 3,
                "Debe buscar por correo, concepto, fecha completa, mes y sin filtro.");
        comprobar(pagos.listar().get(0).getId() == primero.getId(), "Debe ordenar por fecha e ID descendentes.");
        System.out.println("DAO de pagos verificado: listado, búsqueda, alta, edición, centavos, límites y rechazos sin pérdida de datos.");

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
                ((Button) principal.getScene().lookup("#botonPagos")).fire();
                ((Button) principal.getScene().lookup("#botonPagos")).fire();
                comprobar(Window.getWindows().stream().filter(w -> w instanceof Stage
                        && ((Stage) w).getTitle().equals("Pagos")).count() == 1, "Debe abrir una sola ventana de pagos.");
                vista = ventana("Pagos").getScene().getRoot();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> tabla().getItems().size()) == pagos.listar().size(), "Debe listar los pagos de MySQL.");
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona"), "Debe exigir alumno y concepto.");
                elegirAlumno(alumno.getId());
                elegirConcepto(inscripcion.getId());
                comprobar(texto("campoMonto").getText().equals("1500.00"), "Debe proponer el monto base.");
                texto("campoMonto").setText("importe");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("numérico"), "Debe validar monto numérico.");
                texto("campoMonto").setText("0");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("mayor que 0"), "Debe validar monto positivo.");
                texto("campoMonto").setText("100000000");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("99999999.99"), "Debe validar el máximo.");
                texto("campoMonto").setText("12.345");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("dos decimales"), "Debe validar precisión.");
                texto("campoMonto").setText("125,50");
                fecha().getEditor().setText("fecha incorrecta");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("fecha válida"), "Debe validar la fecha escrita.");
                fecha().getEditor().clear();
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona una fecha"), "Debe exigir fecha.");
                escribirFecha(FECHA.plusDays(5));
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(pagos.listar().size() == 4, "Un doble clic durante el guardado debe producir un solo pago.");
            Pago pagoUI = pagos.listar().stream().filter(p -> p.getId() != primero.getId()
                    && p.getId() != segundo.getId() && p.getId() != tercero.getId()).findFirst().orElseThrow();
            comprobar(pagoUI.getMonto().compareTo(new BigDecimal("125.50")) == 0, "Debe aceptar coma decimal y monto ajustado.");
            enFx(() -> {
                seleccionar(p -> p.getId() == pagoUI.getId());
                comprobar(texto("campoMonto").getText().equals("125.50")
                        && fecha().getValue().equals(FECHA.plusDays(5)),
                        "Al editar debe cargar el monto recibido y la fecha del pago.");
                elegirAlumno(otroAlumno.getId());
                elegirConcepto(colegiatura.getId());
                comprobar(texto("campoMonto").getText().equals("1200.00"), "Cambiar concepto debe proponer su monto base.");
                texto("campoMonto").setText("0.01");
                escribirFecha(FECHA.plusDays(10));
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Pago uiEditado = pago(pagoUI.getId());
            comprobar(uiEditado.getAlumno().getId() == otroAlumno.getId()
                    && uiEditado.getConcepto().getId() == colegiatura.getId()
                    && uiEditado.getMonto().compareTo(new BigDecimal("0.01")) == 0
                    && uiEditado.getFecha().equals(FECHA.plusDays(10)) && pagos.listar().size() == 4,
                    "La edición visual debe guardar los cuatro campos conservando el ID.");
            enFx(() -> {
                seleccionar(p -> p.getId() == pagoUI.getId());
                comprobar(texto("campoMonto").getText().equals("0.01"),
                        "El monto recibido debe prevalecer al cargar una fila.");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(pagos.listar().size() == 4, "Guardar una edición sin cambios no debe duplicar el pago.");
            buscar(otroAlumno.getCorreo());
            comprobar(enFx(() -> tabla().getItems().size()) == pagos.buscar(otroAlumno.getCorreo()).size(),
                    "Debe buscar por correo desde el formulario.");
            buscar("Colegiatura");
            comprobar(enFx(() -> tabla().getItems().size()) == pagos.buscar("Colegiatura").size(), "Debe buscar por concepto.");
            buscar(FECHA.plusDays(10).toString());
            comprobar(enFx(() -> tabla().getItems().size()) == 1, "Debe buscar por fecha desde la ventana.");
            buscar("sin coincidencias");
            comprobar(enFx(() -> tabla().getItems().isEmpty()), "Debe manejar búsquedas sin resultados.");
            buscar("");

            Path ruta = Path.of("target/classes/config.properties");
            String config = Files.readString(ruta);
            enFx(() -> {
                fecha().getEditor().setText("incorrecta");
                boton("botonNuevo").fire();
                comprobar(comboAlumno().getValue() == null && comboConcepto().getValue() == null
                        && texto("campoMonto").getText().isBlank()
                        && fecha().getEditor().getText().equals(fecha().getConverter().toString(LocalDate.now())),
                        "Nuevo debe restablecer todos los controles.");
                elegirAlumno(otroAlumno.getId());
                elegirConcepto(especial.getId());
                texto("campoMonto").setText("6.25");
                escribirFecha(FECHA.plusDays(20));
                return null;
            });
            Files.writeString(ruta, config.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("No se pudo completar")
                    && enFx(() -> texto("campoMonto").getText()).equals("6.25")
                    && enFx(() -> comboAlumno().getValue().getId()) == otroAlumno.getId()
                    && enFx(() -> comboConcepto().getValue().getId()) == especial.getId(),
                    "Un error debe conservar el formulario.");
            Files.writeString(ruta, config);
            comprobar(pagos.listar().size() == 4, "El fallo de conexión no debe guardar parcialmente.");
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(pagos.listar().size() == 5, "El reintento debe producir una sola alta.");
            enFx(() -> { boton("botonActualizar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> tabla().getItems().size()) == pagos.listar().size(), "Debe recargar el listado.");
            System.out.println("JavaFX verificado: navegación, listado, búsqueda, alta, edición, monto base ajustable, validaciones y reintentos.");

            Parent alumnosVista = enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonAlumnos")).fire();
                return ventana("Alumnos").getScene().getRoot();
            });
            esperar(() -> enFx(() -> !alumnosVista.lookup("#contenido").isDisabled()));
            comprobar(enFx(() -> ((TableView<?>) alumnosVista.lookup("#tablaAlumnos")).getItems().size()) == 2,
                    "Debe conservar el módulo de alumnos.");
            Parent inscripcionesVista = enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonInscripciones")).fire();
                return ventana("Inscripciones").getScene().getRoot();
            });
            esperar(() -> enFx(() -> !inscripcionesVista.lookup("#contenido").isDisabled()));
            comprobar(enFx(() -> ((TableView<?>) inscripcionesVista.lookup("#tablaInscripciones")).getItems().size()) == 1,
                    "El script actualizado debe conservar la inscripción de prueba.");
            System.out.println("Compatibilidad con alumnos e inscripciones y datos iniciales verificada.");
        } finally {
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("PAGOS VERIFICADOS CON MYSQL.");
    }

    private static Pago pago(int id) throws SQLException {
        return pagos.listar().stream().filter(p -> p.getId() == id).findFirst().orElseThrow();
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

    private static void buscar(String filtro) throws Exception {
        enFx(() -> {
            texto("campoBusqueda").setText(filtro);
            boton("botonBuscar").fire();
            return null;
        });
        esperarDisponible();
    }

    @SuppressWarnings("unchecked")
    private static TableView<Pago> tabla() {
        return (TableView<Pago>) vista.lookup("#tablaPagos");
    }

    private static void seleccionar(Predicate<Pago> filtro) {
        tabla().getSelectionModel().select(tabla().getItems().stream().filter(filtro).findFirst().orElseThrow());
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<Alumno> comboAlumno() {
        return (ComboBox<Alumno>) vista.lookup("#comboAlumno");
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<ConceptoPago> comboConcepto() {
        return (ComboBox<ConceptoPago>) vista.lookup("#comboConcepto");
    }

    private static void elegirAlumno(int id) {
        comboAlumno().setValue(comboAlumno().getItems().stream().filter(a -> a.getId() == id).findFirst().orElseThrow());
    }

    private static void elegirConcepto(int id) {
        comboConcepto().setValue(comboConcepto().getItems().stream().filter(c -> c.getId() == id).findFirst().orElseThrow());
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
        return (DatePicker) vista.lookup("#fechaPago");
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
