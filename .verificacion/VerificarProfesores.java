import com.escuela.App;
import com.escuela.dao.ProfesorDAO;
import com.escuela.dao.impl.ProfesorDAOImpl;
import com.escuela.dao.impl.DepartamentoDAOImpl;
import com.escuela.model.Profesor;
import com.escuela.model.Departamento;
import com.escuela.util.ConexionBD;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;

public class VerificarProfesores {

    private static Parent vista;
    private static final ProfesorDAO dao = new ProfesorDAOImpl();

    public static void main(String[] args) throws Exception {
        Departamento departamento = new DepartamentoDAOImpl().listar().get(0);
        Departamento otroDepartamento;
        try (Connection conexion = ConexionBD.getConexion();
             var consulta = conexion.prepareStatement(
                     "INSERT INTO departamentos (nombre) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, "Ciencias Básicas");
            consulta.executeUpdate();
            try (var claves = consulta.getGeneratedKeys()) {
                claves.next();
                otroDepartamento = new Departamento(claves.getInt(1), "Ciencias Básicas");
            }
        }

        int iniciales = dao.listar().size();
        comprobar(iniciales == 1, "Debe listar el profesor del script anterior.");
        Profesor profesor = new Profesor(0, "Ana", "O'Connor", "ana.oconnor@example.com", departamento);
        dao.guardar(profesor);
        comprobar(profesor.getId() > 0, "El alta debe devolver el ID generado.");
        comprobar(dao.listar().size() == iniciales + 1, "El listado debe incluir el alta.");
        comprobar(dao.buscar("  o'connor ").size() == 1, "Debe buscar apellidos con apóstrofos.");
        comprobar(dao.buscar("ANA.OCONNOR@EXAMPLE.COM").size() == 1, "Debe buscar por correo.");
        comprobar(dao.buscar("' OR 1=1 --").isEmpty(), "La búsqueda debe parametrizar el texto.");
        Profesor especial = new Profesor(0, "Luz_%!", "Prueba", "luz@example.com", departamento);
        dao.guardar(especial);
        comprobar(dao.buscar("%").size() == 1, "Porcentaje debe ser literal.");
        comprobar(dao.buscar("_").size() == 1, "Guion bajo debe ser literal.");
        comprobar(dao.buscar("!").size() == 1, "Exclamación debe ser literal.");
        comprobar(dao.buscar(null).size() == iniciales + 2, "Una búsqueda nula debe listar todos.");

        Profesor editado = new Profesor(profesor.getId(), "Ángela", "Pérez", "angela@example.com", otroDepartamento);
        dao.actualizar(editado);
        dao.actualizar(editado);
        Profesor recuperado = dao.buscar("angela@example.com").get(0);
        comprobar(recuperado.getId() == profesor.getId()
                && recuperado.getNombre().equals("Ángela")
                && recuperado.getApellidos().equals("Pérez")
                && recuperado.getDepartamento().getId() == otroDepartamento.getId(),
                "Debe editar todos los campos y conservar el ID.");
        comprobar(dao.listar().size() == iniciales + 2, "Editar no debe crear otra fila.");

        try {
            dao.actualizar(new Profesor(Integer.MAX_VALUE, "No", "Existe", "no@example.com", departamento));
            throw new AssertionError("Debe informar si ya no existe el profesor.");
        } catch (SQLException esperado) {
            comprobar(esperado.getMessage().contains("ya no existe"), "Debe informar la falta del profesor.");
        }
        try {
            dao.guardar(new Profesor(0, "Sin", "Departamento", "sin@example.com", new Departamento(-1, "Inexistente")));
            throw new AssertionError("Debe respetar la clave foránea.");
        } catch (SQLException esperado) {
            comprobar(dao.listar().size() == iniciales + 2, "Un alta rechazada no debe dejar una fila.");
        }
        System.out.println("DAO de profesores verificado en MySQL: listado, búsqueda, alta y edición de todos los campos.");

        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                Stage principal = new Stage();
                new App().start(principal);
                ((Button) principal.getScene().lookup("#botonProfesores")).fire();
                ((Button) principal.getScene().lookup("#botonProfesores")).fire();
                long ventanas = Window.getWindows().stream()
                        .filter(ventana -> ventana instanceof Stage
                                && ((Stage) ventana).getTitle().equals("Profesores")).count();
                comprobar(ventanas == 1, "Debe abrir una sola ventana del módulo.");
                vista = ventana("Profesores").getScene().getRoot();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> tabla().getItems().size()) == iniciales + 2,
                    "Debe mostrar los profesores de MySQL.");

