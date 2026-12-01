import com.escuela.App;
import com.escuela.dao.AlumnoDAO;
import com.escuela.dao.impl.AlumnoDAOImpl;
import com.escuela.dao.impl.CarreraDAOImpl;
import com.escuela.model.Alumno;
import com.escuela.model.Carrera;
import com.escuela.util.ConexionBD;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;

public class VerificarAlumnos {

    private static Parent vista;
    private static final AlumnoDAO dao = new AlumnoDAOImpl();

    public static void main(String[] args) throws Exception {
        Carrera carrera = new CarreraDAOImpl().listar().get(0);
        Carrera otraCarrera;
        try (Connection conexion = ConexionBD.getConexion();
             var consulta = conexion.prepareStatement(
                     "INSERT INTO carreras (nombre, duracion_semestres) VALUES (?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, "Ingeniería de Prueba");
            consulta.setInt(2, 8);
            consulta.executeUpdate();
            try (var claves = consulta.getGeneratedKeys()) {
                claves.next();
                otraCarrera = new Carrera(claves.getInt(1), "Ingeniería de Prueba");
            }
        }

        int iniciales = dao.listar().size();
        comprobar(iniciales == 1, "Debe cargar al alumno del script anterior.");
        Alumno alumno = new Alumno(0, "Ana", "O'Connor", LocalDate.of(2005, 3, 10),
                "ana.oconnor@example.com", carrera);
        dao.guardar(alumno);
        comprobar(alumno.getId() > 0, "El alta debe devolver el ID generado por MySQL.");
        comprobar(dao.listar().size() == iniciales + 1, "El listado debe incluir el alta.");
        comprobar(dao.buscar("  o'connor ").size() == 1, "Debe buscar apellidos con apóstrofos.");
        comprobar(dao.buscar("ANA.OCONNOR@EXAMPLE.COM").size() == 1, "Debe buscar por correo.");
        comprobar(dao.buscar("' OR 1=1 --").isEmpty(), "La búsqueda debe parametrizar el texto.");

        Alumno especial = new Alumno(0, "Luz_%!", "Prueba", LocalDate.of(2005, 2, 1),
                "luz@example.com", carrera);
        dao.guardar(especial);
        comprobar(dao.buscar("%").size() == 1, "Porcentaje debe ser literal.");
        comprobar(dao.buscar("_").size() == 1, "Guion bajo debe ser literal.");
        comprobar(dao.buscar("!").size() == 1, "Exclamación debe ser literal.");

        Alumno editado = new Alumno(alumno.getId(), "Ángela", "Pérez", LocalDate.of(2004, 1, 2),
                "angela@example.com", otraCarrera);
        dao.actualizar(editado);
        dao.actualizar(editado);
        Alumno recuperado = dao.buscar("angela@example.com").get(0);
        comprobar(recuperado.getId() == alumno.getId(), "La edición debe conservar el ID.");
        comprobar(recuperado.getNombre().equals("Ángela")
                && recuperado.getApellidos().equals("Pérez")
                && recuperado.getFechaNacimiento().equals(LocalDate.of(2004, 1, 2))
                && recuperado.getCarrera().getId() == otraCarrera.getId(),
                "La edición debe persistir todos los campos.");
        comprobar(dao.listar().size() == iniciales + 2, "La edición no debe insertar otra fila.");
        try {
            dao.actualizar(new Alumno(Integer.MAX_VALUE, "No", "Existe",
                    LocalDate.of(2005, 1, 1), "no@example.com", carrera));
            throw new AssertionError("Debe informar si el alumno ya no existe.");
        } catch (SQLException esperado) {
            comprobar(esperado.getMessage().contains("ya no existe"), "Debe informar la falta del alumno.");
        }
        try {
            dao.guardar(new Alumno(0, "Sin", "Carrera", LocalDate.of(2005, 1, 1),
                    "sin@example.com", new Carrera(-1, "Inexistente")));
            throw new AssertionError("Debe respetar la clave foránea.");
        } catch (SQLException esperado) {
            comprobar(dao.listar().size() == iniciales + 2, "Un alta rechazada no debe dejar datos parciales.");
        }
        System.out.println("DAO verificado con MySQL: listado, búsqueda literal, alta y edición de todos los campos.");

        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                Stage principal = new Stage();
                new App().start(principal);
                ((Button) principal.getScene().lookup("#botonAlumnos")).fire();
                Stage alumnos = (Stage) Window.getWindows().stream()
                        .filter(ventana -> ventana instanceof Stage
                                && ((Stage) ventana).getTitle().equals("Alumnos"))
                        .findFirst().orElseThrow();
                vista = alumnos.getScene().getRoot();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> tabla().getItems().size()) == iniciales + 2,
                    "La ventana debe listar los alumnos de MySQL.");

