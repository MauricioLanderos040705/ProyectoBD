import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.service.AutenticacionService;
import com.escuela.util.*;
import java.math.BigDecimal;
import java.sql.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarCalificaciones {

    @FunctionalInterface
    private interface Accion { void ejecutar() throws Exception; }

    private static final CalificacionDAOImpl notas = new CalificacionDAOImpl();
    private static final ReporteDAOImpl reportes = new ReporteDAOImpl();
    private static Inscripcion inscripcion;
    private static Parent vista;
    private static Parent boleta;

    public static void main(String[] args) throws Exception {
        AutenticacionService acceso = new AutenticacionService();
        if (!acceso.hayUsuarios()) {
            acceso.crearPrimerAdministrador("PruebaAdmin2026!");
        }
        Sesion.iniciar(acceso.autenticar("admin", "PruebaAdmin2026!"));
        inscripcion = new InscripcionDAOImpl().listar().get(0);
        String[] iniciales = {"8.00", "70.00", "90.10", "100.00"};
        for (int parcial = 1; parcial <= 4; parcial++) {
            notas.guardar(new Calificacion(0, inscripcion, parcial, new BigDecimal(iniciales[parcial - 1])));
        }
        importe(leerNota(1), "8.00");
        verificarDAO();
        verificarPantalla();
        System.out.println("CALIFICACIONES VERIFICADAS CON MYSQL.");
    }

    private static void verificarDAO() throws Exception {
        for (int parcial : new int[]{0, 5, 255}) {
            rechazar(() -> notas.guardar(new Calificacion(0, inscripcion, parcial, new BigDecimal("70"))), "entre 1 y 4");
        }
        for (String valor : new String[]{"-0.01", "100.01", "101"}) {
            rechazar(() -> notas.guardar(new Calificacion(0, inscripcion, 1, new BigDecimal(valor))), "entre 0 y 100");
        }
        rechazar(() -> notas.guardar(new Calificacion(0, inscripcion, 1, null)), "entre 0 y 100");
        rechazar(() -> notas.guardar(new Calificacion(0, inscripcion, 1, new BigDecimal("69.999"))), "dos decimales");
        rechazar(() -> notas.guardar(new Calificacion(0, inscripcion, 1, new BigDecimal("70"))), "Ya existe");
        rechazar(() -> notas.actualizar(new Calificacion(1, inscripcion, 2, new BigDecimal("70"))), "Ya existe");
        comprobar(contar() == 4, "Las validaciones conservan las notas.");
        rechazarSQL("UPDATE calificaciones SET parcial=5 WHERE id=1", 3819);
        rechazarSQL("UPDATE calificaciones SET nota=100.01 WHERE id=1", 3819);
        rechazarSQL("UPDATE calificaciones SET nota=-0.01 WHERE id=1", 3819);
        rechazarSQL("INSERT INTO calificaciones(inscripcion_id,parcial,nota) VALUES(1,1,70)", 1062);

        cambiar(1, "0");
        importe(fila().getParcial1(), "0");
        comprobar(fila().getEstado().equals("Reprobada"), "Cero cuenta como nota capturada.");
        for (int p = 1; p <= 4; p++) { cambiar(p, "70"); }
        comprobar(fila().getEstado().equals("Aprobada"), "Cuatro setentas aprueban.");
        cambiar(4, "69.99");
        comprobar(fila().getEstado().equals("Reprobada"), "69.99 no alcanza 70.");
        for (int p = 1; p <= 3; p++) { cambiar(p, "100"); }
        cambiar(4, "60");
        comprobar(fila().getEstado().equals("Reprobada"), "Un promedio alto no sustituye el mínimo por parcial.");
        importe(fila().getPromedio(), "90");
        notas.eliminar(idParcial(4));
        comprobar(fila().getEstado().equals("Pendiente") && fila().getParcial4() == null, "Parcial faltante.");
        notas.guardar(new Calificacion(0, inscripcion, 4, new BigDecimal("100")));
        comprobar(fila().getEstado().equals("Aprobada"), "Cuatro centenas aprueban.");
        importe(fila().getPromedio(), "100");
        Sesion.cerrar();
        try {
            notas.guardar(new Calificacion(0, inscripcion, 1, BigDecimal.ZERO));
            throw new AssertionError("Se requiere administrador.");
        } catch (SecurityException esperado) {
            comprobar(contar() == 4, "Sin sesión no se modifican datos.");
        }
        Sesion.iniciar(new AutenticacionService().autenticar("admin", "PruebaAdmin2026!"));
        for (int p = 1; p <= 4; p++) { cambiar(p, "70"); }
        System.out.println("DAO y MySQL verificados: límites, duplicados, cuatro parciales y aprobación independiente del promedio.");
    }

    private static void verificarPantalla() throws Exception {
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                vista = abrir("calificaciones.fxml");
                boton(vista, "botonActualizar").fire();
                return null;
            });
            esperar(() -> enFx(() -> disponible(vista) && tabla().getItems().size() == 4));
            enFx(() -> {
                ComboBox<Integer> parciales = (ComboBox<Integer>) vista.lookup("#comboParcial");
                comprobar(parciales.getItems().equals(List.of(1, 2, 3, 4)), "Cuatro opciones de parcial.");
                elegirInscripcion();
                boton(vista, "botonGuardar").fire();
                comprobar(texto(vista, "mensajeFormulario").contains("Selecciona un parcial"), "Parcial obligatorio.");
                elegirParcial(4);
                campoNota().setText("100.01");
                boton(vista, "botonGuardar").fire();
                comprobar(texto(vista, "mensajeFormulario").contains("entre 0 y 100"), "Límite en formulario.");
                campoNota().setText("69.999");
                boton(vista, "botonGuardar").fire();
                comprobar(texto(vista, "mensajeFormulario").contains("dos decimales"), "Precisión en formulario.");
                campoNota().setText("69,99");
                boton(vista, "botonGuardar").fire();
                return null;
            });
            esperarGuardado();
            enFx(() -> { boleta = abrir("reportes.fxml"); return null; });
            esperar(() -> enFx(() -> disponible(boleta)));
            enFx(() -> {
                ((ComboBox<?>) boleta.lookup("#comboAlumnoBoleta")).getSelectionModel().selectFirst();
                ((ComboBox<?>) boleta.lookup("#comboPeriodo")).getSelectionModel().selectFirst();
                return null;
            });
            generarBoleta("Reprobada");
            enFx(() -> { elegirParcial(4); campoNota().setText("70"); boton(vista, "botonGuardar").fire(); return null; });
            esperarGuardado();
            generarBoleta("Aprobada");
            enFx(() -> { elegirParcial(4); confirmar(); return null; });
            esperar(() -> enFx(() -> disponible(vista) && tabla().getItems().size() == 3));
            generarBoleta("Pendiente");
            enFx(() -> {
                elegirInscripcion();
                ((ComboBox<Integer>) vista.lookup("#comboParcial")).setValue(4);
                campoNota().setText("100");
                boton(vista, "botonGuardar").fire();
                return null;
            });
            esperarGuardado();
            generarBoleta("Aprobada");
            comprobar(contar() == 4, "Alta del cuarto parcial desde pantalla.");
            System.out.println("JavaFX verificado: alta, edición, eliminación y boleta con cuatro parciales y estados actualizados.");
        } finally {
            enFx(() -> {
                for (Window w : Window.getWindows().toArray(Window[]::new)) { w.hide(); }
                return null;
            });
            Platform.exit();
        }
    }

    private static Parent abrir(String archivo) throws Exception {
        Parent raiz = new FXMLLoader(VerificarCalificaciones.class.getResource("/fxml/" + archivo)).load();
        Stage ventana = new Stage();
        Scene escena = new Scene(raiz, 1200, 750);
        escena.getStylesheets().add(VerificarCalificaciones.class.getResource("/css/estilos.css").toExternalForm());
        ventana.setScene(escena);
        ventana.show();
        return raiz;
    }

    private static void generarBoleta(String estado) throws Exception {
        enFx(() -> { boton(boleta, "botonBoleta").fire(); return null; });
        esperar(() -> enFx(() -> disponible(boleta) && texto(boleta, "estado").equals("Boleta generada.")));
        enFx(() -> {
            TableView<?> tabla = (TableView<?>) boleta.lookup("#tablaBoleta");
            comprobar(tabla.getItems().size() == 1 && tabla.getColumns().size() == 8, "Una fila y ocho columnas.");
            comprobar(tabla.getColumns().get(7).getCellData(0).equals(estado), "Estado en pantalla.");
            if (estado.equals("Pendiente")) { comprobar(tabla.getColumns().get(5).getCellData(0) == null, "Parcial vacío."); }
            return null;
        });
    }

    private static void confirmar() {
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                DialogPane d = (DialogPane) Window.getWindows().stream().map(w -> w.getScene().getRoot())
                        .filter(p -> p instanceof DialogPane).findFirst().orElseThrow();
                ButtonType b = d.getButtonTypes().stream().filter(t -> t.getText().equals("Eliminar")).findFirst().orElseThrow();
                ((Button) d.lookupButton(b)).fire();
            } catch (Throwable e) {
                error.set(e);
                for (Window w : Window.getWindows().toArray(Window[]::new)) {
                    if (w.getScene().getRoot() instanceof DialogPane) { w.hide(); }
                }
            }
        });
        boton(vista, "botonEliminar").fire();
        if (error.get() != null) { throw new AssertionError(error.get()); }
    }

    private static void elegirInscripcion() {
        ((ComboBox<?>) vista.lookup("#comboInscripcion")).getSelectionModel().selectFirst();
    }

    private static void elegirParcial(int parcial) {
        tabla().getSelectionModel().select(tabla().getItems().stream()
                .filter(n -> n.getParcial() == parcial).findFirst().orElseThrow());
    }

    private static void cambiar(int parcial, String nota) throws Exception {
        notas.actualizar(new Calificacion(idParcial(parcial), inscripcion, parcial, new BigDecimal(nota)));
    }

    private static int idParcial(int parcial) throws Exception {
        return notas.listar().stream().filter(n -> n.getParcial() == parcial).findFirst().orElseThrow().getId();
    }

    private static FilaBoleta fila() throws Exception { return reportes.obtenerBoleta(1, 1).get(0); }

    private static BigDecimal leerNota(int id) throws Exception {
        try (Connection c = ConexionBD.getConexion(); PreparedStatement s = c.prepareStatement("SELECT nota FROM calificaciones WHERE id=?")) {
            s.setInt(1, id);
            try (ResultSet r = s.executeQuery()) {
                comprobar(r.next(), "Se conserva la nota " + id);
                return r.getBigDecimal(1);
            }
        }
    }

    private static int contar() throws Exception { return numero("SELECT COUNT(*) FROM calificaciones"); }

    private static int numero(String sql) throws Exception {
        try (Connection c = ConexionBD.getConexion(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getInt(1);
        }
    }

    private static void ejecutar(String sql) throws Exception {
        try (Connection c = ConexionBD.getConexion(); Statement s = c.createStatement()) { s.executeUpdate(sql); }
    }

    private static void rechazarSQL(String sql, int codigo) throws Exception {
        try { ejecutar(sql); throw new AssertionError("MySQL debe rechazar el dato."); }
        catch (SQLException e) { comprobar(e.getErrorCode() == codigo, "Restricción de MySQL."); }
    }

    private static void rechazar(Accion accion, String mensaje) throws Exception {
        try { accion.ejecutar(); throw new AssertionError("Se esperaba rechazar el dato."); }
        catch (IllegalArgumentException e) { comprobar(e.getMessage().contains(mensaje), "Mensaje esperado: " + mensaje); }
    }

    private static TableView<Calificacion> tabla() { return (TableView<Calificacion>) vista.lookup("#tablaCalificaciones"); }
    private static TextField campoNota() { return (TextField) vista.lookup("#campoNota"); }
    private static Button boton(Parent p, String id) { return (Button) p.lookup("#" + id); }
    private static String texto(Parent p, String id) { return ((Label) p.lookup("#" + id)).getText(); }
    private static boolean disponible(Parent p) { return !p.lookup("#contenido").isDisabled(); }

    private static void esperarGuardado() throws Exception {
        esperar(() -> enFx(() -> disponible(vista) && texto(vista, "mensajeFormulario").equals("Calificación guardada correctamente.")));
    }

    private static void esperar(Callable<Boolean> condicion) throws Exception {
        for (int i = 0; i < 300; i++) {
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
        comprobar(actual != null && actual.compareTo(new BigDecimal(esperado)) == 0, "Nota esperada " + esperado + ", obtenida " + actual);
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) { throw new AssertionError(mensaje); }
    }
}
