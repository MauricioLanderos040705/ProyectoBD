import com.escuela.App;
import com.escuela.dao.impl.*;
import com.escuela.model.*;
import com.escuela.util.ConexionBD;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

public class VerificarCatalogos {

    private static final DepartamentoDAOImpl departamentos = new DepartamentoDAOImpl();
    private static final PeriodoDAOImpl periodos = new PeriodoDAOImpl();
    private static final AulaDAOImpl aulas = new AulaDAOImpl();
    private static final ConceptoPagoDAOImpl conceptos = new ConceptoPagoDAOImpl();
    private static final GrupoDAOImpl grupos = new GrupoDAOImpl();
    private static final PagoDAOImpl pagos = new PagoDAOImpl();
    private static TabPane pestanas;
    private static Parent vista;

    public static void main(String[] args) throws Exception {
        Grupo base = grupos.listar().get(0);
        Departamento departamento = new Departamento(0, "Ciencias_%! O'Connor");
        departamentos.guardar(departamento);
        comprobar(departamento.getId() > 0 && departamentos.buscar("%").size() == 1
                && departamentos.buscar("O'Connor").size() == 1, "Debe crear y buscar departamentos.");
        rechazo(() -> departamentos.guardar(new Departamento(0, base.getProfesor().getDepartamento().getNombre())), "Ya existe");
        departamentos.actualizar(new Departamento(departamento.getId(), "Ciencias Editadas"));
        departamentos.actualizar(new Departamento(departamento.getId(), "Ciencias Editadas"));
        rechazo(() -> departamentos.actualizar(new Departamento(departamento.getId(),
                base.getProfesor().getDepartamento().getNombre())), "Ya existe");
        comprobar(departamentos.buscar("Ciencias Editadas").get(0).getId() == departamento.getId()
                && departamentos.listar().size() == 2, "La edición y el rechazo de duplicados deben conservar el departamento.");
        rechazo(() -> departamentos.guardar(new Departamento(0, " ")), "nombre");
        rechazo(() -> departamentos.guardar(new Departamento(0, "X".repeat(121))), "nombre");
        rechazo(() -> departamentos.actualizar(new Departamento(Integer.MAX_VALUE, "No existe")), "ya no existe");

        Periodo periodo = new Periodo(0, "2027_%! O'Connor", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30));
        periodos.guardar(periodo);
        comprobar(periodo.getId() > 0 && periodos.buscar("%").size() == 1, "Debe crear y buscar periodos.");
        rechazo(() -> periodos.guardar(new Periodo(0, base.getPeriodo().getNombre(), periodo.getInicio(), periodo.getFin())), "Ya existe");
        Periodo periodoEditado = new Periodo(periodo.getId(), "2027 Editado", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 7, 31));
        periodos.actualizar(periodoEditado);
        periodos.actualizar(periodoEditado);
        rechazo(() -> periodos.actualizar(new Periodo(periodo.getId(), base.getPeriodo().getNombre(),
                LocalDate.of(2027, 3, 1), LocalDate.of(2027, 8, 1))), "Ya existe");
        Periodo periodoLeido = periodos.buscar("2027 Editado").get(0);
        comprobar(periodoLeido.getId() == periodo.getId()
                && periodoLeido.getInicio().equals(LocalDate.of(2027, 2, 1))
                && periodoLeido.getFin().equals(LocalDate.of(2027, 7, 31)), "Debe editar nombre y las dos fechas conservando el ID.");
        Periodo jornada = new Periodo(0, "Jornada", LocalDate.of(2028, 5, 5), LocalDate.of(2028, 5, 5));
        periodos.guardar(jornada);
        rechazo(() -> periodos.guardar(new Periodo(0, "Invertido", LocalDate.of(2028, 1, 2), LocalDate.of(2028, 1, 1))), "posterior");
        rechazo(() -> periodos.guardar(new Periodo(0, "Sin fecha", null, LocalDate.of(2028, 1, 1))), "fechas");
        rechazo(() -> periodos.guardar(new Periodo(0, "Fuera de rango", LocalDate.of(999, 1, 1), LocalDate.of(2028, 1, 1))), "fechas");
        rechazo(() -> periodos.actualizar(new Periodo(Integer.MAX_VALUE, "No existe", periodo.getInicio(), periodo.getFin())), "ya no existe");
        comprobar(periodos.buscar("2027-02").size() == 1 && periodos.listar().get(0).getId() == jornada.getId(),
                "Debe buscar por fechas y mantener el orden de periodos.");

        Aula aula = new Aula(0, "B_%! O'Connor", "A-2", 65535);
        aulas.guardar(aula);
        comprobar(aula.getId() > 0 && aulas.buscar("%").size() == 1
                && aulas.buscar("A-2").size() == 1, "Debe crear aulas y conservar capacidades unsigned.");
        rechazo(() -> aulas.guardar(new Aula(0, base.getAula().getEdificio(), base.getAula().getNumero(), 30)), "Ya existe");
        aulas.actualizar(new Aula(aula.getId(), "B2", "205", 40));
        aulas.actualizar(new Aula(aula.getId(), "B2", "205", 40));
        Grupo asignado = new Grupo(0, base.getMateria(), base.getProfesor(), periodoEditado,
                aulaActual(aula.getId()), 20);
        grupos.guardar(asignado);
        rechazo(() -> aulas.actualizar(new Aula(aula.getId(), "B2", "205", 19)), "cupo");
        comprobar(aulaActual(aula.getId()).getCapacidad() == 40, "La reducción inválida debe conservar la capacidad.");
        aulas.actualizar(new Aula(aula.getId(), "B2", "205", 25));
        rechazo(() -> aulas.actualizar(new Aula(aula.getId(), base.getAula().getEdificio(),
                base.getAula().getNumero(), 30)), "Ya existe");
        comprobar(aulaActual(aula.getId()).getCapacidad() == 25
                && aulaActual(aula.getId()).getEdificio().equals("B2")
                && grupoActual(asignado.getId()).getAula().getId() == aula.getId(),
                "El conflicto debe revertir todos los cambios y conservar referencias.");
        rechazo(() -> aulas.guardar(new Aula(0, " ", "1", 30)), "edificio");
        rechazo(() -> aulas.guardar(new Aula(0, "B", "1", 0)), "capacidad");
        rechazo(() -> aulas.guardar(new Aula(0, "B", "1", 65536)), "capacidad");
        rechazo(() -> aulas.actualizar(new Aula(Integer.MAX_VALUE, "B", "1", 30)), "ya no existe");
        comprobar(aulas.buscar("B2-205").size() == 1, "Debe buscar aulas por edificio y número juntos.");

        ConceptoPago concepto = new ConceptoPago(0, "Cuota_%! O'Connor", BigDecimal.ZERO);
        conceptos.guardar(concepto);
        ConceptoPago mismoNombre = new ConceptoPago(0, "Cuota_%! O'Connor", BigDecimal.TEN);
        conceptos.guardar(mismoNombre);
        comprobar(concepto.getId() > 0 && concepto.getId() != mismoNombre.getId()
                && conceptos.buscar("%").size() == 2, "Debe permitir las descripciones repetidas que admite el esquema.");
        Alumno alumno = new AlumnoDAOImpl().listar().get(0);
        Pago historico = new Pago(0, alumno, concepto, new BigDecimal("45.25"), LocalDate.of(2026, 8, 18));
        pagos.guardar(historico);
        ConceptoPago conceptoEditado = new ConceptoPago(concepto.getId(), "Cuota Editada", new BigDecimal("99999999.99"));
        conceptos.actualizar(conceptoEditado);
        conceptos.actualizar(conceptoEditado);
        Pago pagoLeido = pagos.listar().get(0);
        comprobar(pagoLeido.getId() == historico.getId()
                && pagoLeido.getConcepto().getId() == concepto.getId()
                && pagoLeido.getConcepto().getMontoBase().compareTo(new BigDecimal("99999999.99")) == 0
                && pagoLeido.getMonto().compareTo(new BigDecimal("45.25")) == 0, "Cambiar el concepto debe conservar el importe recibido.");
        for (String monto : new String[]{"-1", "100000000", "1.234"}) {
            rechazo(() -> conceptos.guardar(new ConceptoPago(0, "Inválido", new BigDecimal(monto))), "monto");
        }
        rechazo(() -> conceptos.guardar(new ConceptoPago(0, " ", BigDecimal.ONE)), "descripción");
        rechazo(() -> conceptos.guardar(new ConceptoPago(0, "Sin monto", null)), "monto");
        rechazo(() -> conceptos.actualizar(new ConceptoPago(Integer.MAX_VALUE, "No existe", BigDecimal.ONE)), "ya no existe");

        departamentos.actualizar(new Departamento(base.getProfesor().getDepartamento().getId(), "Sistemas Actualizado"));
        comprobar(new ProfesorDAOImpl().listar().get(0).getDepartamento().getNombre().equals("Sistemas Actualizado"),
                "Renombrar un departamento debe conservar la referencia del profesor.");
        for (String filtro : new String[]{"' OR 1=1 --"}) {
            comprobar(departamentos.buscar(filtro).isEmpty() && periodos.buscar(filtro).isEmpty()
                    && aulas.buscar(filtro).isEmpty() && conceptos.buscar(filtro).isEmpty(), "Debe parametrizar todas las búsquedas.");
        }
        comprobar(departamentos.buscar(null).size() == departamentos.listar().size()
                && periodos.buscar(null).size() == periodos.listar().size()
                && aulas.buscar(null).size() == aulas.listar().size()
                && conceptos.buscar(null).size() == conceptos.listar().size(), "Debe listar sin filtro en los cuatro catálogos.");
        System.out.println("DAO verificados: cuatro catálogos, búsquedas, altas, edición, duplicados, validaciones y referencias existentes.");

        Aula aulaConcurrente = new Aula(0, "Concurrente", "1", 40);
        aulas.guardar(aulaConcurrente);
        Grupo grupoConcurrente = new Grupo(0, base.getMateria(), base.getProfesor(), base.getPeriodo(), aulaConcurrente, 10);
        grupos.guardar(grupoConcurrente);
        List<String> resultados = competir(List.of(
                () -> aulas.actualizar(new Aula(aulaConcurrente.getId(), "Concurrente", "1", 15)),
                () -> grupos.actualizar(new Grupo(grupoConcurrente.getId(), base.getMateria(), base.getProfesor(),
                        base.getPeriodo(), aulaConcurrente, 20))));
        comprobar(resultados.stream().filter("OK"::equals).count() == 1
                && grupoActual(grupoConcurrente.getId()).getCupo() <= aulaActual(aulaConcurrente.getId()).getCapacidad(),
                "Editar el aula y el grupo al mismo tiempo debe conservar capacidad suficiente.");
        System.out.println("Transacción de aulas verificada frente a un cambio concurrente de cupo.");

        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            enFx(() -> {
                Stage principal = new Stage();
                new App().start(principal);
                principal.setHeight(450);
                return null;
            });
            esperar(() -> enFx(() -> ((ScrollPane) ventana("Sistema Escolar").getScene().getRoot()).getViewportBounds().getHeight() < 450));
            esperar(() -> enFx(() -> {
                ScrollPane menu = (ScrollPane) ventana("Sistema Escolar").getScene().getRoot();
                menu.setVvalue(1);
                menu.applyCss();
                menu.layout();
                var boton = menu.lookup("#botonCatalogos");
                var limites = boton.localToScene(boton.getBoundsInLocal());
                var viewport = menu.lookup(".viewport");
                var visibles = viewport.localToScene(viewport.getBoundsInLocal());
                return limites.getMinY() >= visibles.getMinY() && limites.getMaxY() <= visibles.getMaxY();
            }));
            enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonCatalogos")).fire();
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonCatalogos")).fire();
                comprobar(Window.getWindows().stream().filter(w -> w instanceof Stage
                        && ((Stage) w).getTitle().equals("Catálogos")).count() == 1, "Debe abrir una sola ventana.");
                pestanas = (TabPane) ventana("Catálogos").getScene().getRoot();
                vista = (Parent) pestanas.getTabs().get(0).getContent();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> tabla("tablaDepartamentos").getItems().size()) == departamentos.listar().size(),
                    "Debe listar departamentos desde la ventana.");
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("nombre"), "Debe exigir un nombre.");
                texto("campoNombre").setText("X".repeat(121));
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("120"), "Debe validar la longitud del nombre.");
                texto("campoNombre").setText("Depto UI");
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Departamento deptoUI = departamentos.buscar("Depto UI").get(0);
            comprobar(departamentos.buscar("Depto UI").size() == 1, "Debe crear una sola vez.");
            enFx(() -> {
                seleccionar("tablaDepartamentos", item -> ((Departamento) item).getId() == deptoUI.getId());
                comprobar(texto("campoNombre").getText().equals("Depto UI"), "Debe cargar el nombre.");
                texto("campoNombre").setText("Depto UI Editado");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(departamentos.buscar("Depto UI Editado").get(0).getId() == deptoUI.getId(), "Debe editar conservando el ID.");
            enFx(() -> {
                texto("campoNombre").setText("Depto UI Editado");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("Ya existe") && departamentos.buscar("Depto UI Editado").size() == 1,
                    "Debe rechazar un nombre duplicado desde la ventana.");
            buscar("UI Editado");
            comprobar(enFx(() -> tabla("tablaDepartamentos").getItems().size()) == 1, "Debe buscar departamentos.");
            buscar("sin coincidencias");
            comprobar(enFx(() -> tabla("tablaDepartamentos").getItems().isEmpty()), "Debe manejar resultados vacíos.");
            buscar("");

            abrirPestana(1);
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("nombre"), "Debe exigir nombre de periodo.");
                texto("campoNombre").setText("Periodo UI");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("Selecciona fechas"), "Debe exigir las dos fechas.");
                fecha("fechaInicio").getEditor().setText("incorrecta");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("fechas válidas"), "Debe validar la fecha escrita.");
                escribirFecha("fechaInicio", LocalDate.of(2030, 1, 10));
                escribirFecha("fechaFin", LocalDate.of(2030, 1, 9));
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("posterior"), "Debe validar el orden de fechas.");
                escribirFecha("fechaFin", LocalDate.of(2030, 6, 30));
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Periodo periodoUI = periodos.buscar("Periodo UI").get(0);
            comprobar(periodos.buscar("Periodo UI").size() == 1, "Debe dar de alta un solo periodo.");
            enFx(() -> {
                seleccionar("tablaPeriodos", item -> ((Periodo) item).getId() == periodoUI.getId());
                comprobar(fecha("fechaInicio").getValue().equals(LocalDate.of(2030, 1, 10)), "Debe cargar la fecha inicial.");
                texto("campoNombre").setText("Periodo UI Editado");
                escribirFecha("fechaInicio", LocalDate.of(2031, 1, 1));
                escribirFecha("fechaFin", LocalDate.of(2031, 6, 30));
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Periodo periodoUIEditado = periodos.buscar("Periodo UI Editado").get(0);
            comprobar(periodoUIEditado.getId() == periodoUI.getId()
                    && periodoUIEditado.getInicio().equals(LocalDate.of(2031, 1, 1))
                    && periodoUIEditado.getFin().equals(LocalDate.of(2031, 6, 30)), "Debe persistir los tres campos del periodo.");
            enFx(() -> {
                texto("campoNombre").setText("Periodo UI Editado");
                escribirFecha("fechaInicio", LocalDate.of(2031, 1, 1));
                escribirFecha("fechaFin", LocalDate.of(2031, 6, 30));
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("Ya existe"), "Debe informar el periodo duplicado.");
            buscar("2031-01");
            comprobar(enFx(() -> tabla("tablaPeriodos").getItems().size()) == 1, "Debe buscar periodos por fecha.");
            buscar("");

            abrirPestana(2);
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("edificio"), "Debe validar ubicación de aula.");
                texto("campoEdificio").setText("UI");
                texto("campoNumero").setText("01");
                texto("campoCapacidad").setText("muchos");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entero"), "Debe exigir capacidad entera.");
                texto("campoCapacidad").setText("0");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entre 1 y 65535"), "Debe exigir capacidad positiva.");
                texto("campoCapacidad").setText("20");
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Aula aulaUI = aulas.buscar("UI-01").get(0);
            comprobar(aulas.buscar("UI-01").size() == 1, "Debe crear una sola aula.");
            enFx(() -> {
                seleccionar("tablaAulas", item -> ((Aula) item).getId() == aulaUI.getId());
                comprobar(texto("campoCapacidad").getText().equals("20"), "Debe cargar capacidad del aula.");
                texto("campoEdificio").setText("UIEditado");
                texto("campoNumero").setText("02");
                texto("campoCapacidad").setText("25");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            Aula aulaUIEditada = aulaActual(aulaUI.getId());
            comprobar(aulaUIEditada.getEdificio().equals("UIEditado") && aulaUIEditada.getNumero().equals("02")
                    && aulaUIEditada.getCapacidad() == 25, "Debe editar los tres campos del aula.");
            enFx(() -> {
                texto("campoEdificio").setText("UIEditado");
                texto("campoNumero").setText("02");
                texto("campoCapacidad").setText("25");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("Ya existe"), "Debe rechazar la ubicación duplicada.");
            enFx(() -> {
                seleccionar("tablaAulas", item -> ((Aula) item).getId() == aula.getId());
                texto("campoCapacidad").setText("19");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("cupo") && aulaActual(aula.getId()).getCapacidad() == 25,
                    "Debe informar la protección de cupos desde la ventana.");
            buscar("UIEditado-02");
            comprobar(enFx(() -> tabla("tablaAulas").getItems().size()) == 1, "Debe buscar por ubicación completa.");
            buscar("");

            abrirPestana(3);
            enFx(() -> {
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("descripción"), "Debe exigir descripción.");
                texto("campoDescripcion").setText("Concepto UI");
                texto("campoMontoBase").setText("importe");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("numérico"), "Debe exigir importe numérico.");
                texto("campoMontoBase").setText("-1");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("entre 0"), "Debe validar monto no negativo.");
                texto("campoMontoBase").setText("100000000");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("99999999.99"), "Debe validar el máximo.");
                texto("campoMontoBase").setText("1.234");
                boton("botonGuardar").fire();
                comprobar(mensaje().contains("dos decimales"), "Debe validar precisión.");
                texto("campoMontoBase").setText("125,50");
                boton("botonGuardar").fire();
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            ConceptoPago conceptoUI = conceptos.buscar("Concepto UI").get(0);
            comprobar(conceptos.buscar("Concepto UI").size() == 1
                    && conceptoUI.getMontoBase().compareTo(new BigDecimal("125.50")) == 0, "Debe guardar un solo concepto.");
            enFx(() -> {
                seleccionar("tablaConceptos", item -> ((ConceptoPago) item).getId() == conceptoUI.getId());
                comprobar(texto("campoMontoBase").getText().equals("125.50"), "Debe cargar el importe del concepto.");
                texto("campoDescripcion").setText("Concepto UI Editado");
                texto("campoMontoBase").setText("250.75");
                boton("botonGuardar").fire();
                return null;
            });
            esperarDisponible();
            ConceptoPago conceptoUIEditado = conceptos.buscar("Concepto UI Editado").get(0);
            comprobar(conceptoUIEditado.getId() == conceptoUI.getId()
                    && conceptoUIEditado.getMontoBase().compareTo(new BigDecimal("250.75")) == 0,
                    "Debe editar descripción e importe conservando el ID.");
            buscar("UI Editado");
            comprobar(enFx(() -> tabla("tablaConceptos").getItems().size()) == 1, "Debe buscar conceptos.");
            buscar("");

            Path ruta = Path.of("target/classes/config.properties");
            String config = Files.readString(ruta);
            enFx(() -> {
                boton("botonNuevo").fire();
                comprobar(texto("campoDescripcion").getText().isBlank() && texto("campoMontoBase").getText().isBlank(),
                        "Nuevo debe limpiar el formulario.");
                texto("campoDescripcion").setText("Concepto Recuperado");
                texto("campoMontoBase").setText("80.25");
                return null;
            });
            Files.writeString(ruta, config.replace("db.usuario=root", "db.usuario=usuario_inexistente"));
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(enFx(() -> estado()).contains("No se pudo completar")
                    && enFx(() -> texto("campoDescripcion").getText()).equals("Concepto Recuperado")
                    && enFx(() -> texto("campoMontoBase").getText()).equals("80.25"), "El error debe conservar el formulario.");
            Files.writeString(ruta, config);
            comprobar(conceptos.buscar("Concepto Recuperado").isEmpty(), "El error no debe dejar datos parciales.");
            enFx(() -> { boton("botonGuardar").fire(); return null; });
            esperarDisponible();
            comprobar(conceptos.buscar("Concepto Recuperado").size() == 1, "Debe permitir reintentar una sola alta.");
            System.out.println("JavaFX verificado en las cuatro pestañas: listado, búsqueda, altas, edición, validaciones y recuperación.");

            Parent profesoresVista = enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonProfesores")).fire();
                return ventana("Profesores").getScene().getRoot();
            });
            esperar(() -> enFx(() -> !profesoresVista.lookup("#contenido").isDisabled()));
            comprobar(enFx(() -> ((ComboBox<?>) profesoresVista.lookup("#comboDepartamento")).getItems().stream()
                    .anyMatch(item -> ((Departamento) item).getId() == deptoUI.getId())),
                    "Profesores debe ofrecer el nuevo departamento.");
            TabPane academico = enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonAcademico")).fire();
                return (TabPane) ventana("Carreras y materias").getScene().getRoot();
            });
            Parent materiasVista = enFx(() -> {
                academico.getSelectionModel().select(1);
                return (Parent) academico.getTabs().get(1).getContent();
            });
            esperar(() -> enFx(() -> !materiasVista.lookup("#contenido").isDisabled()));
            comprobar(enFx(() -> ((ComboBox<?>) materiasVista.lookup("#comboDepartamento")).getItems().stream()
                    .anyMatch(item -> ((Departamento) item).getId() == deptoUI.getId())),
                    "Materias debe ofrecer el nuevo departamento.");
            TabPane gruposPane = enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonGruposHorarios")).fire();
                return (TabPane) ventana("Grupos y horarios").getScene().getRoot();
            });
            Parent gruposVista = enFx(() -> (Parent) gruposPane.getTabs().get(0).getContent());
            esperar(() -> enFx(() -> !gruposVista.lookup("#contenido").isDisabled()));
            comprobar(enFx(() -> ((ComboBox<?>) gruposVista.lookup("#comboPeriodo")).getItems().stream()
                    .anyMatch(item -> ((Periodo) item).getId() == periodoUI.getId()
                            && ((Periodo) item).getNombre().equals("Periodo UI Editado")))
                    && enFx(() -> ((ComboBox<?>) gruposVista.lookup("#comboAula")).getItems().stream()
                    .anyMatch(item -> ((Aula) item).getId() == aulaUI.getId()
                            && ((Aula) item).getEdificio().equals("UIEditado"))),
                    "Grupos debe ofrecer periodos y aulas actualizados.");
            Parent pagosVista = enFx(() -> {
                ((Button) ventana("Sistema Escolar").getScene().lookup("#botonPagos")).fire();
                return ventana("Pagos").getScene().getRoot();
            });
            esperar(() -> enFx(() -> !pagosVista.lookup("#contenido").isDisabled()));
            enFx(() -> {
                @SuppressWarnings("unchecked")
                TableView<Pago> tablaPagos = (TableView<Pago>) pagosVista.lookup("#tablaPagos");
                tablaPagos.getSelectionModel().select(tablaPagos.getItems().stream()
                        .filter(p -> p.getId() == historico.getId()).findFirst().orElseThrow());
                comprobar(((TextField) pagosVista.lookup("#campoMonto")).getText().equals("45.25"),
                        "El formulario de pagos debe cargar el importe recibido después del cambio de tarifa.");
                @SuppressWarnings("unchecked")
                ComboBox<ConceptoPago> combo = (ComboBox<ConceptoPago>) pagosVista.lookup("#comboConcepto");
                combo.setValue(combo.getItems().stream().filter(c -> c.getId() == conceptoUI.getId()).findFirst().orElseThrow());
                comprobar(((TextField) pagosVista.lookup("#campoMonto")).getText().equals("250.75"),
                        "Pagos debe proponer el nuevo monto base del concepto.");
                return null;
            });
            comprobar(pagos.listar().get(0).getMonto().compareTo(new BigDecimal("45.25")) == 0,
                    "Las consultas y selecciones de catálogo no deben alterar pagos existentes.");
            System.out.println("Integración verificada con profesores, materias, grupos y pagos, conservando importes históricos.");
        } finally {
            enFx(() -> {
                for (Window ventana : Window.getWindows().toArray(Window[]::new)) {
                    ventana.hide();
                }
                return null;
            });
            Platform.exit();
        }
        System.out.println("CATÁLOGOS VERIFICADOS CON MYSQL.");
    }

    private static Aula aulaActual(int id) throws SQLException {
        return aulas.listar().stream().filter(a -> a.getId() == id).findFirst().orElseThrow();
    }

    private static Grupo grupoActual(int id) throws SQLException {
        return grupos.listar().stream().filter(g -> g.getId() == id).findFirst().orElseThrow();
    }

    private static List<String> competir(List<Operacion> operaciones) throws Exception {
        ExecutorService ejecutor = Executors.newFixedThreadPool(operaciones.size());
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            List<Future<String>> resultados = new ArrayList<>();
            for (Operacion operacion : operaciones) {
                resultados.add(ejecutor.submit(() -> {
                    inicio.await(20, TimeUnit.SECONDS);
                    try {
                        operacion.ejecutar();
                        return "OK";
                    } catch (IllegalArgumentException esperado) {
                        return esperado.getMessage();
                    }
                }));
            }
            inicio.countDown();
            List<String> mensajes = new ArrayList<>();
            for (Future<String> resultado : resultados) {
                mensajes.add(resultado.get(30, TimeUnit.SECONDS));
            }
            return mensajes;
        } finally {
            inicio.countDown();
            ejecutor.shutdownNow();
        }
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

    private static void seleccionar(String id, Predicate<Object> filtro) {
        TableView<Object> tabla = tabla(id);
        tabla.getSelectionModel().select(tabla.getItems().stream().filter(filtro).findFirst().orElseThrow());
    }

    private static void escribirFecha(String id, LocalDate valor) {
        DatePicker control = fecha(id);
        control.setValue(valor);
        control.getEditor().setText(control.getConverter().toString(valor));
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

    private static DatePicker fecha(String id) {
        return (DatePicker) vista.lookup("#" + id);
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