            int antes = dao.listar().size();
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(!etiqueta("mensajeFormulario").getText().isBlank(), "Debe validar campos vacíos.");
                llenar("Lucía", "García", "correo-invalido", LocalDate.of(2005, 5, 5), carrera.getId());
                boton("botonGuardar").fire();
                comprobar(etiqueta("mensajeFormulario").getText().contains("correo válido"), "Debe validar correo.");
                texto("campoCorreo").setText("lucia@example.com");
                fecha().setValue(LocalDate.now().plusDays(1));
                boton("botonGuardar").fire();
                comprobar(etiqueta("mensajeFormulario").getText().contains("hoy o anterior"), "Debe validar fecha futura.");
                fecha().getEditor().setText("fecha incorrecta");
                boton("botonGuardar").fire();
                comprobar(etiqueta("mensajeFormulario").getText().contains("fecha de nacimiento válida"),
                        "Debe validar el texto escrito en el DatePicker.");
                llenar("Lucía", "García", "lucia@example.com", LocalDate.of(2005, 5, 5), carrera.getId());
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(dao.listar().size() == antes + 1, "El formulario debe insertar una sola vez.");
            int idLucia = dao.buscar("lucia@example.com").get(0).getId();
            comprobar(enFx(() -> etiqueta("mensajeFormulario").getText()).contains("guardado correctamente"),
                    "Debe confirmar que se guardó el alumno.");

            enFx(() -> {
                Alumno fila = tabla().getItems().stream().filter(item -> item.getId() == idLucia).findFirst().orElseThrow();
                tabla().getSelectionModel().select(fila);
                comprobar(texto("campoNombre").getText().equals("Lucía"), "La selección debe cargar el formulario.");
                comprobar(etiqueta("tituloFormulario").getText().contains("#" + idLucia),
                        "Debe mostrar el alumno en edición.");
                llenar("Luciana", "García Ruiz", "luciana@example.com", LocalDate.of(2004, 6, 6), otraCarrera.getId());
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Alumno desdeFormulario = dao.buscar("luciana@example.com").get(0);
            comprobar(desdeFormulario.getId() == idLucia
                    && desdeFormulario.getCarrera().getId() == otraCarrera.getId()
                    && desdeFormulario.getFechaNacimiento().equals(LocalDate.of(2004, 6, 6))
                    && desdeFormulario.getApellidos().equals("García Ruiz"), "La edición visual debe persistir en MySQL.");
            comprobar(dao.buscar("lucia@example.com").isEmpty(), "El correo anterior debe desaparecer.");
            comprobar(dao.listar().size() == antes + 1, "Editar desde la ventana no debe duplicar alumnos.");

            buscar("rivera");
            comprobar(enFx(() -> tabla().getItems().size()) == 1, "Debe buscar por apellidos desde la ventana.");
            buscar("sin-resultados");
            comprobar(enFx(() -> tabla().getItems().isEmpty()), "Debe manejar búsquedas sin coincidencias.");
            buscar("");
            comprobar(enFx(() -> tabla().getItems().size()) == antes + 1, "Una búsqueda vacía debe mostrar todos.");

            Path ruta = Path.of("target/classes/config.properties");
            String config = Files.readString(ruta);
            enFx(() -> {
                tabla().getSelectionModel().select(0);
                boton("botonNuevo").fire();
                comprobar(texto("campoNombre").getText().isBlank() && combo().getValue() == null,
                        "Nuevo debe limpiar los datos y la selección.");
                llenar("Mario", "Prueba", "mario@example.com", LocalDate.of(2005, 1, 1), carrera.getId());
                return null;
            });
            Files.writeString(ruta, config.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> etiqueta("estado").getText()).contains("No se pudo completar"),
                    "Debe informar un fallo de MySQL.");
            comprobar(enFx(() -> texto("campoNombre").getText()).equals("Mario"),
                    "Un fallo de guardado debe conservar el formulario.");
            Files.writeString(ruta, config);
            comprobar(dao.buscar("mario@example.com").isEmpty(), "El guardado fallido no debe insertar.");
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(dao.buscar("mario@example.com").size() == 1, "Debe permitir reintentar después del error.");
            comprobar(dao.listar().size() == antes + 2, "Nuevo y reintento deben crear una sola alta.");

            System.out.println("JavaFX verificado desde la ventana principal: listado, búsqueda, alta, edición, validaciones y recuperación de errores.");
        } finally {
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("MÓDULO DE ALUMNOS VERIFICADO CON MYSQL.");
    }

    private static void buscar(String filtro) throws Exception {
        enFx(() -> {
            texto("campoBusqueda").setText(filtro);
            boton("botonBuscar").fire();
            return null;
        });
        esperarDisponible();
    }

    private static void llenar(String nombre, String apellidos, String correo, LocalDate nacimiento, int carreraId) {
        texto("campoNombre").setText(nombre);
        texto("campoApellidos").setText(apellidos);
        texto("campoCorreo").setText(correo);
        fecha().setValue(nacimiento);
        combo().setValue(combo().getItems().stream().filter(item -> item.getId() == carreraId).findFirst().orElseThrow());
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<Carrera> combo() {
        return (ComboBox<Carrera>) vista.lookup("#comboCarrera");
    }

    @SuppressWarnings("unchecked")
    private static TableView<Alumno> tabla() {
        return (TableView<Alumno>) vista.lookup("#tablaAlumnos");
    }

    private static DatePicker fecha() {
        return (DatePicker) vista.lookup("#fechaNacimiento");
    }

    private static TextField texto(String id) {
        return (TextField) vista.lookup("#" + id);
    }

    private static Label etiqueta(String id) {
        return (Label) vista.lookup("#" + id);
    }

    private static Button boton(String id) {
        return (Button) vista.lookup("#" + id);
    }

    private static void esperarDisponible() throws Exception {
        for (int intento = 0; intento < 300; intento++) {
            if (enFx(() -> !vista.lookup("#contenido").isDisabled())) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("La operación de MySQL agotó el tiempo de espera.");
    }

    private static <T> T enFx(Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get(30, java.util.concurrent.TimeUnit.SECONDS);
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }
}
