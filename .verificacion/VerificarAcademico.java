import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.util.ConexionBD;
import java.nio.file.*;
import java.sql.*;
import java.util.concurrent.*;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarAcademico {

    private static final CarreraDAOImpl carreras = new CarreraDAOImpl();
    private static final MateriaDAOImpl materias = new MateriaDAOImpl();
    private static final PlanEstudiosDAOImpl planes = new PlanEstudiosDAOImpl();
    private static TabPane pestanas;
    private static Parent vista;

    public static void main(String[] args) throws Exception {
        Departamento departamento = new DepartamentoDAOImpl().listar().get(0);
        Departamento otroDepartamento;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(
                     "INSERT INTO departamentos (nombre) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, "Ciencias Básicas");
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                claves.next();
                otroDepartamento = new Departamento(claves.getInt(1), "Ciencias Básicas");
            }
        }

        comprobar(carreras.listar().size() == 1 && materias.listar().size() == 1 && planes.listar().isEmpty(),
                "Los DAO deben leer los datos anteriores al módulo.");
        Carrera carrera = new Carrera(0, "Carrera O'Connor_%!", 8);
        carreras.guardar(carrera);
        comprobar(carrera.getId() > 0 && carreras.buscar("o'connor").size() == 1, "Debe crear y buscar carreras.");
        comprobar(carreras.buscar("%").size() == 1 && carreras.buscar("_").size() == 1, "La búsqueda debe ser literal.");
        esperarError(() -> carreras.guardar(new Carrera(0, carrera.getNombre(), 8)));
        Carrera carreraEditada = new Carrera(carrera.getId(), "Carrera DAO editada", 10);
        carreras.actualizar(carreraEditada);
        carreras.actualizar(carreraEditada);
        comprobar(carreras.buscar("DAO editada").get(0).getDuracionSemestres() == 10 && carreras.listar().size() == 2,
                "Editar una carrera debe conservar su ID y modificar la duración.");
        Carrera otraCarrera = new Carrera(0, "Otra carrera DAO", 9);
        carreras.guardar(otraCarrera);
        esperarError(() -> carreras.actualizar(new Carrera(Integer.MAX_VALUE, "No existe", 8)));

        Materia materia = new Materia(0, "Materia O'Connor_%!", 0, departamento);
        materias.guardar(materia);
        comprobar(materia.getId() > 0 && materias.buscar("o'connor").size() == 1, "Debe crear y buscar materias.");
        comprobar(materias.buscar("%").size() == 1 && materias.buscar("_").size() == 1, "La búsqueda debe ser literal.");
        Materia materiaEditada = new Materia(materia.getId(), "Materia DAO editada", 7, otroDepartamento);
        materias.actualizar(materiaEditada);
        materias.actualizar(materiaEditada);
        Materia leida = materias.buscar("DAO editada").get(0);
        comprobar(leida.getId() == materia.getId() && leida.getCreditos() == 7
                && leida.getDepartamento().getId() == otroDepartamento.getId(), "Debe editar todos los campos de materias.");
        comprobar(materias.buscar("Ciencias Básicas").size() == 1, "Debe buscar por departamento.");
        Materia otraMateria = new Materia(0, "Otra materia DAO", 5, departamento);
        materias.guardar(otraMateria);
        esperarError(() -> materias.guardar(new Materia(0, "Sin departamento", 5, new Departamento(-1, "No existe"))));
        esperarError(() -> materias.actualizar(new Materia(Integer.MAX_VALUE, "No existe", 5, departamento)));

        PlanEstudios original = new PlanEstudios(carreraEditada, materiaEditada, 1);
        planes.guardar(original);
        esperarError(() -> planes.guardar(original));
        comprobar(planes.listar().size() == 1, "Debe rechazar la asignación duplicada.");
        PlanEstudios cambiado = new PlanEstudios(otraCarrera, otraMateria, 2);
        planes.actualizar(original, cambiado);
        planes.actualizar(cambiado, cambiado);
        comprobar(planes.buscar("Otra carrera DAO").get(0).getSemestre() == 2
                && planes.buscar("Otra materia DAO").size() == 1
                && planes.buscar("Carrera DAO editada").isEmpty(), "Debe editar también la clave compuesta.");
        planes.guardar(original);
        esperarError(() -> planes.actualizar(original, cambiado));
        comprobar(planes.listar().size() == 2 && planes.buscar("Carrera DAO editada").get(0).getSemestre() == 1,
                "Un conflicto de clave compuesta debe conservar ambas asignaciones.");
        esperarError(() -> planes.guardar(new PlanEstudios(carreraEditada, otraMateria, 0)));
        esperarError(() -> planes.guardar(new PlanEstudios(new Carrera(-1, "No existe", 8), otraMateria, 1)));
        comprobar(planes.listar().size() == 2, "Las altas rechazadas no deben dejar datos parciales.");
        comprobar(carreras.buscar("' OR 1=1 --").isEmpty() && materias.buscar("' OR 1=1 --").isEmpty()
                && planes.buscar("' OR 1=1 --").isEmpty(), "Los tres DAO deben parametrizar búsquedas.");
        comprobar(new Carrera(10, "Compatible").getId() == 10, "Debe conservar el constructor anterior.");
        System.out.println("DAO verificados con MySQL: carreras, materias y plan de estudios, incluyendo claves compuestas y conflictos.");

        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                Stage principal = new Stage();
                new App().start(principal);
                ((Button) principal.getScene().lookup("#botonAcademico")).fire();
                ((Button) principal.getScene().lookup("#botonAcademico")).fire();
                comprobar(Window.getWindows().stream().filter(w -> w instanceof Stage
                        && ((Stage) w).getTitle().equals("Carreras y materias")).count() == 1, "Debe abrir una sola ventana.");
                pestanas = (TabPane) ventana("Carreras y materias").getScene().getRoot();
                vista = (Parent) pestanas.getSelectionModel().getSelectedItem().getContent();
                return null;
            });
            esperarDisponible();

            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("nombre"), "Debe validar el nombre de carrera.");
                texto("campoNombre").setText("Carrera UI");
                texto("campoDuracion").setText("ocho");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("número entero"), "Debe validar duración entera.");
                texto("campoDuracion").setText("0");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entre 1 y 255"), "Debe validar duración positiva.");
                texto("campoDuracion").setText("8");
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Carrera carreraUI = carreras.buscar("Carrera UI").get(0);
            comprobar(carreras.buscar("Carrera UI").size() == 1, "El alta visual no debe duplicarse.");
            enFx(() -> {
                seleccionarFila("tablaCarreras", item -> ((Carrera) item).getId() == carreraUI.getId());
                comprobar(texto("campoDuracion").getText().equals("8"), "Debe cargar la duración.");
                texto("campoNombre").setText("Carrera UI editada");
                texto("campoDuracion").setText("10");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(carreras.buscar("Carrera UI editada").get(0).getId() == carreraUI.getId()
                    && carreras.buscar("Carrera UI editada").get(0).getDuracionSemestres() == 10,
                    "La edición visual de carreras debe persistir.");
            buscar("UI editada");
            comprobar(enFx(() -> tabla("tablaCarreras").getItems().size()) == 1, "Debe buscar carreras desde la vista.");

            Path ruta = Path.of("target/classes/config.properties");
            String config = Files.readString(ruta);
            enFx(() -> {
                boton("botonNuevo").fire();
                texto("campoNombre").setText("Carrera recuperada");
                texto("campoDuracion").setText("8");
                return null;
            });
            Files.writeString(ruta, config.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> texto("campoNombre").getText()).equals("Carrera recuperada")
                    && enFx(() -> estado()).contains("No se pudo completar"), "Un fallo debe conservar el formulario.");
            Files.writeString(ruta, config);
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            Carrera recuperada = carreras.buscar("Carrera recuperada").get(0);
            comprobar(carreras.buscar("Carrera recuperada").size() == 1, "El reintento debe crear una sola carrera.");

            abrirPestana(1);
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("departamento"), "La materia debe exigir un departamento.");
                texto("campoNombre").setText("Materia UI");
                elegir("comboDepartamento", departamento.getId());
                texto("campoCreditos").setText("1.5");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("número entero"), "Debe validar créditos enteros.");
                texto("campoCreditos").setText("-1");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entre 0 y 255"), "Debe validar créditos.");
                texto("campoCreditos").setText("5");
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Materia materiaUI = materias.buscar("Materia UI").get(0);
            comprobar(materias.buscar("Materia UI").size() == 1, "La materia debe guardarse una sola vez.");
            enFx(() -> {
                seleccionarFila("tablaMaterias", item -> ((Materia) item).getId() == materiaUI.getId());
                comprobar(texto("campoCreditos").getText().equals("5"), "Debe cargar los créditos.");
                texto("campoNombre").setText("Materia UI editada");
                texto("campoCreditos").setText("6");
                elegir("comboDepartamento", otroDepartamento.getId());
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Materia materiaUIEditada = materias.buscar("Materia UI editada").get(0);
            comprobar(materiaUIEditada.getId() == materiaUI.getId() && materiaUIEditada.getCreditos() == 6
                    && materiaUIEditada.getDepartamento().getId() == otroDepartamento.getId(),
                    "La edición visual de materias debe persistir todos los campos.");
            buscar("UI editada");
            comprobar(enFx(() -> tabla("tablaMaterias").getItems().size()) == 1, "Debe buscar materias desde la vista.");

            abrirPestana(2);
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona"), "Debe validar la pareja de carrera y materia.");
                elegir("comboCarrera", carreraUI.getId());
                elegir("comboMateria", materiaUI.getId());
                texto("campoSemestre").setText("cero");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("número entero"), "Debe validar semestre entero.");
                texto("campoSemestre").setText("0");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entre 1 y 255"), "Debe validar semestre positivo.");
                texto("campoSemestre").setText("3");
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(planes.buscar("Carrera UI editada").size() == 1, "Debe crear la asignación desde la ventana.");
            enFx(() -> {
                elegir("comboCarrera", carreraUI.getId());
                elegir("comboMateria", materiaUI.getId());
                texto("campoSemestre").setText("4");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("registro con esos datos"), "Debe avisar del duplicado.");
            comprobar(planes.buscar("Carrera UI editada").get(0).getSemestre() == 3,
                    "El duplicado debe conservar la asignación original.");
            int materiaBase = materias.buscar("Bases de Datos").get(0).getId();
            enFx(() -> {
                seleccionarFila("tablaPlan", item -> ((PlanEstudios) item).getCarrera().getId() == carreraUI.getId());
                comprobar(texto("campoSemestre").getText().equals("3"), "Debe cargar el semestre en edición.");
                elegir("comboCarrera", recuperada.getId());
                elegir("comboMateria", materiaBase);
                texto("campoSemestre").setText("4");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            PlanEstudios planUI = planes.buscar("Carrera recuperada").get(0);
            comprobar(planUI.getMateria().getId() == materiaBase && planUI.getSemestre() == 4
                    && planes.buscar("Carrera UI editada").isEmpty(), "Debe editar toda la asignación desde la vista.");
            buscar("recuperada");
            comprobar(enFx(() -> tabla("tablaPlan").getItems().size()) == 1, "Debe buscar el plan desde la vista.");
            buscar("sin coincidencias");
            comprobar(enFx(() -> tabla("tablaPlan").getItems().isEmpty()), "Debe manejar búsquedas vacías de resultados.");
            buscar("");
            comprobar(enFx(() -> tabla("tablaPlan").getItems().size()) == planes.listar().size(),
                    "Una búsqueda sin filtro debe listar el plan completo.");
            System.out.println("JavaFX verificado: listado, búsqueda, alta y edición en las tres pestañas, catálogos recientes y reintentos.");

            for (String modulo : new String[]{"Alumnos", "Profesores"}) {
                Parent anterior = enFx(() -> {
                    ((Button) ventana("Sistema Escolar").getScene().lookup("#boton" + modulo)).fire();
                    return ventana(modulo).getScene().getRoot();
                });
                esperar(() -> enFx(() -> !anterior.lookup("#contenido").isDisabled()));
                comprobar(enFx(() -> ((TableView<?>) anterior.lookup("#tabla" + modulo)).getItems().size()) == 1,
                        "Debe conservar el módulo de " + modulo);
            }
            comprobar(new AlumnoDAOImpl().listar().get(0).getCarrera().getId() > 0,
                    "Debe conservar la lectura de carreras del DAO de alumnos.");
            System.out.println("Compatibilidad con alumnos y profesores verificada.");
        } finally {
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("CARRERAS, MATERIAS Y PLAN DE ESTUDIOS VERIFICADOS CON MYSQL.");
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

    private static void seleccionarFila(String id, Predicate<Object> filtro) {
        TableView<Object> tabla = tabla(id);
        tabla.getSelectionModel().select(tabla.getItems().stream().filter(filtro).findFirst().orElseThrow());
    }

    @SuppressWarnings("unchecked")
    private static void elegir(String id, int clave) {
        ComboBox<Object> combo = (ComboBox<Object>) vista.lookup("#" + id);
        for (Object item : combo.getItems()) {
            int valor;
            if (item instanceof Carrera carrera) {
                valor = carrera.getId();
            } else if (item instanceof Materia materia) {
                valor = materia.getId();
            } else {
                valor = ((Departamento) item).getId();
            }
            if (valor == clave) {
                combo.setValue(item);
                return;
            }
        }
        throw new AssertionError("Falta el catálogo " + id + " con ID " + clave);
    }

    private static Stage ventana(String titulo) {
        return (Stage) Window.getWindows().stream()
                .filter(w -> w instanceof Stage && ((Stage) w).getTitle().equals(titulo)).findFirst().orElseThrow();
    }

    private static TextField texto(String id) {
        return (TextField) vista.lookup("#" + id);
    }

    private static Button boton(String id) {
        return (Button) vista.lookup("#" + id);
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

    private static void esperarError(Consulta consulta) throws Exception {
        try {
            consulta.ejecutar();
        } catch (SQLException esperado) {
            return;
        }
        throw new AssertionError("MySQL debió rechazar la operación.");
    }

    private interface Consulta {
        void ejecutar() throws SQLException;
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }
}