            int antes = dao.listar().size();
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(etiqueta("mensajeFormulario").getText().contains("Completa todos"),
                        "Debe validar campos vacíos.");
                texto("campoNombre").setText("Lucía");
                texto("campoApellidos").setText("García");
                texto("campoCorreo").setText("lucia@example.com");
                boton("botonGuardar").fire();
                comprobar(etiqueta("mensajeFormulario").getText().contains("departamento"),
                        "Debe exigir seleccionar un departamento.");

                llenar("Lucía", "García", "correo-invalido", departamento.getId());
                boton("botonGuardar").fire();
                comprobar(etiqueta("mensajeFormulario").getText().contains("correo válido"), "Debe validar correo.");
                llenar("L".repeat(81), "García", "lucia@example.com", departamento.getId());
                boton("botonGuardar").fire();
                comprobar(etiqueta("mensajeFormulario").getText().contains("Máximos permitidos"),
                        "Debe respetar la longitud del esquema.");
                llenar("  Lucía  ", "  García  ", "  lucia@example.com  ", departamento.getId());
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(dao.listar().size() == antes + 1, "El formulario debe insertar una sola vez.");
            Profesor lucia = dao.buscar("lucia@example.com").get(0);
            comprobar(lucia.getNombre().equals("Lucía") && lucia.getApellidos().equals("García")
                    && lucia.getCorreo().equals("lucia@example.com"), "Debe quitar espacios de los extremos.");
            comprobar(enFx(() -> etiqueta("mensajeFormulario").getText()).contains("guardado correctamente"),
                    "Debe confirmar el guardado.");

