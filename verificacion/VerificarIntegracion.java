import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.service.AutenticacionService;
import com.escuela.util.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarIntegracion {

    @FunctionalInterface
    private interface Accion { void ejecutar() throws Exception; }

    private static final LocalDate FECHA = LocalDate.of(2026, 8, 18);
    private static final String ADMIN = "AdministradorIntegral2026!";
    private static final String CLAVE = "AlumnoIntegral2026!";
    private static final AutenticacionService acceso = new AutenticacionService();
    private static Stage principal;
    private static Carrera carrera, otraCarrera;
    private static Departamento departamento;
    private static Materia materia, otraMateria;
    private static Profesor profesor;
    private static Periodo periodo, otroPeriodo;
    private static Aula aula;
    private static ConceptoPago inscripcionPago, colegiatura;
    private static Alumno ana, beto;
    private static Grupo grupo, alterno, ajeno;
    private static Inscripcion inscripcion;
    private static Parent pantallaInscripciones, pantallaCuentas, pantallaReportes, pantallaPagos;

    public static void main(String[] args) throws Exception {
        comprobar(numero("SELECT COUNT(*) FROM alumnos") == 0, "Base nueva sin datos escolares.");
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> { principal = new Stage(); new App().start(principal); return null; });
            esperar(() -> enFx(() -> texto(inicio(), "titulo").equals("Crear administrador") && disponible(inicio())));
            enFx(() -> {
                campo(inicio(), "campoClave", ADMIN);
                campo(inicio(), "campoConfirmacion", ADMIN);
                boton(inicio(), "botonIngresar").fire();
                return null;
            });
            esperarLogin();
            entrar("admin", ADMIN, true);
            crearCatalogosConDAO();
            crearAlumnosEnPantalla();
            crearGrupoEnPantalla();
            probarInscripciones();
            crearCuentaEnPantalla();
            capturarNotasYAsistencia();
            protegerHistorial();
            revisarReportesYPagos();
            revisarDashboard(2, 1, 3, 1, 2, "1000.00");
            flujoAlumnoYCorreccion();
            limpiarPorRelaciones();
            System.out.println("FLUJOS INTEGRALES VERIFICADOS CON MYSQL.");
        } finally {
            Sesion.cerrar();
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) { ventana.hide(); }
                return null;
            });
            Platform.exit();
        }
    }

    private static void crearCatalogosConDAO() throws Exception {
        departamento = new Departamento(0, "Tecnología integral");
        new DepartamentoDAOImpl().guardar(departamento);
        carrera = new Carrera(0, "Sistemas integral", 8);
        otraCarrera = new Carrera(0, "Administración integral", 8);
        new CarreraDAOImpl().guardar(carrera);
        new CarreraDAOImpl().guardar(otraCarrera);
        materia = new Materia(0, "Bases de datos integral", 5, departamento);
        otraMateria = new Materia(0, "Finanzas integral", 5, departamento);
        new MateriaDAOImpl().guardar(materia);
        new MateriaDAOImpl().guardar(otraMateria);
        new PlanEstudiosDAOImpl().guardar(new PlanEstudios(carrera, materia, 1));
        new PlanEstudiosDAOImpl().guardar(new PlanEstudios(otraCarrera, otraMateria, 1));
        profesor = new Profesor(0, "Docente", "Integral", "docente.integral@example.com", departamento);
        new ProfesorDAOImpl().guardar(profesor);
        periodo = new Periodo(0, "2026-2 integral", FECHA.minusDays(1), LocalDate.of(2026, 12, 20));
        otroPeriodo = new Periodo(0, "2027-1 integral", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30));
        new PeriodoDAOImpl().guardar(periodo);
        new PeriodoDAOImpl().guardar(otroPeriodo);
        aula = new Aula(0, "A", "101 integral", 2);
        new AulaDAOImpl().guardar(aula);
        inscripcionPago = new ConceptoPago(0, "Inscripción integral", new BigDecimal("1000"));
        colegiatura = new ConceptoPago(0, "Colegiatura integral", new BigDecimal("500"));
        new ConceptoPagoDAOImpl().guardar(inscripcionPago);
        new ConceptoPagoDAOImpl().guardar(colegiatura);
    }

    private static void crearAlumnosEnPantalla() throws Exception {
        Parent p = abrirModulo("botonAlumnos", "Alumnos", 0);
        for (String[] datos : new String[][]{{"Ana","Alfa","ana.integral@example.com"},{"Beto","Beta","beto.integral@example.com"}}) {
            enFx(() -> {
                boton(p, "botonNuevo").fire();
                campo(p, "campoNombre", datos[0]);
                campo(p, "campoApellidos", datos[1]);
                campo(p, "campoCorreo", datos[2]);
                fecha(p, "fechaNacimiento", LocalDate.of(2005, 1, 1));
                elegir(p, "comboCarrera", carrera.getId());
                boton(p, "botonGuardar").fire();
                return null;
            });
            esperarMensaje(p, "Alumno guardado correctamente.");
        }
        ana = new AlumnoDAOImpl().buscar("ana.integral@example.com").get(0);
        beto = new AlumnoDAOImpl().buscar("beto.integral@example.com").get(0);
        comprobar(ana.getId() != beto.getId() && numero("SELECT COUNT(*) FROM alumnos") == 2, "Altas desde JavaFX.");
    }

    private static void crearGrupoEnPantalla() throws Exception {
        Parent p = abrirModulo("botonGruposHorarios", "Grupos y horarios", 0);
        enFx(() -> {
            elegir(p, "comboMateria", materia.getId());
            elegir(p, "comboProfesor", profesor.getId());
            elegir(p, "comboPeriodo", periodo.getId());
            elegir(p, "comboAula", aula.getId());
            campo(p, "campoCupo", "1");
            boton(p, "botonGuardar").fire();
            return null;
        });
        esperarMensaje(p, "Grupo guardado correctamente.");
        grupo = new GrupoDAOImpl().listar().get(0);
        alterno = new Grupo(0, materia, profesor, periodo, aula, 1);
        ajeno = new Grupo(0, otraMateria, profesor, periodo, aula, 1);
        new GrupoDAOImpl().guardar(alterno);
        new GrupoDAOImpl().guardar(ajeno);
        new HorarioDAOImpl().guardar(new Horario(0, grupo, 1, LocalTime.of(8,0), LocalTime.of(9,0)));
    }

    private static void probarInscripciones() throws Exception {
        pantallaInscripciones = abrirModulo("botonInscripciones", "Inscripciones", 0);
        intentarInscribir(ana, grupo);
        esperarMensaje(pantallaInscripciones, "Inscripción guardada correctamente.");
        inscripcion = new InscripcionDAOImpl().listar().get(0);
        intentarInscribir(ana, grupo);
        esperarError(pantallaInscripciones, "ya está inscrito");
        intentarInscribir(beto, grupo);
        esperarError(pantallaInscripciones, "no tiene cupo");
        intentarInscribir(ana, ajeno);
        esperarError(pantallaInscripciones, "plan de estudios");
        comprobar(new ReporteDAOImpl().obtenerListaGrupo(grupo.getId()).size() == 1
                && new InscripcionDAOImpl().listar().size() == 1, "Rechazos sin datos parciales.");

        // El DAO consulta los IDs reales aunque el formulario tenga objetos desactualizados.
        Grupo falso = new Grupo(ajeno.getId(), materia, profesor, periodo, aula, 1);
        rechazar(() -> new InscripcionDAOImpl().guardar(new Inscripcion(0, ana, falso, FECHA)), "plan de estudios");

        ExecutorService hilos = Executors.newFixedThreadPool(2);
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            List<Future<Inscripcion>> resultados = new ArrayList<>();
            for (Alumno alumno : List.of(ana, beto)) {
                resultados.add(hilos.submit(() -> {
                    inicio.await();
                    Inscripcion nueva = new Inscripcion(0, alumno, alterno, FECHA);
                    try {
                        new InscripcionDAOImpl().guardar(nueva);
                        return nueva;
                    } catch (IllegalArgumentException e) {
                        comprobar(e.getMessage().contains("cupo"), "El segundo intento concurrente debe rechazar el cupo.");
                        return null;
                    }
                }));
            }
            inicio.countDown();
            Inscripcion primera = resultados.get(0).get(30, TimeUnit.SECONDS);
            Inscripcion segunda = resultados.get(1).get(30, TimeUnit.SECONDS);
            comprobar((primera == null) != (segunda == null)
                    && new ReporteDAOImpl().obtenerListaGrupo(alterno.getId()).size() == 1, "Último cupo concurrente.");
            new InscripcionDAOImpl().eliminar(primera != null ? primera.getId() : segunda.getId());
        } finally { hilos.shutdownNow(); }

        new InscripcionDAOImpl().actualizar(new Inscripcion(inscripcion.getId(), ana, alterno, FECHA.plusDays(1)));
        comprobar(new ReporteDAOImpl().obtenerListaGrupo(grupo.getId()).isEmpty(), "Cambio de grupo sin historial.");
        new InscripcionDAOImpl().actualizar(new Inscripcion(inscripcion.getId(), ana, grupo, FECHA.plusDays(1)));
        inscripcion = new InscripcionDAOImpl().listar().get(0);

        rechazar(() -> new GrupoDAOImpl().actualizar(new Grupo(grupo.getId(), otraMateria, profesor, periodo, aula, 1)),
                "materia y periodo");
        rechazar(() -> new GrupoDAOImpl().actualizar(new Grupo(grupo.getId(), materia, profesor, otroPeriodo, aula, 1)),
                "materia y periodo");
        new GrupoDAOImpl().actualizar(new Grupo(grupo.getId(), materia, profesor, periodo, aula, 2));
        new GrupoDAOImpl().actualizar(new Grupo(grupo.getId(), materia, profesor, periodo, aula, 1));
        comprobar(new InscripcionDAOImpl().listar().size() == 1, "Rollback y ediciones válidas conservan la inscripción.");
        System.out.println("Inscripciones verificadas: duplicados, plan de carrera, cambios permitidos y último cupo concurrente.");
    }

    private static void intentarInscribir(Alumno alumno, Grupo destino) throws Exception {
        enFx(() -> {
            boton(pantallaInscripciones, "botonNuevo").fire();
            elegir(pantallaInscripciones, "comboAlumno", alumno.getId());
            elegir(pantallaInscripciones, "comboGrupo", destino.getId());
            fecha(pantallaInscripciones, "fechaInscripcion", FECHA);
            boton(pantallaInscripciones, "botonGuardar").fire();
            return null;
        });
    }

    private static void crearCuentaEnPantalla() throws Exception {
        pantallaCuentas = abrirModulo("botonUsuarios", "Cuentas de alumnos", 0);
        enFx(() -> {
            elegir(pantallaCuentas, "comboAlumno", ana.getId());
            campo(pantallaCuentas, "campoClave", CLAVE);
            campo(pantallaCuentas, "campoConfirmacion", CLAVE);
            boton(pantallaCuentas, "botonGuardar").fire();
            return null;
        });
        esperarMensaje(pantallaCuentas, "Cuenta creada correctamente.");
        acceso.crearCuentaAlumno(beto.getId(), CLAVE);
    }

    private static void capturarNotasYAsistencia() throws Exception {
        Parent notas = abrirModulo("botonEvaluaciones", "Calificaciones y asistencias", 0);
        for (int p = 1; p <= 4; p++) {
            final int parcial = p;
            enFx(() -> {
                boton(notas, "botonNuevo").fire();
                elegir(notas, "comboInscripcion", inscripcion.getId());
                ((ComboBox<Integer>) notas.lookup("#comboParcial")).setValue(parcial);
                campo(notas, "campoNota", parcial == 4 ? "60" : "100");
                boton(notas, "botonGuardar").fire();
                return null;
            });
            esperarMensaje(notas, "Calificación guardada correctamente.");
            if (p == 3) {
                comprobar(new ReporteDAOImpl().obtenerBoleta(ana.getId(), periodo.getId()).get(0).getEstado().equals("Pendiente"),
                        "Tres parciales siguen pendientes.");
            }
        }
        Parent asistencias = abrirModulo("botonEvaluaciones", "Calificaciones y asistencias", 1);
        enFx(() -> {
            elegir(asistencias, "comboInscripcion", inscripcion.getId());
            fecha(asistencias, "fechaAsistencia", FECHA.plusDays(1));
            ((CheckBox) asistencias.lookup("#casillaPresente")).setSelected(true);
            boton(asistencias, "botonGuardar").fire();
            return null;
        });
        esperarMensaje(asistencias, "Asistencia guardada correctamente.");
    }

    private static void protegerHistorial() throws Exception {
        rechazar(() -> new InscripcionDAOImpl().actualizar(new Inscripcion(inscripcion.getId(), beto, grupo, FECHA)),
                "calificaciones o asistencias");
        rechazar(() -> new InscripcionDAOImpl().actualizar(new Inscripcion(inscripcion.getId(), ana, alterno, FECHA)),
                "calificaciones o asistencias");
        Inscripcion soloAsistencia = new Inscripcion(0, beto, alterno, FECHA);
        new InscripcionDAOImpl().guardar(soloAsistencia);
        Asistencia asistencia = new Asistencia(0, soloAsistencia, FECHA, true);
        new AsistenciaDAOImpl().guardar(asistencia);
        rechazar(() -> new InscripcionDAOImpl().actualizar(new Inscripcion(soloAsistencia.getId(), ana, alterno, FECHA)),
                "calificaciones o asistencias");
        new AsistenciaDAOImpl().eliminar(asistencia.getId());
        new InscripcionDAOImpl().eliminar(soloAsistencia.getId());
        enFx(() -> {
            seleccionarFila(pantallaInscripciones, "tablaInscripciones", inscripcion.getId());
            elegir(pantallaInscripciones, "comboAlumno", ana.getId());
            elegir(pantallaInscripciones, "comboGrupo", grupo.getId());
            fecha(pantallaInscripciones, "fechaInscripcion", FECHA.plusDays(2));
            boton(pantallaInscripciones, "botonGuardar").fire();
            return null;
        });
        esperarMensaje(pantallaInscripciones, "Inscripción guardada correctamente.");
        comprobar(numero("SELECT COUNT(*) FROM calificaciones") == 4
                && numero("SELECT COUNT(*) FROM asistencias") == 1
                && new InscripcionDAOImpl().listar().get(0).getFecha().equals(FECHA.plusDays(2)),
                "Solo cambia la fecha; se conservan notas, asistencias e identidad.");
        System.out.println("Historial protegido: no se transfieren notas ni asistencias al editar alumno, grupo, materia o periodo.");
    }

    private static void revisarReportesYPagos() throws Exception {
        pantallaReportes = abrirModulo("botonReportes", "Reportes", 0);
        generarBoleta("Reprobada", "90");
        enFx(() -> {
            pestaña(pantallaReportes, "pestanasReportes", 0);
            elegir(pantallaReportes, "comboPeriodo", otroPeriodo.getId());
            comprobar(tabla(pantallaReportes, "tablaBoleta").getItems().isEmpty(), "Cambiar periodo limpia la boleta.");
            boton(pantallaReportes, "botonBoleta").fire();
            return null;
        });
        esperar(() -> enFx(() -> disponible(pantallaReportes)
                && texto(pantallaReportes, "estado").contains("no tiene inscripciones")));
        comprobar(enFx(() -> tabla(pantallaReportes, "tablaBoleta").getItems().isEmpty()), "Periodo sin registros.");
        generarBoleta("Reprobada", "90");
        enFx(() -> {
            pestaña(pantallaReportes, "pestanasReportes", 1);
            elegir(pantallaReportes, "comboGrupo", grupo.getId());
            boton(pantallaReportes, "botonListaGrupo").fire();
            return null;
        });
        esperar(() -> enFx(() -> disponible(pantallaReportes)
                && texto(pantallaReportes, "estado").equals("Lista de grupo generada.")));
        enFx(() -> {
            TableView<?> t = tabla(pantallaReportes, "tablaGrupo");
            comprobar(t.getItems().size() == 1 && ((AlumnoGrupo) t.getItems().get(0)).getAlumnoId() == ana.getId(),
                    "La lista muestra al inscrito una sola vez, aunque tenga cuatro notas y asistencias.");
            return null;
        });
        generarPendientes(ana.getId(), 2, "1500.00");
        generarPendientes(0, 4, "3000.00");

        pantallaPagos = abrirModulo("botonPagos", "Pagos", 0);
        guardarPagoNuevo("400.10");
        generarPendientes(ana.getId(), 2, "1099.90");
        Pago primero = new PagoDAOImpl().listar().get(0);
        enFx(() -> {
            seleccionarFila(pantallaPagos, "tablaPagos", primero.getId());
            campo(pantallaPagos, "campoMonto", "450.10");
            boton(pantallaPagos, "botonGuardar").fire();
            return null;
        });
        esperarMensaje(pantallaPagos, "Pago guardado correctamente.");
        generarPendientes(ana.getId(), 2, "1049.90");
        guardarPagoNuevo("549.90");
        generarPendientes(ana.getId(), 1, "500.00");
        Pago segundo = new PagoDAOImpl().listar().stream().filter(p -> p.getId() != primero.getId()).findFirst().orElseThrow();
        enFx(() -> {
            seleccionarFila(pantallaPagos, "tablaPagos", segundo.getId());
            confirmarEliminacion(pantallaPagos);
            return null;
        });
        esperarMensaje(pantallaPagos, "Registro eliminado correctamente.");
        generarPendientes(ana.getId(), 2, "1049.90");
        guardarPagoNuevo("549.90");
        generarPendientes(0, 3, "2000.00");
        comprobar(new ReporteDAOImpl().obtenerPagosPendientes(ana.getId()).stream()
                .noneMatch(p -> p.getConceptoId() == inscripcionPago.getId()), "Los abonos completos cubren el concepto.");

        generarBoleta("Reprobada", "90");
        Path ruta = Path.of("target/classes/config.properties");
        String configuracion = Files.readString(ruta);
        try {
            Files.writeString(ruta, configuracion.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton(pantallaReportes, "botonBoleta").fire(); return null; });
            esperarError(pantallaReportes, "No se pudo completar");
            comprobar(enFx(() -> tabla(pantallaReportes, "tablaBoleta").getItems().size()) == 1,
                    "Un error informa el fallo y conserva el último reporte del mismo filtro.");
        } finally { Files.writeString(ruta, configuracion); }
        generarBoleta("Reprobada", "90");
        System.out.println("Reportes verificados: boleta por periodo, lista sin duplicados, abonos, edición, eliminación y recuperación de MySQL.");
    }

    private static void guardarPagoNuevo(String monto) throws Exception {
        enFx(() -> {
            boton(pantallaPagos, "botonNuevo").fire();
            elegir(pantallaPagos, "comboAlumno", ana.getId());
            elegir(pantallaPagos, "comboConcepto", inscripcionPago.getId());
            campo(pantallaPagos, "campoMonto", monto);
            fecha(pantallaPagos, "fechaPago", FECHA);
            boton(pantallaPagos, "botonGuardar").fire();
            return null;
        });
        esperarMensaje(pantallaPagos, "Pago guardado correctamente.");
    }

    private static void generarBoleta(String estado, String promedio) throws Exception {
        enFx(() -> {
            pestaña(pantallaReportes, "pestanasReportes", 0);
            elegir(pantallaReportes, "comboAlumnoBoleta", ana.getId());
            elegir(pantallaReportes, "comboPeriodo", periodo.getId());
            boton(pantallaReportes, "botonBoleta").fire();
            return null;
        });
        esperar(() -> enFx(() -> disponible(pantallaReportes) && texto(pantallaReportes, "estado").equals("Boleta generada.")));
        enFx(() -> {
            TableView<?> t = tabla(pantallaReportes, "tablaBoleta");
            comprobar(t.getItems().size() == 1 && t.getColumns().get(7).getCellData(0).equals(estado), "Estado de la boleta.");
            importe((BigDecimal) t.getColumns().get(6).getCellData(0), promedio);
            return null;
        });
    }

    private static void generarPendientes(int alumnoId, int filas, String saldo) throws Exception {
        enFx(() -> {
            pestaña(pantallaReportes, "pestanasReportes", 2);
            ((CheckBox) pantallaReportes.lookup("#todosAlumnos")).setSelected(alumnoId == 0);
            if (alumnoId != 0) { elegir(pantallaReportes, "comboAlumnoPagos", alumnoId); }
            boton(pantallaReportes, "botonPendientes").fire();
            return null;
        });
        esperar(() -> enFx(() -> disponible(pantallaReportes) && texto(pantallaReportes, "estado").equals("Pagos pendientes generados.")));
        enFx(() -> {
            comprobar(tabla(pantallaReportes, "tablaPendientes").getItems().size() == filas
                    && texto(pantallaReportes, "resumenPendientes").contains("Saldo total: " + saldo), "Saldo del reporte.");
            return null;
        });
    }

    private static void revisarDashboard(int alumnos, int profesores, int grupos, int inscripciones, int pagos, String importe) throws Exception {
        enFx(() -> { boton(inicio(), "botonActualizar").fire(); return null; });
        esperar(() -> enFx(() -> !boton(inicio(), "botonActualizar").isDisabled()
                && texto(inicio(), "estadoDashboard").equals("Totales actualizados.")));
        enFx(() -> {
            comprobar(texto(inicio(), "totalAlumnos").equals(String.valueOf(alumnos))
                    && texto(inicio(), "totalProfesores").equals(String.valueOf(profesores))
                    && texto(inicio(), "totalGrupos").equals(String.valueOf(grupos))
                    && texto(inicio(), "totalInscripciones").equals(String.valueOf(inscripciones))
                    && texto(inicio(), "totalPagos").equals(String.valueOf(pagos))
                    && texto(inicio(), "importeRecibido").equals(importe), "Dashboard coherente con operaciones y reportes.");
            return null;
        });
    }

    private static void flujoAlumnoYCorreccion() throws Exception {
        salir();
        comprobar(enFx(() -> Window.getWindows().size()) == 1, "Cerrar sesión cierra todas las ventanas administrativas.");
        entrar(String.valueOf(ana.getId()), CLAVE, false);
        verificarPortal("Reprobada", "90");
        permiso(() -> new ReporteDAOImpl().obtenerBoleta(ana.getId(), periodo.getId()));
        salir();
        entrar(String.valueOf(beto.getId()), CLAVE, false);
        enFx(() -> {
            pestaña(inicio(), "pestanasPortal", 5);
            comprobar(tabla(inicio(), "tablaCalificaciones").getItems().isEmpty(), "Beto no ve las notas de Ana.");
            return null;
        });
        salir();
        entrar("admin", ADMIN, true);
        Parent notas = abrirModulo("botonEvaluaciones", "Calificaciones y asistencias", 0);
        enFx(() -> {
            TableView<Calificacion> t = (TableView<Calificacion>) notas.lookup("#tablaCalificaciones");
            t.getSelectionModel().select(t.getItems().stream().filter(n -> n.getParcial() == 4).findFirst().orElseThrow());
            campo(notas, "campoNota", "70");
            boton(notas, "botonGuardar").fire();
            return null;
        });
        esperarMensaje(notas, "Calificación guardada correctamente.");
        pantallaReportes = abrirModulo("botonReportes", "Reportes", 0);
        generarBoleta("Aprobada", "92.50");
        pantallaCuentas = abrirModulo("botonUsuarios", "Cuentas de alumnos", 0);
        enFx(() -> {
            TableView<Usuario> t = (TableView<Usuario>) pantallaCuentas.lookup("#tablaUsuarios");
            t.getSelectionModel().select(t.getItems().stream().filter(u -> u.getAlumnoId() == beto.getId()).findFirst().orElseThrow());
            campo(pantallaCuentas, "campoClave", "NuevaClaveIntegral2026!");
            campo(pantallaCuentas, "campoConfirmacion", "NuevaClaveIntegral2026!");
            boton(pantallaCuentas, "botonGuardar").fire();
            return null;
        });
        esperarMensaje(pantallaCuentas, "Contraseña restablecida.");
        salir();
        completarCredenciales(String.valueOf(beto.getId()), CLAVE);
        esperar(() -> enFx(() -> disponible(inicio()) && texto(inicio(), "estado").equals("Usuario o contraseña incorrectos.")));
        entrar(String.valueOf(beto.getId()), "NuevaClaveIntegral2026!", false);
        salir();
        entrar(String.valueOf(ana.getId()), CLAVE, false);
        verificarPortal("Aprobada", "92.50");
        System.out.println("Flujos de roles verificados: cuentas, cierre de ventanas, privacidad, restablecimiento y coincidencia entre portal y boleta.");
    }

    private static void verificarPortal(String estado, String promedio) throws Exception {
        enFx(() -> {
            pestaña(inicio(), "pestanasPortal", 0);
            comprobar(tabla(inicio(), "tablaMaterias").getItems().size() == 1, "Solo materias de su carrera.");
            pestaña(inicio(), "pestanasPortal", 1);
            comprobar(tabla(inicio(), "tablaProfesores").getItems().size() == 1, "Profesor sin duplicados.");
            pestaña(inicio(), "pestanasPortal", 2);
            comprobar(tabla(inicio(), "tablaGrupos").getItems().size() == 2, "El grupo de otra carrera queda fuera.");
            pestaña(inicio(), "pestanasPortal", 3);
            comprobar(tabla(inicio(), "tablaHorarios").getItems().size() == 1, "Horario del grupo.");
            pestaña(inicio(), "pestanasPortal", 4);
            comprobar(tabla(inicio(), "tablaCargadas").getItems().size() == 1, "Inscripción propia.");
            pestaña(inicio(), "pestanasPortal", 5);
            TableView<MateriaCargada> t = (TableView<MateriaCargada>) inicio().lookup("#tablaCalificaciones");
            comprobar(t.getItems().size() == 1 && t.getItems().get(0).getInscripcion().getId() == inscripcion.getId()
                    && t.getItems().get(0).getInscripcion().getAlumno().getId() == ana.getId()
                    && t.getColumns().get(8).getCellData(0).equals(estado), "Mismos parciales y estado que la boleta.");
            importe((BigDecimal) t.getColumns().get(7).getCellData(0), promedio);
            comprobar(inicio().lookup("#botonGuardar") == null && inicio().lookup("#botonEliminar") == null, "Portal de consulta.");
            return null;
        });
    }

    private static void limpiarPorRelaciones() throws Exception {
        salir();
        entrar("admin", ADMIN, true);
        rechazar(() -> new InscripcionDAOImpl().eliminar(inscripcion.getId()), "calificaciones o asistencias");
        rechazar(() -> new AlumnoDAOImpl().eliminar(ana.getId()), "No se puede eliminar");
        for (Calificacion nota : new CalificacionDAOImpl().listar()) { new CalificacionDAOImpl().eliminar(nota.getId()); }
        for (Asistencia a : new AsistenciaDAOImpl().listar()) { new AsistenciaDAOImpl().eliminar(a.getId()); }
        for (Pago p : new PagoDAOImpl().listar()) { new PagoDAOImpl().eliminar(p.getId()); }
        new InscripcionDAOImpl().eliminar(inscripcion.getId());
        for (Usuario u : new UsuarioDAOImpl().buscar("")) { new UsuarioDAOImpl().eliminar(u.getId()); }
        new AlumnoDAOImpl().eliminar(ana.getId());
        new AlumnoDAOImpl().eliminar(beto.getId());
        for (Horario h : new HorarioDAOImpl().listar()) { new HorarioDAOImpl().eliminar(h.getId()); }
        for (Grupo g : new GrupoDAOImpl().listar()) { new GrupoDAOImpl().eliminar(g.getId()); }
        new PlanEstudiosDAOImpl().eliminar(carrera.getId(), materia.getId());
        new PlanEstudiosDAOImpl().eliminar(otraCarrera.getId(), otraMateria.getId());
        new MateriaDAOImpl().eliminar(materia.getId());
        new MateriaDAOImpl().eliminar(otraMateria.getId());
        new ProfesorDAOImpl().eliminar(profesor.getId());
        new PeriodoDAOImpl().eliminar(periodo.getId());
        new PeriodoDAOImpl().eliminar(otroPeriodo.getId());
        new AulaDAOImpl().eliminar(aula.getId());
        new CarreraDAOImpl().eliminar(carrera.getId());
        new CarreraDAOImpl().eliminar(otraCarrera.getId());
        new DepartamentoDAOImpl().eliminar(departamento.getId());
        new ConceptoPagoDAOImpl().eliminar(inscripcionPago.getId());
        new ConceptoPagoDAOImpl().eliminar(colegiatura.getId());
        comprobar(new ReporteDAOImpl().obtenerBoleta(ana.getId(), periodo.getId()).isEmpty()
                && new ReporteDAOImpl().obtenerListaGrupo(grupo.getId()).isEmpty()
                && new ReporteDAOImpl().obtenerPagosPendientes(0).isEmpty()
                && numero("SELECT COUNT(*) FROM usuarios WHERE rol='ADMIN'") == 1, "Sin huérfanos y administrador conservado.");
        for (String tabla : new String[]{"carreras","departamentos","periodos","aulas","conceptos_pago",
                "alumnos","profesores","materias","plan_estudios","grupos","horarios","inscripciones",
                "calificaciones","asistencias","pagos"}) {
            comprobar(numero("SELECT COUNT(*) FROM " + tabla) == 0, "Limpieza completa de " + tabla);
        }
        revisarDashboard(0, 0, 0, 0, 0, "0.00");
        System.out.println("Bajas por relaciones verificadas; reportes y dashboard quedan vacíos sin perder el administrador.");
    }

    private static Parent abrirModulo(String acceso, String titulo, int indice) throws Exception {
        Parent p = enFx(() -> {
            boton(inicio(), acceso).fire();
            Parent raiz = Window.getWindows().stream().filter(w -> w instanceof Stage
                    && ((Stage) w).getTitle().equals(titulo)).findFirst().orElseThrow().getScene().getRoot();
            if (raiz instanceof TabPane tabs) {
                tabs.getSelectionModel().select(indice);
                raiz.applyCss();
                raiz.layout();
                return (Parent) tabs.getSelectionModel().getSelectedItem().getContent();
            }
            return raiz;
        });
        esperar(() -> enFx(() -> disponible(p)));
        return p;
    }

    private static void elegir(Parent p, String id, int clave) throws Exception {
        ComboBox<?> combo = (ComboBox<?>) p.lookup("#" + id);
        for (int i = 0; i < combo.getItems().size(); i++) {
            if (id(combo.getItems().get(i)) == clave) { combo.getSelectionModel().select(i); return; }
        }
        throw new AssertionError("No se encontró " + id + " #" + clave);
    }

    private static void seleccionarFila(Parent p, String tabla, int clave) throws Exception {
        TableView<?> t = tabla(p, tabla);
        for (int i = 0; i < t.getItems().size(); i++) {
            if (id(t.getItems().get(i)) == clave) { t.getSelectionModel().select(i); return; }
        }
        throw new AssertionError("No se encontró la fila #" + clave);
    }

    private static int id(Object modelo) throws Exception { return (Integer) modelo.getClass().getMethod("getId").invoke(modelo); }

    private static void fecha(Parent p, String id, LocalDate valor) {
        DatePicker campo = (DatePicker) p.lookup("#" + id);
        campo.setValue(valor);
        campo.getEditor().setText(campo.getConverter().toString(valor));
    }

    private static void pestaña(Parent p, String id, int indice) {
        ((TabPane) p.lookup("#" + id)).getSelectionModel().select(indice);
        p.applyCss();
        p.layout();
    }

    private static void confirmarEliminacion(Parent p) {
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                DialogPane d = (DialogPane) Window.getWindows().stream().map(w -> w.getScene().getRoot())
                        .filter(r -> r instanceof DialogPane).findFirst().orElseThrow();
                ButtonType b = d.getButtonTypes().stream().filter(t -> t.getText().equals("Eliminar")).findFirst().orElseThrow();
                ((Button) d.lookupButton(b)).fire();
            } catch (Throwable e) {
                error.set(e);
                for (Window w : Window.getWindows().toArray(Window[]::new)) {
                    if (w.getScene().getRoot() instanceof DialogPane) { w.hide(); }
                }
            }
        });
        boton(p, "botonEliminar").fire();
        if (error.get() != null) { throw new AssertionError(error.get()); }
    }

    private static void entrar(String usuario, String clave, boolean admin) throws Exception {
        completarCredenciales(usuario, clave);
        if (admin) {
            esperar(() -> enFx(() -> inicio().lookup("#usuarioActual") != null));
        } else {
            esperar(() -> enFx(() -> inicio().lookup("#pestanasPortal") != null
                    && disponible(inicio()) && texto(inicio(), "estado").startsWith("Información actualizada.")));
        }
    }

    private static void completarCredenciales(String usuario, String clave) throws Exception {
        enFx(() -> {
            campo(inicio(), "campoUsuario", usuario);
            campo(inicio(), "campoClave", clave);
            boton(inicio(), "botonIngresar").fire();
            return null;
        });
    }

    private static void salir() throws Exception {
        enFx(() -> { boton(inicio(), "botonCerrarSesion").fire(); return null; });
        esperarLogin();
    }

    private static void esperarLogin() throws Exception {
        esperar(() -> enFx(() -> inicio().lookup("#campoUsuario") != null && disponible(inicio())
                && !boton(inicio(), "botonIngresar").isDisabled()));
    }

    private static void esperarMensaje(Parent p, String mensaje) throws Exception {
        esperar(() -> enFx(() -> disponible(p) && texto(p, "mensajeFormulario").equals(mensaje)));
    }

    private static void esperarError(Parent p, String mensaje) throws Exception {
        esperar(() -> enFx(() -> disponible(p) && texto(p, "estado").contains(mensaje)));
    }

    private static void rechazar(Accion accion, String mensaje) throws Exception {
        try { accion.ejecutar(); throw new AssertionError("Se esperaba rechazar la operación."); }
        catch (IllegalArgumentException e) { comprobar(e.getMessage().contains(mensaje), "Mensaje esperado " + mensaje); }
    }

    private static void permiso(Accion accion) throws Exception {
        try { accion.ejecutar(); throw new AssertionError("Se requiere permiso administrativo."); }
        catch (SecurityException esperado) { }
    }

    private static int numero(String sql) throws Exception {
        try (Connection c = ConexionBD.getConexion(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next(); return r.getInt(1);
        }
    }

    private static Parent inicio() { return principal.getScene().getRoot(); }
    private static Button boton(Parent p, String id) { return (Button) p.lookup("#" + id); }
    private static TableView<?> tabla(Parent p, String id) { return (TableView<?>) p.lookup("#" + id); }
    private static String texto(Parent p, String id) { return ((Label) p.lookup("#" + id)).getText(); }
    private static void campo(Parent p, String id, String valor) { ((TextField) p.lookup("#" + id)).setText(valor); }
    private static boolean disponible(Parent p) { return !p.lookup("#contenido").isDisabled(); }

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
        comprobar(actual != null && actual.compareTo(new BigDecimal(esperado)) == 0, "Importe esperado " + esperado);
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) { throw new AssertionError(mensaje); }
    }
}
