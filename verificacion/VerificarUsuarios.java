import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.service.AutenticacionService;
import com.escuela.util.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarUsuarios {

    private static final AutenticacionService acceso = new AutenticacionService();
    private static final UsuarioDAOImpl usuarios = new UsuarioDAOImpl();
    private static final String CLAVE_ADMIN = "AdministradorPrueba2026!";
    private static final String CLAVE_ALUMNO = "AlumnoPrueba2026!";
    private static final String CLAVE_NUEVA = "AlumnoNueva2026!";
    private static Stage principal;
    private static Parent modulo;

    @FunctionalInterface
    private interface Accion {
        void ejecutar() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        comprobar(contar("alumnos") == 1 && contar("usuarios") == 0, "La actualización conserva los datos escolares.");
        String hash = Claves.generarHash(CLAVE_ALUMNO);
        comprobar(!hash.equals(Claves.generarHash(CLAVE_ALUMNO)) && Claves.verificar(CLAVE_ALUMNO, hash)
                && !Claves.verificar("incorrecta", hash) && !Claves.verificar(CLAVE_ALUMNO, "malformado"),
                "Hash con sal única y verificación de contraseña.");
        rechazar(() -> acceso.crearPrimerAdministrador("123"), "entre 8 y 128");
        verificarPermisos();
        verificarCreacionSimultanea();
        try (Connection conexion = ConexionBD.getConexion(); Statement sql = conexion.createStatement()) {
            sql.executeUpdate("DELETE FROM usuarios");
            sql.executeUpdate("INSERT INTO alumnos VALUES (2, 'Alumno', 'Segundo', '2005-01-01', 'segundo@example.com', 1)");
        }

        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                principal = new Stage();
                new App().start(principal);
                return null;
            });
            esperar(() -> enFx(() -> texto(raiz(), "titulo").equals("Crear administrador") && disponible(raiz())));
            enFx(() -> {
                campo(raiz(), "campoClave").setText(CLAVE_ADMIN);
                campo(raiz(), "campoConfirmacion").setText("diferente");
                boton(raiz(), "botonIngresar").fire();
                comprobar(texto(raiz(), "estado").contains("no coinciden"), "Confirmación requerida.");
                campo(raiz(), "campoConfirmacion").setText(CLAVE_ADMIN);
                boton(raiz(), "botonIngresar").fire();
                return null;
            });
            esperarLogin();
            comprobar(contar("usuarios") == 1 && Sesion.getUsuario() == null, "Crear administrador no inicia una sesión.");
            rechazar(() -> acceso.crearPrimerAdministrador("OtroAdministrador2026!"), "ya fue creado");

            entrar("admin", "incorrecta");
            esperar(() -> enFx(() -> disponible(raiz()) && texto(raiz(), "estado").equals("Usuario o contraseña incorrectos.")));
            comprobar(Sesion.getUsuario() == null, "Credenciales incorrectas no crean sesión.");
            entrar("admin", CLAVE_ADMIN);
            esperarAdmin();
            verificarDAO();
            verificarCuentasEnPantalla();

            enFx(() -> {
                boton(raiz(), "botonAlumnos").fire();
                return null;
            });
            comprobar(enFx(() -> Window.getWindows().size()) >= 3, "Hay ventanas administrativas abiertas.");
            salir();
            esperarLogin();
            comprobar(enFx(() -> Window.getWindows().size()) == 1 && Sesion.getUsuario() == null,
                    "Cerrar sesión cierra las ventanas secundarias.");

            entrar("1", CLAVE_NUEVA);
            esperar(() -> enFx(() -> raiz().lookup("#identificacion") != null));
            comprobar(Sesion.getUsuario().getRol() == Rol.ALUMNO && Sesion.getUsuario().getAlumnoId() == 1,
                    "El inicio de alumno conserva su identidad.");
            enFx(() -> {
                comprobar(texto(raiz(), "identificacion").contains("ID de alumno: 1")
                        && texto(raiz(), "saludo").contains("Sofía")
                        && raiz().lookup("#botonUsuarios") == null && raiz().lookup("#botonAlumnos") == null,
                        "Pantalla propia del alumno.");
                for (String archivo : new String[]{"principal", "usuarios", "alumnos", "profesores", "academico",
                        "grupos_horarios", "inscripciones", "evaluaciones", "pagos", "catalogos", "reportes"}) {
                    try {
                        new FXMLLoader(VerificarUsuarios.class.getResource("/fxml/" + archivo + ".fxml")).load();
                        throw new AssertionError("El alumno no debe abrir " + archivo);
                    } catch (java.io.IOException e) {
                        Throwable causa = e;
                        while (causa != null && !(causa instanceof SecurityException)) {
                            causa = causa.getCause();
                        }
                        comprobar(causa instanceof SecurityException, "La vista debe rechazar el rol de alumno.");
                    }
                }
                return null;
            });
            verificarPermisos();
            rechazarPermiso(() -> acceso.crearCuentaAlumno(2, CLAVE_ALUMNO));
            rechazarPermiso(() -> acceso.restablecerContrasena(1, CLAVE_ALUMNO));
            System.out.println("Permisos verificados: alumno sin acceso a vistas ni DAO administrativos.");

            salir();
            esperarLogin();
            verificarErrorConexion();
            System.out.println("Inicio, cuentas, recuperación de conexión y cierre de sesión verificados en JavaFX.");
        } finally {
            Sesion.cerrar();
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("USUARIOS Y ROLES VERIFICADOS CON MYSQL.");
    }

    private static void verificarCreacionSimultanea() throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        CountDownLatch inicio = new CountDownLatch(1);
        Callable<Boolean> crear = () -> {
            inicio.await();
            try {
                acceso.crearPrimerAdministrador(CLAVE_ADMIN);
                return true;
            } catch (IllegalArgumentException e) {
                comprobar(e.getMessage().contains("ya fue creado"), "La segunda creación debe rechazarse.");
                return false;
            }
        };
        try {
            Future<Boolean> primero = hilos.submit(crear);
            Future<Boolean> segundo = hilos.submit(crear);
            inicio.countDown();
            comprobar(primero.get(30, TimeUnit.SECONDS) != segundo.get(30, TimeUnit.SECONDS)
                    && contar("usuarios") == 1, "Solo puede crearse un administrador.");
            comprobar(acceso.autenticar("admin", CLAVE_ADMIN).getRol() == Rol.ADMIN, "Administrador inicial válido.");
        } finally {
            hilos.shutdownNow();
        }
        System.out.println("Hash y creación simultánea del primer administrador verificados.");
    }

    private static void verificarDAO() throws Exception {
        acceso.crearCuentaAlumno(2, CLAVE_ALUMNO);
        Usuario alumno = acceso.autenticar("2", CLAVE_ALUMNO);
        comprobar(alumno.getNombreUsuario().equals("2") && alumno.getAlumnoId() == 2
                && alumno.getRol() == Rol.ALUMNO, "La cuenta usa el ID del alumno.");
        rechazar(() -> acceso.crearCuentaAlumno(2, CLAVE_ALUMNO), "ya tiene una cuenta");
        rechazar(() -> acceso.crearCuentaAlumno(999, CLAVE_ALUMNO), "ya no existe");
        rechazar(() -> acceso.crearCuentaAlumno(0, CLAVE_ALUMNO), "Selecciona");
        rechazar(() -> new AlumnoDAOImpl().eliminar(2), "cuenta de usuario");
        comprobar(usuarios.buscar("2").size() == 1 && usuarios.buscar("%").isEmpty(), "Búsqueda con parámetros.");
        acceso.restablecerContrasena(alumno.getId(), CLAVE_NUEVA);
        rechazar(() -> acceso.autenticar("2", CLAVE_ALUMNO), "Usuario o contraseña incorrectos");
        comprobar(acceso.autenticar("2", CLAVE_NUEVA).getAlumnoId() == 2, "Contraseña nueva válida.");
        int administrador = Sesion.getUsuario().getId();
        rechazar(() -> usuarios.eliminar(administrador), "no es una cuenta de alumno");
        rechazar(() -> acceso.restablecerContrasena(administrador, CLAVE_NUEVA), "ya no existe");
        comprobar(acceso.autenticar("admin", CLAVE_ADMIN).getRol() == Rol.ADMIN, "La cuenta administrativa se conserva.");
        usuarios.eliminar(alumno.getId());
        comprobar(contar("alumnos") == 2 && contar("usuarios") == 1, "Eliminar cuenta conserva al alumno.");
        rechazar(() -> acceso.autenticar("2", CLAVE_NUEVA), "Usuario o contraseña incorrectos");
        rechazar(() -> acceso.autenticar("inexistente", CLAVE_NUEVA), "Usuario o contraseña incorrectos");
        rechazar(() -> acceso.autenticar("' OR 1=1 --", CLAVE_NUEVA), "Usuario o contraseña incorrectos");
        try (Connection conexion = ConexionBD.getConexion(); PreparedStatement sql = conexion.prepareStatement(
                "INSERT INTO usuarios (nombre_usuario, password_hash, rol, alumno_id) VALUES ('otro', ?, 'ALUMNO', 2)")) {
            sql.setString(1, Claves.generarHash(CLAVE_ALUMNO));
            try {
                sql.executeUpdate();
                throw new AssertionError("MySQL debe exigir que el usuario sea el ID del alumno.");
            } catch (SQLException e) {
                comprobar(e.getErrorCode() == 3819, "Restricción de usuario y alumno.");
            }
        }
        try (Connection conexion = ConexionBD.getConexion(); Statement sql = conexion.createStatement();
             ResultSet datos = sql.executeQuery("SELECT password_hash FROM usuarios WHERE nombre_usuario = 'admin'")) {
            datos.next();
            comprobar(datos.getString(1).startsWith("pbkdf2_sha256$600000$") && !datos.getString(1).contains(CLAVE_ADMIN),
                    "La base conserva únicamente el hash.");
        }
        System.out.println("DAO verificado: cuentas únicas, contraseñas, búsquedas, protección del administrador y relaciones.");
    }

    private static void verificarCuentasEnPantalla() throws Exception {
        enFx(() -> {
            boton(raiz(), "botonUsuarios").fire();
            boton(raiz(), "botonUsuarios").fire();
            comprobar(Window.getWindows().stream().filter(w -> w instanceof Stage
                    && ((Stage) w).getTitle().equals("Cuentas de alumnos")).count() == 1, "Una sola ventana de cuentas.");
            modulo = Window.getWindows().stream().filter(w -> w instanceof Stage
                    && ((Stage) w).getTitle().equals("Cuentas de alumnos")).findFirst().orElseThrow().getScene().getRoot();
            return null;
        });
        esperar(() -> enFx(() -> disponible(modulo)));
        enFx(() -> {
            boton(modulo, "botonGuardar").fire();
            comprobar(texto(modulo, "mensajeFormulario").equals("Selecciona un alumno."), "Alumno obligatorio.");
            seleccionarAlumno(1);
            comprobar(texto(modulo, "nombreUsuario").equals("1"), "Usuario generado con ID.");
            llenarClave(modulo, CLAVE_ALUMNO);
            boton(modulo, "botonGuardar").fire();
            return null;
        });
        esperar(() -> enFx(() -> disponible(modulo) && tabla().getItems().size() == 1));
        comprobar(acceso.autenticar("1", CLAVE_ALUMNO).getAlumnoId() == 1, "Cuenta creada desde la pantalla.");
        enFx(() -> {
            seleccionarAlumno(1);
            llenarClave(modulo, CLAVE_ALUMNO);
            boton(modulo, "botonGuardar").fire();
            return null;
        });
        esperar(() -> enFx(() -> disponible(modulo) && texto(modulo, "estado").contains("ya tiene una cuenta")));
        enFx(() -> {
            tabla().getSelectionModel().select(0);
            comprobar(modulo.lookup("#comboAlumno").isDisabled(), "Restablecer conserva el alumno vinculado.");
            llenarClave(modulo, CLAVE_NUEVA);
            boton(modulo, "botonGuardar").fire();
            return null;
        });
        esperar(() -> enFx(() -> disponible(modulo) && texto(modulo, "mensajeFormulario").equals("Contraseña restablecida.")));
        rechazar(() -> acceso.autenticar("1", CLAVE_ALUMNO), "Usuario o contraseña incorrectos");
        comprobar(acceso.autenticar("1", CLAVE_NUEVA).getAlumnoId() == 1, "Restablecimiento desde la pantalla.");

        acceso.crearCuentaAlumno(2, CLAVE_ALUMNO);
        enFx(() -> {
            campo(modulo, "campoBusqueda").setText("2");
            boton(modulo, "botonBuscar").fire();
            return null;
        });
        esperar(() -> enFx(() -> disponible(modulo) && tabla().getItems().size() == 1
                && ((Usuario) tabla().getItems().get(0)).getAlumnoId() == 2));
        enFx(() -> {
            tabla().getSelectionModel().select(0);
            confirmar(false);
            comprobar(tabla().getSelectionModel().getSelectedItem() != null, "Cancelar conserva la cuenta.");
            return null;
        });
        comprobar(contar("usuarios") == 3, "Cancelar no elimina la cuenta.");
        enFx(() -> { confirmar(true); return null; });
        esperar(() -> enFx(() -> disponible(modulo) && tabla().getItems().isEmpty()));
        comprobar(contar("usuarios") == 2 && contar("alumnos") == 2, "Eliminar cuenta conserva al alumno y otras cuentas.");
        System.out.println("Pantalla de cuentas verificada: alta, duplicados, búsqueda, restablecimiento y eliminación con confirmación.");
    }

    private static void verificarPermisos() throws Exception {
        for (String nombre : new String[]{"AlumnoDAOImpl", "ProfesorDAOImpl", "CarreraDAOImpl", "MateriaDAOImpl", "PlanEstudiosDAOImpl", "GrupoDAOImpl", "HorarioDAOImpl", "InscripcionDAOImpl", "CalificacionDAOImpl", "AsistenciaDAOImpl", "PagoDAOImpl", "DepartamentoDAOImpl", "PeriodoDAOImpl", "AulaDAOImpl", "ConceptoPagoDAOImpl", "DashboardDAOImpl", "ReporteDAOImpl"}) {
            Class<?> tipo = Class.forName("com.escuela.dao.impl." + nombre);
            Object dao = tipo.getConstructor().newInstance();
            for (Method metodo : tipo.getDeclaredMethods()) {
                if (!Modifier.isPublic(metodo.getModifiers())) {
                    continue;
                }
                Object[] argumentos = new Object[metodo.getParameterCount()];
                Class<?>[] tipos = metodo.getParameterTypes();
                for (int i = 0; i < tipos.length; i++) {
                    argumentos[i] = tipos[i] == int.class ? 1 : tipos[i] == String.class ? "" : null;
                }
                rechazarPermiso(() -> {
                    try {
                        metodo.invoke(dao, argumentos);
                    } catch (InvocationTargetException e) {
                        if (e.getCause() instanceof SecurityException permiso) {
                            throw permiso;
                        }
                        throw e;
                    }
                });
            }
        }
        rechazarPermiso(() -> usuarios.buscar(""));
        rechazarPermiso(() -> usuarios.guardarAlumno(1, "hash"));
        rechazarPermiso(() -> usuarios.restablecerContrasena(1, "hash"));
        rechazarPermiso(() -> usuarios.eliminar(1));
    }

    private static void verificarErrorConexion() throws Exception {
        Path ruta = Path.of("target/classes/config.properties");
        String configuracion = Files.readString(ruta);
        try {
            Files.writeString(ruta, configuracion.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            entrar("admin", CLAVE_ADMIN);
            esperar(() -> enFx(() -> disponible(raiz()) && texto(raiz(), "estado").contains("No se pudo completar")));
            comprobar(Sesion.getUsuario() == null, "Un error de MySQL no crea sesión.");
        } finally {
            Files.writeString(ruta, configuracion);
        }
        enFx(() -> { boton(raiz(), "botonActualizar").fire(); return null; });
        esperarLogin();
        entrar("admin", CLAVE_ADMIN);
        esperarAdmin();
    }

    private static void confirmar(boolean aceptar) {
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                DialogPane dialogo = (DialogPane) Window.getWindows().stream().map(w -> w.getScene().getRoot())
                        .filter(p -> p instanceof DialogPane).findFirst().orElseThrow();
                ButtonType respuesta = dialogo.getButtonTypes().stream()
                        .filter(b -> b.getText().equals(aceptar ? "Eliminar" : "Cancelar")).findFirst().orElseThrow();
                ((Button) dialogo.lookupButton(respuesta)).fire();
            } catch (Throwable e) {
                error.set(e);
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    if (ventana.getScene().getRoot() instanceof DialogPane) {
                        ventana.hide();
                    }
                }
            }
        });
        boton(modulo, "botonEliminar").fire();
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    private static void seleccionarAlumno(int id) {
        ComboBox<Alumno> combo = (ComboBox<Alumno>) modulo.lookup("#comboAlumno");
        combo.getSelectionModel().select(combo.getItems().stream().filter(a -> a.getId() == id).findFirst().orElseThrow());
    }

    private static TableView<?> tabla() {
        return (TableView<?>) modulo.lookup("#tablaUsuarios");
    }

    private static void llenarClave(Parent vista, String clave) {
        campo(vista, "campoClave").setText(clave);
        campo(vista, "campoConfirmacion").setText(clave);
    }

    private static void entrar(String usuario, String clave) throws Exception {
        enFx(() -> {
            campo(raiz(), "campoUsuario").setText(usuario);
            campo(raiz(), "campoClave").setText(clave);
            boton(raiz(), "botonIngresar").fire();
            return null;
        });
    }

    private static void salir() throws Exception {
        enFx(() -> { boton(raiz(), "botonCerrarSesion").fire(); return null; });
    }

    private static Parent raiz() {
        return principal.getScene().getRoot();
    }

    private static boolean disponible(Parent vista) {
        return !vista.lookup("#contenido").isDisabled();
    }

    private static Button boton(Parent vista, String id) {
        return (Button) vista.lookup("#" + id);
    }

    private static TextField campo(Parent vista, String id) {
        return (TextField) vista.lookup("#" + id);
    }

    private static String texto(Parent vista, String id) {
        return ((Label) vista.lookup("#" + id)).getText();
    }

    private static void esperarLogin() throws Exception {
        esperar(() -> enFx(() -> raiz().lookup("#titulo") != null && texto(raiz(), "titulo").equals("Iniciar sesión")
                && disponible(raiz()) && !boton(raiz(), "botonIngresar").isDisabled()));
    }

    private static void esperarAdmin() throws Exception {
        esperar(() -> enFx(() -> raiz().lookup("#usuarioActual") != null));
        comprobar(Sesion.getUsuario().getRol() == Rol.ADMIN, "Sesión administrativa.");
    }

    private static long contar(String tabla) throws Exception {
        try (Connection conexion = ConexionBD.getConexion(); Statement consulta = conexion.createStatement();
             ResultSet datos = consulta.executeQuery("SELECT COUNT(*) FROM " + tabla)) {
            datos.next();
            return datos.getLong(1);
        }
    }

    private static void rechazar(Accion accion, String mensaje) throws Exception {
        try {
            accion.ejecutar();
            throw new AssertionError("Se esperaba rechazar la operación.");
        } catch (IllegalArgumentException e) {
            comprobar(e.getMessage().contains(mensaje), "Mensaje esperado: " + mensaje);
        }
    }

    private static void rechazarPermiso(Accion accion) throws Exception {
        try {
            accion.ejecutar();
            throw new AssertionError("Se esperaba rechazar el permiso.");
        } catch (SecurityException e) {
            comprobar(e.getMessage().contains("administrador"), "Permiso administrativo.");
        }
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