            enFx(() -> {
                Profesor fila = tabla().getItems().stream()
                        .filter(item -> item.getId() == lucia.getId()).findFirst().orElseThrow();
                tabla().getSelectionModel().select(fila);
                comprobar(texto("campoNombre").getText().equals("Lucía")
                        && texto("campoApellidos").getText().equals("García")
                        && combo().getValue().getId() == departamento.getId(),
                        "Seleccionar la fila debe cargar el formulario.");
                comprobar(etiqueta("tituloFormulario").getText().contains("#" + lucia.getId()),
                        "Debe indicar el profesor en edición.");
                llenar("Luciana", "García Ruiz", "luciana@example.com", otroDepartamento.getId());
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Profesor desdeFormulario = dao.buscar("luciana@example.com").get(0);
            comprobar(desdeFormulario.getId() == lucia.getId()
                    && desdeFormulario.getNombre().equals("Luciana")
                    && desdeFormulario.getApellidos().equals("García Ruiz")
                    && desdeFormulario.getDepartamento().getId() == otroDepartamento.getId(),
                    "La edición visual debe persistir todos los campos.");
            comprobar(dao.buscar("lucia@example.com").isEmpty(), "Debe sustituir el correo anterior.");
            comprobar(dao.listar().size() == antes + 1, "Editar desde la ventana no debe duplicar profesores.");

            buscar("torres");
            comprobar(enFx(() -> tabla().getItems().size()) == 1, "Debe buscar apellidos desde la ventana.");
            buscar("luciana@example.com");
            comprobar(enFx(() -> tabla().getItems().size()) == 1, "Debe buscar correos desde la ventana.");
            buscar("sin-resultados");
            comprobar(enFx(() -> tabla().getItems().isEmpty()), "Debe mostrar búsquedas sin coincidencias.");
            buscar("");
            comprobar(enFx(() -> tabla().getItems().size()) == antes + 1, "Una búsqueda vacía debe listar todos.");

            Path ruta = Path.of("target/classes/config.properties");
            String config = Files.readString(ruta);
            enFx(() -> {
                tabla().getSelectionModel().select(0);
                boton("botonNuevo").fire();
                comprobar(texto("campoNombre").getText().isBlank()
                        && texto("campoApellidos").getText().isBlank()
                        && texto("campoCorreo").getText().isBlank() && combo().getValue() == null,
                        "Nuevo debe limpiar el formulario.");
                llenar("Mario", "Prueba", "mario@example.com", departamento.getId());
                return null;
            });
            Files.writeString(ruta, config.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> etiqueta("estado").getText()).contains("No se pudo completar"),
                    "Debe informar un fallo de MySQL.");
            comprobar(enFx(() -> texto("campoNombre").getText()).equals("Mario")
                    && enFx(() -> combo().getValue().getId()) == departamento.getId(),
                    "El guardado fallido debe conservar el formulario.");
            Files.writeString(ruta, config);
            comprobar(dao.buscar("mario@example.com").isEmpty(), "El guardado fallido no debe insertar.");
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(dao.buscar("mario@example.com").size() == 1, "Debe permitir reintentar.");
            comprobar(dao.listar().size() == antes + 2, "Nuevo y reintento deben crear una sola alta.");

            enFx(() -> { boton("botonActualizar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> tabla().getItems().size()) == antes + 2, "Actualizar debe recargar MySQL.");
            System.out.println("Formulario de profesores verificado: búsqueda, alta, edición, validaciones y reintento sin duplicados.");

            Parent alumnos = enFx(() -> {
                Stage principal = ventana("Sistema Escolar");
                ((Button) principal.getScene().lookup("#botonAlumnos")).fire();
                return ventana("Alumnos").getScene().getRoot();
            });
            esperar(() -> enFx(() -> !alumnos.lookup("#contenido").isDisabled()));
            comprobar(enFx(() -> ((TableView<?>) alumnos.lookup("#tablaAlumnos")).getItems().size()) == 1,
                    "El módulo de alumnos debe seguir disponible.");
            enFx(() -> {
                Stage principal = ventana("Sistema Escolar");
                ((Button) principal.getScene().lookup("#botonConexion")).fire();
                return null;
            });
            esperar(() -> enFx(() -> ((Label) ventana("Sistema Escolar").getScene()
                    .lookup("#estadoConexion")).getText().equals("Conexión con MySQL establecida.")));

            try (Connection conexion = ConexionBD.getConexion();
                 var consulta = conexion.prepareStatement("SELECT COUNT(*) FROM grupos g JOIN profesores p ON p.id = g.profesor_id");
                 var resultado = consulta.executeQuery()) {
                resultado.next();
                comprobar(resultado.getInt(1) == 1, "El grupo de prueba debe conservar su relación con el profesor.");
            }
            System.out.println("Navegación principal, alumnos y conexión JDBC también verificados.");
        } finally {
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("MÓDULO DE PROFESORES VERIFICADO CON MYSQL.");
    }

    private static Stage ventana(String titulo) {
        return (Stage) Window.getWindows().stream()
                .filter(ventana -> ventana instanceof Stage && ((Stage) ventana).getTitle().equals(titulo))
                .findFirst().orElseThrow();
    }

    private static void buscar(String filtro) throws Exception {
        enFx(() -> {
            texto("campoBusqueda").setText(filtro);
            boton("botonBuscar").fire();
            return null;
        });
        esperarDisponible();
    }

    private static void llenar(String nombre, String apellidos, String correo, int departamentoId) {
        texto("campoNombre").setText(nombre);
        texto("campoApellidos").setText(apellidos);
        texto("campoCorreo").setText(correo);
        combo().setValue(combo().getItems().stream()
                .filter(item -> item.getId() == departamentoId).findFirst().orElseThrow());
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<Departamento> combo() {
        return (ComboBox<Departamento>) vista.lookup("#comboDepartamento");
    }

    @SuppressWarnings("unchecked")
    private static TableView<Profesor> tabla() {
        return (TableView<Profesor>) vista.lookup("#tablaProfesores");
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
        return tarea.get(30, java.util.concurrent.TimeUnit.SECONDS);
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }
}
