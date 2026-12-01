import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.util.ConexionBD;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.concurrent.*;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarGrupos {

    private static final GrupoDAOImpl grupos = new GrupoDAOImpl();
    private static final HorarioDAOImpl horarios = new HorarioDAOImpl();
    private static TabPane pestanas;
    private static Parent vista;

    public static void main(String[] args) throws Exception {
        Grupo base = grupos.listar().get(0);
        Materia materia = new Materia(0, "Programación_%!", 5, base.getMateria().getDepartamento());
        new MateriaDAOImpl().guardar(materia);
        Profesor profesor = new Profesor(0, "Ana", "O'Connor", "ana@example.com", base.getProfesor().getDepartamento());
        new ProfesorDAOImpl().guardar(profesor);
        try (Connection conexion = ConexionBD.getConexion(); Statement consulta = conexion.createStatement()) {
            consulta.executeUpdate("INSERT INTO periodos (nombre, inicio, fin) VALUES ('2027-1', '2027-01-01', '2027-06-30')");
            consulta.executeUpdate("INSERT INTO aulas (edificio, numero, capacidad) VALUES ('B', '202', 20)");
        }
        Periodo periodo = new PeriodoDAOImpl().listar().stream().filter(p -> p.getNombre().equals("2027-1")).findFirst().orElseThrow();
        Aula aula = new AulaDAOImpl().listar().stream().filter(a -> a.getEdificio().equals("B")).findFirst().orElseThrow();
        comprobar(base.getPeriodo().getInicio().equals(LocalDate.of(2026, 8, 17)), "Debe recuperar las fechas del periodo.");
        comprobar(base.getAula().getCapacidad() == 30, "Debe recuperar la capacidad del aula.");

        Grupo grupo = new Grupo(0, base.getMateria(), base.getProfesor(), base.getPeriodo(), base.getAula(), 10);
        grupos.guardar(grupo);
        comprobar(grupo.getId() > 0 && grupos.listar().size() == 2, "Debe dar de alta el grupo con ID.");
        Grupo editado = new Grupo(grupo.getId(), materia, profesor, periodo, aula, 15);
        grupos.actualizar(editado);
        grupos.actualizar(editado);
        Grupo leido = grupo(grupo.getId());
        comprobar(leido.getMateria().getId() == materia.getId() && leido.getProfesor().getId() == profesor.getId()
                && leido.getPeriodo().getId() == periodo.getId() && leido.getAula().getId() == aula.getId()
                && leido.getCupo() == 15 && grupos.listar().size() == 2, "Debe editar todos los campos conservando el ID.");
        comprobar(grupos.buscar("O'Connor").size() == 1 && grupos.buscar("2027-1").size() == 1
                && grupos.buscar("B-202").size() == 1, "Debe buscar por profesor, periodo y aula.");
        comprobar(grupos.buscar("%").size() == 1 && grupos.buscar("_").size() == 1
                && grupos.buscar("' OR 1=1 --").isEmpty(), "Debe buscar caracteres literales y parametrizar consultas.");
        comprobar(grupos.buscar(null).size() == 2 && grupos.buscar(" " + grupo.getId() + " ").stream()
                .anyMatch(g -> g.getId() == grupo.getId()), "Debe listar sin filtro y buscar por ID.");

        esperarError(() -> grupos.guardar(new Grupo(0, materia, profesor, periodo,
                new Aula(aula.getId(), "B", "202", 1000), 21)));
        esperarError(() -> grupos.guardar(new Grupo(0, materia, profesor, periodo, aula, 0)));
        Grupo sinMateria = new Grupo(0, new Materia(-1, "No existe", 5, materia.getDepartamento()),
                profesor, periodo, aula, 10);
        esperarError(() -> grupos.guardar(sinMateria));
        comprobar(sinMateria.getId() == 0 && grupos.listar().size() == 2, "Un alta rechazada debe hacer rollback.");
        esperarError(() -> grupos.actualizar(new Grupo(grupo.getId(), sinMateria.getMateria(), profesor, periodo, aula, 12)));
        comprobar(grupo(grupo.getId()).getCupo() == 15
                && grupo(grupo.getId()).getMateria().getId() == materia.getId(), "Una edición rechazada debe conservar el grupo.");
        esperarError(() -> grupos.actualizar(new Grupo(Integer.MAX_VALUE, materia, profesor, periodo, aula, 10)));

        try (Connection conexion = ConexionBD.getConexion()) {
            inscribirAlumno(conexion, base.getId(), "Segundo");
        }
        esperarError(() -> grupos.actualizar(new Grupo(base.getId(), base.getMateria(), base.getProfesor(),
                base.getPeriodo(), base.getAula(), 1)));
        comprobar(grupo(base.getId()).getCupo() == base.getCupo(), "No debe reducir el cupo por debajo de inscritos.");

        // Simula una inscripción que mantiene bloqueado el grupo mientras se confirma.
        ExecutorService ejecutor = Executors.newSingleThreadExecutor();
        try (Connection conexion = ConexionBD.getConexion()) {
            conexion.setAutoCommit(false);
            try (PreparedStatement bloqueo = conexion.prepareStatement("SELECT id FROM grupos WHERE id = ? FOR UPDATE")) {
                bloqueo.setInt(1, base.getId());
                try (ResultSet resultado = bloqueo.executeQuery()) {
                    comprobar(resultado.next(), "Debe bloquear el grupo.");
                }
            }
            inscribirAlumno(conexion, base.getId(), "Tercero");
            Future<?> cambio = ejecutor.submit(() -> {
                try {
                    grupos.actualizar(new Grupo(base.getId(), base.getMateria(), base.getProfesor(),
                            base.getPeriodo(), base.getAula(), 2));
                    throw new AssertionError("Debe comprobar los inscritos después de esperar el bloqueo.");
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                } catch (IllegalArgumentException esperado) {
                    comprobar(esperado.getMessage().contains("inscritos"), "Debe informar el cupo insuficiente.");
                }
            });
            Thread.sleep(150);
            comprobar(!cambio.isDone(), "La edición debe esperar el bloqueo del grupo.");
            conexion.commit();
            cambio.get(20, TimeUnit.SECONDS);
        } finally {
            ejecutor.shutdownNow();
        }
        comprobar(grupo(base.getId()).getCupo() == base.getCupo(), "La validación concurrente debe conservar el cupo.");

        Horario horario = new Horario(0, leido, 1, LocalTime.of(8, 0, 15), LocalTime.of(9, 0, 30));
        horarios.guardar(horario);
        Horario otro = new Horario(0, leido, 3, LocalTime.of(8, 0, 15), LocalTime.of(9, 0, 30));
        horarios.guardar(otro);
        comprobar(horario.getId() > 0 && horarios.listar().size() == 2, "Debe admitir varios bloques por grupo.");
        esperarError(() -> horarios.guardar(new Horario(0, leido, 1, horario.getHoraInicio(), horario.getHoraFin())));
        esperarError(() -> horarios.actualizar(new Horario(otro.getId(), leido, 1, horario.getHoraInicio(), horario.getHoraFin())));
        comprobar(horario(otro.getId()).getDia() == 3, "El conflicto de horario debe conservar el bloque anterior.");
        Horario horarioEditado = new Horario(horario.getId(), base, 7, LocalTime.of(12, 30, 15), LocalTime.of(13, 45, 30));
        horarios.actualizar(horarioEditado);
        horarios.actualizar(horarioEditado);
        Horario recuperado = horario(horario.getId());
        comprobar(recuperado.getGrupo().getId() == base.getId() && recuperado.getDia() == 7
                && recuperado.getHoraInicio().equals(LocalTime.of(12, 30, 15))
                && recuperado.getHoraFin().equals(LocalTime.of(13, 45, 30))
                && recuperado.getNombreDia().equals("domingo"), "Debe editar todos los datos y conservar segundos.");
        esperarError(() -> horarios.guardar(new Horario(0, base, 0, LocalTime.of(8, 0), LocalTime.of(9, 0))));
        esperarError(() -> horarios.guardar(new Horario(0, base, 1, LocalTime.of(9, 0), LocalTime.of(8, 0))));
        esperarError(() -> horarios.guardar(new Horario(0, base, 1, LocalTime.of(9, 0), LocalTime.of(9, 0))));
        esperarError(() -> horarios.guardar(new Horario(0, base, 1, LocalTime.of(8, 0, 0, 1), LocalTime.of(9, 0))));
        esperarError(() -> horarios.actualizar(new Horario(Integer.MAX_VALUE, base, 1, LocalTime.of(8, 0), LocalTime.of(9, 0))));
        comprobar(horarios.listar().size() == 2 && horarios.buscar("' OR 1=1 --").isEmpty()
                && horarios.buscar("%").size() == 1, "Debe rechazar horarios inválidos y buscar de forma literal.");
        System.out.println("DAO verificados en MySQL: grupos, horarios, rollback, capacidad del aula y cupo con inscripciones concurrentes.");

        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                Stage principal = new Stage();
                new App().start(principal);
                ((Button) principal.getScene().lookup("#botonGruposHorarios")).fire();
                ((Button) principal.getScene().lookup("#botonGruposHorarios")).fire();
                comprobar(Window.getWindows().stream().filter(w -> w instanceof Stage
                        && ((Stage) w).getTitle().equals("Grupos y horarios")).count() == 1, "Debe abrir una sola ventana.");
                pestanas = (TabPane) ventana("Grupos y horarios").getScene().getRoot();
                vista = (Parent) pestanas.getSelectionModel().getSelectedItem().getContent();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> tabla("tablaGrupos").getItems().size()) == grupos.listar().size(), "Debe listar grupos.");
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona"), "Debe exigir los cuatro catálogos.");
                llenarGrupo(base, "diez");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("número entero"), "Debe validar cupo entero.");
                texto("campoCupo").setText("0");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entre 1 y 65535"), "Debe validar cupo positivo.");
                texto("campoCupo").setText("31");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("capacidad"), "Debe validar capacidad del aula.");
                texto("campoCupo").setText("10");
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(grupos.listar().size() == 3, "La interfaz debe crear un solo grupo.");
            Grupo grupoUI = grupos.listar().stream().filter(g -> g.getId() != base.getId() && g.getId() != grupo.getId())
                    .findFirst().orElseThrow();
            enFx(() -> {
                seleccionarFila("tablaGrupos", item -> ((Grupo) item).getId() == grupoUI.getId());
                comprobar(texto("campoCupo").getText().equals("10"), "Debe cargar los datos del grupo.");
                llenarGrupo(editado, "12");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Grupo grupoUIEditado = grupo(grupoUI.getId());
            comprobar(grupoUIEditado.getMateria().getId() == materia.getId()
                    && grupoUIEditado.getProfesor().getId() == profesor.getId()
                    && grupoUIEditado.getPeriodo().getId() == periodo.getId()
                    && grupoUIEditado.getAula().getId() == aula.getId()
                    && grupoUIEditado.getCupo() == 12 && grupos.listar().size() == 3, "Debe editar todos los campos del grupo.");

            enFx(() -> {
                seleccionarFila("tablaGrupos", item -> ((Grupo) item).getId() == base.getId());
                texto("campoCupo").setText("1");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("inscritos") && grupo(base.getId()).getCupo() == base.getCupo(),
                    "Debe mostrar la validación transaccional y conservar el grupo.");
            buscar("O'Connor");
            comprobar(enFx(() -> tabla("tablaGrupos").getItems().size()) == 2, "Debe buscar grupos desde el formulario.");
            buscar("sin resultados");
            comprobar(enFx(() -> tabla("tablaGrupos").getItems().isEmpty()), "Debe manejar resultados vacíos.");
            buscar("");

            abrirPestana(1);
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona"), "Debe validar grupo y día.");
                elegir("comboGrupo", grupoUI.getId());
                combo("comboDia").getSelectionModel().select(0);
                texto("campoInicio").setText("25:00");
                texto("campoFin").setText("10:00");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("formato"), "Debe validar el formato de horas.");
                texto("campoInicio").setText("10:00");
                texto("campoFin").setText("09:00");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("posterior"), "Debe validar el orden de horas.");
                texto("campoInicio").setText("08:00:15");
                texto("campoFin").setText("09:30:45");
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(horarios.listar().size() == 3, "La interfaz debe crear un solo bloque.");
            Horario horarioUI = horarios.listar().stream().filter(h -> h.getId() != horario.getId() && h.getId() != otro.getId())
                    .findFirst().orElseThrow();
            enFx(() -> {
                seleccionarFila("tablaHorarios", item -> ((Horario) item).getId() == horarioUI.getId());
                comprobar(texto("campoInicio").getText().equals("08:00:15"), "Debe conservar segundos al editar.");
                elegir("comboGrupo", base.getId());
                combo("comboDia").getSelectionModel().select(1);
                texto("campoInicio").setText("10:15:20");
                texto("campoFin").setText("11:15:30");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Horario horarioUIEditado = horario(horarioUI.getId());
            comprobar(horarioUIEditado.getGrupo().getId() == base.getId() && horarioUIEditado.getDia() == 2
                    && horarioUIEditado.getHoraInicio().equals(LocalTime.of(10, 15, 20))
                    && horarioUIEditado.getHoraFin().equals(LocalTime.of(11, 15, 30))
                    && horarios.listar().size() == 3, "La edición visual debe persistir todos los campos.");
            enFx(() -> {
                elegir("comboGrupo", base.getId());
                combo("comboDia").getSelectionModel().select(1);
                texto("campoInicio").setText("10:15:20");
                texto("campoFin").setText("11:30");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("registro con esos datos")
                    && horarios.listar().size() == 3, "Debe rechazar el bloque duplicado.");

            Path ruta = Path.of("target/classes/config.properties");
            String config = Files.readString(ruta);
            enFx(() -> {
                boton("botonNuevo").fire();
                comprobar(texto("campoInicio").getText().isBlank() && combo("comboGrupo").getValue() == null,
                        "Nuevo debe limpiar el formulario.");
                elegir("comboGrupo", grupoUI.getId());
                combo("comboDia").getSelectionModel().select(4);
                texto("campoInicio").setText("14:00");
                texto("campoFin").setText("15:00");
                return null;
            });
            Files.writeString(ruta, config.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> texto("campoInicio").getText()).equals("14:00")
                    && enFx(() -> estado()).contains("No se pudo completar"), "El error debe conservar el formulario.");
            Files.writeString(ruta, config);
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(horarios.listar().size() == 4, "Debe permitir reintentar sin duplicados.");
            buscar(String.valueOf(base.getId()));
            comprobar(enFx(() -> tabla("tablaHorarios").getItems().stream()
                    .allMatch(h -> ((Horario) h).getGrupo().getId() == base.getId())), "Debe buscar por grupo.");
            buscar("Programación");
            comprobar(enFx(() -> tabla("tablaHorarios").getItems().size()) == 2, "Debe buscar horarios por materia.");
            buscar("");
            comprobar(enFx(() -> tabla("tablaHorarios").getItems().size()) == 4, "Debe mostrar todos los horarios.");
            System.out.println("JavaFX verificado: listado, búsqueda, alta y edición de grupos y horarios, validaciones y reintentos.");

            for (String modulo : new String[]{"Alumnos", "Profesores"}) {
                Parent anterior = enFx(() -> {
                    ((Button) ventana("Sistema Escolar").getScene().lookup("#boton" + modulo)).fire();
                    return ventana(modulo).getScene().getRoot();
                });
                esperar(() -> enFx(() -> !anterior.lookup("#contenido").isDisabled()));
                comprobar(enFx(() -> ((TableView<?>) anterior.lookup("#tabla" + modulo)).getItems().size()) > 0,
                        "Debe conservar el módulo de " + modulo);
            }
            TabPane academico = enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonAcademico")).fire();
                return (TabPane) ventana("Carreras y materias").getScene().getRoot();
            });
            Parent carreras = enFx(() -> (Parent) academico.getTabs().get(0).getContent());
            esperar(() -> enFx(() -> !carreras.lookup("#contenido").isDisabled()));
            comprobar(enFx(() -> ((TableView<?>) carreras.lookup("#tablaCarreras")).getItems().size()) > 0,
                    "Debe conservar el módulo académico.");
            System.out.println("Compatibilidad con alumnos, profesores y el módulo académico verificada.");
        } finally {
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("GRUPOS Y HORARIOS VERIFICADOS CON MYSQL.");
    }

    private static void inscribirAlumno(Connection conexion, int grupoId, String nombre) throws SQLException {
        int alumnoId;
        try (PreparedStatement consulta = conexion.prepareStatement(
                "INSERT INTO alumnos (nombre, apellidos, fecha_nacimiento, correo, carrera_id) "
                + "SELECT ?, 'Prueba', '2005-01-01', ?, carrera_id FROM alumnos ORDER BY id LIMIT 1",
                Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, nombre);
            consulta.setString(2, nombre.toLowerCase() + "@example.com");
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                claves.next();
                alumnoId = claves.getInt(1);
            }
        }
        try (PreparedStatement consulta = conexion.prepareStatement(
                "INSERT INTO inscripciones (alumno_id, grupo_id, fecha) VALUES (?, ?, '2026-08-18')")) {
            consulta.setInt(1, alumnoId);
            consulta.setInt(2, grupoId);
            consulta.executeUpdate();
        }
    }

    private static Grupo grupo(int id) throws SQLException {
        return grupos.listar().stream().filter(g -> g.getId() == id).findFirst().orElseThrow();
    }

    private static Horario horario(int id) throws SQLException {
        return horarios.listar().stream().filter(h -> h.getId() == id).findFirst().orElseThrow();
    }

    private static void llenarGrupo(Grupo grupo, String cupo) {
        elegir("comboMateria", grupo.getMateria().getId());
        elegir("comboProfesor", grupo.getProfesor().getId());
        elegir("comboPeriodo", grupo.getPeriodo().getId());
        elegir("comboAula", grupo.getAula().getId());
        texto("campoCupo").setText(cupo);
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
    private static ComboBox<Object> combo(String id) {
        return (ComboBox<Object>) vista.lookup("#" + id);
    }

    private static void elegir(String id, int clave) {
        ComboBox<Object> combo = combo(id);
        for (Object item : combo.getItems()) {
            int valor;
            if (item instanceof Materia materia) {
                valor = materia.getId();
            } else if (item instanceof Profesor profesor) {
                valor = profesor.getId();
            } else if (item instanceof Periodo periodo) {
                valor = periodo.getId();
            } else if (item instanceof Aula aula) {
                valor = aula.getId();
            } else {
                valor = ((Grupo) item).getId();
            }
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
        } catch (SQLException | IllegalArgumentException esperado) {
            return;
        }
        throw new AssertionError("Se debió rechazar la operación.");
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
