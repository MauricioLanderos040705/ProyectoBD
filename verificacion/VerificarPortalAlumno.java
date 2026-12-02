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
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarPortalAlumno {

    @FunctionalInterface
    private interface Accion { void ejecutar() throws Exception; }

    private static final AutenticacionService acceso = new AutenticacionService();
    private static final PortalAlumnoDAOImpl portal = new PortalAlumnoDAOImpl();
    private static final String CLAVE = "AlumnoPrueba2026!";
    private static Stage principal;

    public static void main(String[] args) throws Exception {
        comprobar(numero("SELECT COUNT(*) FROM alumnos") == 1
                && numero("SELECT COUNT(*) FROM plan_estudios") == 1
                && numero("SELECT COUNT(*) FROM information_schema.VIEWS WHERE TABLE_SCHEMA=DATABASE()") == 3,
                "Las vistas conservan los datos escolares.");
        permiso(() -> portal.obtenerDatos());
        acceso.crearPrimerAdministrador("AdministradorPrueba2026!");
        entrarComo("admin", "AdministradorPrueba2026!");
        permiso(() -> portal.obtenerDatos());
        preparar();
        for (int id = 1; id <= 4; id++) { acceso.crearCuentaAlumno(id, CLAVE); }
        comprobar(new ReporteDAOImpl().obtenerBoleta(1, 1).size() == 3,
                "El administrador conserva la boleta completa, incluso una inscripción fuera del plan.");

        verificarAlumno1();
        entrarComo("2", CLAVE);
        PortalAlumno segundo = portal.obtenerDatos();
        comprobar(idsCargadas(segundo).equals(Set.of(2)), "Misma carrera, inscripciones propias.");
        MateriaCargada notaSegundo = segundo.getCargadas().get(0);
        importe(notaSegundo.getCalificaciones().getPromedio(), "90");
        comprobar(notaSegundo.getCalificaciones().getEstado().equals("Reprobada"), "Cuarto parcial de 60.");
        entrarComo("3", CLAVE);
        PortalAlumno tercero = portal.obtenerDatos();
        comprobar(idsMaterias(tercero).equals(Set.of(2, 3))
                && idsGrupos(tercero).equals(Set.of(2, 3, 4))
                && idsProfesores(tercero).equals(Set.of(1, 2, 3))
                && tercero.getHorarios().size() == 2 && idsCargadas(tercero).equals(Set.of(3, 5)),
                "Oferta y calificaciones de otra carrera.");
        MateriaCargada cero = cargada(tercero, 3);
        importe(cero.getCalificaciones().getParcial1(), "0");
        comprobar(cero.getCalificaciones().getEstado().equals("Pendiente")
                && cargada(tercero, 5).getCalificaciones().getParcial1() == null,
                "Una materia compartida no comparte las calificaciones de sus alumnos.");

        ejecutar("UPDATE alumnos SET carrera_id=1 WHERE id=3");
        PortalAlumno cambio = portal.obtenerDatos();
        comprobar(cambio.getAlumno().getCarrera().getId() == 1 && idsMaterias(cambio).equals(Set.of(1, 3, 4))
                && idsCargadas(cambio).equals(Set.of(5)), "La carrera se consulta en MySQL en cada actualización.");
        ejecutar("UPDATE alumnos SET carrera_id=2 WHERE id=3");
        entrarComo("4", CLAVE);
        vacio(portal.obtenerDatos());
        ejecutar("DELETE FROM usuarios WHERE alumno_id=4");
        permiso(() -> portal.obtenerDatos());
        entrarComo("admin", "AdministradorPrueba2026!");
        acceso.crearCuentaAlumno(4, CLAVE);

        verificarAlumno1();
        ejecutar("DROP VIEW v_materias_carrera");
        try {
            portal.obtenerDatos();
            throw new AssertionError("Una vista faltante debe informarse.");
        } catch (IllegalArgumentException e) {
            comprobar(e.getMessage().contains("vistas_alumno.sql"), "Instrucción para actualizar vistas.");
        }
        restaurarVistas();
        comprobar(portal.obtenerDatos().getMaterias().size() == 3, "Se puede reintentar después de crear las vistas.");
        permiso(() -> new AlumnoDAOImpl().listar());
        permiso(() -> new UsuarioDAOImpl().eliminar(1));
        System.out.println("DAO verificado: carrera, cuenta vigente, materias compartidas, identidad, periodos y calificaciones propias.");

        verificarPantalla();
        System.out.println("PORTAL DEL ALUMNO VERIFICADO CON MYSQL.");
    }

    private static void preparar() throws Exception {
        ejecutar("INSERT INTO carreras VALUES (2,'Administración',8),(3,'Carrera sin plan',8)");
        ejecutar("INSERT INTO departamentos VALUES (2,'Departamento compartido')");
        ejecutar("INSERT INTO periodos VALUES (2,'2027-1','2027-01-01','2027-06-30')");
        ejecutar("""
                INSERT INTO alumnos VALUES
                (2,'Carlos','Segundo','2005-01-01','segundo@example.com',1),
                (3,'Elena','Tercera','2005-01-01','tercera@example.com',2),
                (4,'Alumno','Sin plan','2005-01-01','sinplan@example.com',3)
                """);
        ejecutar("""
                INSERT INTO profesores VALUES
                (2,'Profesor','Compartido','compartido@example.com',2),
                (3,'Profesor','Exclusivo','exclusivo@example.com',1)
                """);
        ejecutar("""
                INSERT INTO materias VALUES
                (2,'Finanzas exclusivas',5,1),(3,'Materia compartida',4,2),(4,'Materia sin grupo',4,1)
                """);
        ejecutar("INSERT INTO plan_estudios VALUES (2,2,1),(1,3,2),(2,3,2),(1,4,3)");
        ejecutar("""
                INSERT INTO grupos VALUES
                (2,2,3,1,1,20),(3,3,1,1,1,20),(4,3,2,1,1,20),(5,1,1,2,1,20)
                """);
        ejecutar("""
                INSERT INTO horarios VALUES
                (1,1,1,'08:00','09:00'),(2,1,3,'08:00','09:00'),
                (3,2,2,'10:00','11:00'),(4,3,4,'11:00','12:00'),(5,5,5,'09:00','10:00')
                """);
        ejecutar("""
                INSERT INTO inscripciones VALUES
                (2,2,1,'2026-08-18'),(3,3,2,'2026-08-18'),(4,1,3,'2026-08-18'),
                (5,3,3,'2026-08-18'),(6,1,5,'2027-01-02'),(7,1,2,'2026-08-18')
                """);
        ejecutar("""
                INSERT INTO calificaciones (inscripcion_id,parcial,nota) VALUES
                (1,1,70),(1,2,70),(1,3,70),(1,4,70),
                (2,1,100),(2,2,100),(2,3,100),(2,4,60),(3,1,0),
                (4,1,69.99),(4,2,100),(4,3,100),(4,4,100),
                (7,1,100),(7,2,100),(7,3,100),(7,4,100)
                """);
    }

    private static void verificarAlumno1() throws Exception {
        entrarComo("1", CLAVE);
        int notasAntes = numero("SELECT COUNT(*) FROM calificaciones");
        PortalAlumno datos = portal.obtenerDatos();
        comprobar(datos.getAlumno().getId() == 1 && datos.getAlumno().getCarrera().getId() == 1, "Perfil propio.");
        comprobar(idsMaterias(datos).equals(Set.of(1, 3, 4)), "Plan completo, incluyendo una materia sin grupo.");
        comprobar(idsProfesores(datos).equals(Set.of(1, 2)), "Profesores sin duplicados y según sus grupos.");
        comprobar(idsGrupos(datos).equals(Set.of(1, 3, 4, 5)), "Grupos de la carrera en ambos periodos.");
        comprobar(datos.getHorarios().size() == 4 && datos.getHorarios().stream()
                .allMatch(h -> Set.of(1, 3, 5).contains(h.getGrupo().getId())), "Horarios propios de la carrera.");
        comprobar(datos.getHorarios().stream().anyMatch(h -> h.getDia() == 1
                && h.getHoraInicio().equals(java.time.LocalTime.of(8, 0))), "Día y hora correctos.");
        comprobar(idsCargadas(datos).equals(Set.of(1, 4, 6)), "Solo inscripciones propias dentro del plan actual.");
        comprobar(cargada(datos, 1).getCalificaciones().getEstado().equals("Aprobada")
                && cargada(datos, 4).getCalificaciones().getEstado().equals("Reprobada")
                && cargada(datos, 6).getCalificaciones().getEstado().equals("Pendiente"),
                "Estados de aprobación y parciales faltantes.");
        importe(cargada(datos, 1).getCalificaciones().getPromedio(), "70");
        comprobar(cargada(datos, 6).getCalificaciones().getParcial1() == null
                && cargada(datos, 6).getCalificaciones().getPromedio() == null, "No se inventan ceros.");
        comprobar(numero("SELECT COUNT(*) FROM calificaciones") == notasAntes, "Consultar no modifica calificaciones.");
    }

    private static void verificarPantalla() throws Exception {
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> { principal = new Stage(); new App().start(principal); return null; });
            esperarLogin();
            entrarEnPantalla("1");
            esperarPortal();
            verificarPestanas(new int[]{3, 2, 4, 4, 3, 3});
            enFx(() -> {
                pestaña(5);
                comprobar(raiz().lookup("#botonGuardar") == null && raiz().lookup("#botonEliminar") == null
                        && raiz().lookup("#comboAlumno") == null, "Portal de consulta sin selector de otro alumno.");
                TableView<MateriaCargada> tabla = (TableView<MateriaCargada>) raiz().lookup("#tablaCalificaciones");
                int fila = indiceInscripcion(tabla, 1);
                comprobar(tabla.getColumns().get(8).getCellData(fila).equals("Aprobada"), "Estado mostrado en tabla.");
                return null;
            });
            ejecutar("UPDATE calificaciones SET nota=60 WHERE inscripcion_id=1 AND parcial=4");
            actualizarPantalla();
            enFx(() -> {
                TableView<MateriaCargada> tabla = (TableView<MateriaCargada>) raiz().lookup("#tablaCalificaciones");
                comprobar(tabla.getColumns().get(8).getCellData(indiceInscripcion(tabla, 1)).equals("Reprobada"),
                        "Actualizar refleja la edición de una nota.");
                return null;
            });

            Path ruta = Path.of("target/classes/config.properties");
            String configuracion = Files.readString(ruta);
            try {
                Files.writeString(ruta, configuracion.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
                enFx(() -> { boton("botonActualizar").fire(); return null; });
                esperar(() -> enFx(() -> !raiz().lookup("#contenido").isDisabled()
                        && texto("estado").contains("No se pudo completar")));
                enFx(() -> {
                    comprobar(((TableView<?>) raiz().lookup("#tablaCalificaciones")).getItems().isEmpty()
                            && !boton("botonCerrarSesion").isDisabled(), "El error limpia datos y permite cerrar sesión.");
                    return null;
                });
            } finally {
                Files.writeString(ruta, configuracion);
            }
            actualizarPantalla();

            // Cierra la sesión mientras hay una consulta pendiente y entra con otro alumno.
            enFx(() -> { boton("botonActualizar").fire(); boton("botonCerrarSesion").fire(); return null; });
            esperarLogin();
            entrarEnPantalla("2");
            esperarPortal();
            verificarPestanas(new int[]{3, 2, 4, 4, 1, 1});
            enFx(() -> {
                pestaña(5);
                MateriaCargada propia = (MateriaCargada) ((TableView<?>) raiz().lookup("#tablaCalificaciones")).getItems().get(0);
                comprobar(propia.getInscripcion().getAlumno().getId() == 2
                        && propia.getInscripcion().getId() == 2, "La sesión anterior no repuebla las tablas.");
                return null;
            });
            salir();
            entrarEnPantalla("3");
            esperarPortal();
            verificarPestanas(new int[]{2, 3, 3, 2, 2, 2});
            comprobar(enFx(() -> texto("carrera").equals("Carrera: Administración")), "Cabecera de otra carrera.");
            salir();
            entrarEnPantalla("4");
            esperarPortal();
            verificarPestanas(new int[]{0, 0, 0, 0, 0, 0});
            comprobar(enFx(() -> texto("carrera").equals("Carrera: Carrera sin plan")), "Portal vacío válido.");
            System.out.println("JavaFX verificado: seis pestañas, filtros por sesión, actualización, error, reintento y cambio de alumno.");
        } finally {
            Sesion.cerrar();
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) { ventana.hide(); }
                return null;
            });
            Platform.exit();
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

    private static int indiceInscripcion(TableView<MateriaCargada> tabla, int id) {
        for (int i = 0; i < tabla.getItems().size(); i++) {
            if (tabla.getItems().get(i).getInscripcion().getId() == id) { return i; }
        }
        throw new AssertionError("No se encontró la inscripción " + id);
    }

    private static void pestaña(int indice) {
        TabPane pestanas = (TabPane) raiz().lookup("#pestanasPortal");
        comprobar(pestanas.getTabs().size() == 6, "Seis pestañas.");
        pestanas.getSelectionModel().select(indice);
        raiz().applyCss();
        raiz().layout();
    }

    private static void entrarComo(String usuario, String clave) throws Exception { Sesion.iniciar(acceso.autenticar(usuario, clave)); }

    private static void entrarEnPantalla(String usuario) throws Exception {
        enFx(() -> {
            ((TextField) raiz().lookup("#campoUsuario")).setText(usuario);
            ((PasswordField) raiz().lookup("#campoClave")).setText(CLAVE);
            boton("botonIngresar").fire();
            return null;
        });
    }

    private static void actualizarPantalla() throws Exception {
        enFx(() -> { boton("botonActualizar").fire(); return null; });
        esperarPortal();
    }

    private static void salir() throws Exception {
        enFx(() -> { boton("botonCerrarSesion").fire(); return null; });
        esperarLogin();
    }

    private static void esperarLogin() throws Exception {
        esperar(() -> enFx(() -> raiz().lookup("#campoUsuario") != null
                && !raiz().lookup("#contenido").isDisabled() && !boton("botonIngresar").isDisabled()));
    }

    private static void esperarPortal() throws Exception {
        esperar(() -> enFx(() -> raiz().lookup("#pestanasPortal") != null
                && !raiz().lookup("#contenido").isDisabled() && texto("estado").startsWith("Información actualizada.")));
    }

    private static void vacio(PortalAlumno datos) {
        comprobar(datos.getMaterias().isEmpty() && datos.getProfesores().isEmpty() && datos.getGrupos().isEmpty()
                && datos.getHorarios().isEmpty() && datos.getCargadas().isEmpty(), "Carrera sin plan e inscripciones.");
    }

    private static Set<Integer> idsMaterias(PortalAlumno datos) {
        return datos.getMaterias().stream().map(m -> m.getMateria().getId()).collect(Collectors.toSet());
    }

    private static Set<Integer> idsGrupos(PortalAlumno datos) {
        return datos.getGrupos().stream().map(Grupo::getId).collect(Collectors.toSet());
    }

    private static Set<Integer> idsProfesores(PortalAlumno datos) {
        return datos.getProfesores().stream().map(Profesor::getId).collect(Collectors.toSet());
    }

    private static Set<Integer> idsCargadas(PortalAlumno datos) {
        return datos.getCargadas().stream().map(m -> m.getInscripcion().getId()).collect(Collectors.toSet());
    }

    private static MateriaCargada cargada(PortalAlumno datos, int id) {
        return datos.getCargadas().stream().filter(m -> m.getInscripcion().getId() == id).findFirst().orElseThrow();
    }

    private static void restaurarVistas() throws Exception {
        try (Connection c = ConexionBD.getConexion(); Statement s = c.createStatement()) {
            for (String sentencia : Files.readString(Path.of("sql/vistas_alumno.sql")).split(";")) {
                if (!sentencia.isBlank()) { s.execute(sentencia); }
            }
        }
    }

    private static int numero(String sql) throws Exception {
        try (Connection c = ConexionBD.getConexion(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getInt(1);
        }
    }

    private static void ejecutar(String sql) throws Exception {
        try (Connection c = ConexionBD.getConexion(); Statement s = c.createStatement()) { s.executeUpdate(sql); }
    }

    private static void permiso(Accion accion) throws Exception {
        try { accion.ejecutar(); throw new AssertionError("La operación debe requerir el rol o la cuenta apropiados."); }
        catch (SecurityException esperado) { }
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
