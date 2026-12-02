package com.escuela.controller;

import com.escuela.ui.EstilosTabla;

import com.escuela.util.Sesion;

import com.escuela.dao.AlumnoDAO;
import com.escuela.dao.GrupoDAO;
import com.escuela.dao.PeriodoDAO;
import com.escuela.dao.ReporteDAO;
import com.escuela.dao.impl.AlumnoDAOImpl;
import com.escuela.dao.impl.GrupoDAOImpl;
import com.escuela.dao.impl.PeriodoDAOImpl;
import com.escuela.dao.impl.ReporteDAOImpl;
import com.escuela.model.Alumno;
import com.escuela.model.AlumnoGrupo;
import com.escuela.model.FilaBoleta;
import com.escuela.model.Grupo;
import com.escuela.model.PagoPendiente;
import com.escuela.model.Periodo;
import com.escuela.util.TareasBD;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

public class ReportesController {

    private final ReporteDAO reporteDAO = new ReporteDAOImpl();
    private final AlumnoDAO alumnoDAO = new AlumnoDAOImpl();
    private final PeriodoDAO periodoDAO = new PeriodoDAOImpl();
    private final GrupoDAO grupoDAO = new GrupoDAOImpl();
    private TareasBD tareas;

    @FXML private VBox contenido;
    @FXML private Label estado;
    @FXML private ComboBox<Alumno> comboAlumnoBoleta;
    @FXML private ComboBox<Periodo> comboPeriodo;
    @FXML private ComboBox<Grupo> comboGrupo;
    @FXML private ComboBox<Alumno> comboAlumnoPagos;
    @FXML private CheckBox todosAlumnos;
    @FXML private Label resumenBoleta;
    @FXML private Label resumenGrupo;
    @FXML private Label resumenPendientes;
    @FXML private TableView<FilaBoleta> tablaBoleta;
    @FXML private TableColumn<FilaBoleta, Number> boletaGrupo;
    @FXML private TableColumn<FilaBoleta, String> boletaMateria;
    @FXML private TableColumn<FilaBoleta, BigDecimal> boletaParcial1;
    @FXML private TableColumn<FilaBoleta, BigDecimal> boletaParcial2;
    @FXML private TableColumn<FilaBoleta, BigDecimal> boletaParcial3;
    @FXML private TableColumn<FilaBoleta, BigDecimal> boletaParcial4;
    @FXML private TableColumn<FilaBoleta, BigDecimal> boletaPromedio;
    @FXML private TableColumn<FilaBoleta, String> boletaEstado;
    @FXML private TableView<AlumnoGrupo> tablaGrupo;
    @FXML private TableColumn<AlumnoGrupo, Number> grupoInscripcion;
    @FXML private TableColumn<AlumnoGrupo, Number> grupoAlumnoId;
    @FXML private TableColumn<AlumnoGrupo, String> grupoAlumno;
    @FXML private TableColumn<AlumnoGrupo, String> grupoCorreo;
    @FXML private TableColumn<AlumnoGrupo, String> grupoCarrera;
    @FXML private TableColumn<AlumnoGrupo, LocalDate> grupoFecha;
    @FXML private TableView<PagoPendiente> tablaPendientes;
    @FXML private TableColumn<PagoPendiente, Number> pendienteAlumnoId;
    @FXML private TableColumn<PagoPendiente, String> pendienteAlumno;
    @FXML private TableColumn<PagoPendiente, Number> pendienteConceptoId;
    @FXML private TableColumn<PagoPendiente, String> pendienteConcepto;
    @FXML private TableColumn<PagoPendiente, BigDecimal> pendienteBase;
    @FXML private TableColumn<PagoPendiente, BigDecimal> pendientePagado;
    @FXML private TableColumn<PagoPendiente, BigDecimal> pendienteSaldo;

    private record Catalogos(List<Alumno> alumnos, List<Periodo> periodos, List<Grupo> grupos) {
    }

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        tareas = new TareasBD(contenido, estado);
        boletaGrupo.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getGrupoId()));
        boletaMateria.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getMateria()));
        boletaParcial1.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getParcial1()));
        boletaParcial2.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getParcial2()));
        boletaParcial3.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getParcial3()));
        boletaParcial4.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getParcial4()));
        boletaPromedio.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getPromedio()));
        boletaEstado.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getEstado()));
        EstilosTabla.mostrarEstado(boletaEstado);
        grupoInscripcion.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getInscripcionId()));
        grupoAlumnoId.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getAlumnoId()));
        grupoAlumno.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getAlumno()));
        grupoCorreo.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getCorreo()));
        grupoCarrera.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getCarrera()));
        grupoFecha.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getFechaInscripcion()));
        pendienteAlumnoId.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getAlumnoId()));
        pendienteAlumno.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getAlumno()));
        pendienteConceptoId.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getConceptoId()));
        pendienteConcepto.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getConcepto()));
        pendienteBase.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getMontoBase()));
        pendientePagado.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getPagado()));
        pendienteSaldo.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getSaldo()));
        tablaBoleta.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaGrupo.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaPendientes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        comboAlumnoBoleta.valueProperty().addListener((p, anterior, actual) -> limpiarBoleta());
        comboPeriodo.valueProperty().addListener((p, anterior, actual) -> limpiarBoleta());
        comboGrupo.valueProperty().addListener((p, anterior, actual) -> limpiarGrupo());
        comboAlumnoPagos.disableProperty().bind(todosAlumnos.selectedProperty());
        comboAlumnoPagos.valueProperty().addListener((p, anterior, actual) -> limpiarPendientes());
        todosAlumnos.selectedProperty().addListener((p, anterior, actual) -> limpiarPendientes());
        recargar();
    }

    @FXML
    private void recargar() {
        tareas.ejecutar(() -> new Catalogos(alumnoDAO.listar(), periodoDAO.listar(), grupoDAO.listar()), datos -> {
            comboAlumnoBoleta.getItems().setAll(datos.alumnos());
            comboAlumnoPagos.getItems().setAll(datos.alumnos());
            comboPeriodo.getItems().setAll(datos.periodos());
            comboGrupo.getItems().setAll(datos.grupos());
            comboAlumnoBoleta.getSelectionModel().selectFirst();
            comboAlumnoPagos.getSelectionModel().selectFirst();
            comboPeriodo.getSelectionModel().selectFirst();
            comboGrupo.getSelectionModel().selectFirst();
            todosAlumnos.setSelected(true);
            limpiarBoleta();
            limpiarGrupo();
            limpiarPendientes();
            estado.setText("Catálogos actualizados. Selecciona los filtros y genera un reporte.");
        }, "Cargando alumnos, periodos y grupos...");
    }

    @FXML
    private void generarBoleta() {
        Alumno alumno = comboAlumnoBoleta.getValue();
        Periodo periodo = comboPeriodo.getValue();
        if (alumno == null || periodo == null) {
            estado.setText("Selecciona un alumno y un periodo.");
            return;
        }
        tareas.ejecutar(() -> reporteDAO.obtenerBoleta(alumno.getId(), periodo.getId()), filas -> {
            tablaBoleta.getItems().setAll(filas);
            resumenBoleta.setText("Boleta de " + alumno + " / " + periodo.getNombre());
            estado.setText(filas.isEmpty() ? "El alumno no tiene inscripciones en ese periodo." : "Boleta generada.");
        }, "Consultando boleta...");
    }

    @FXML
    private void generarListaGrupo() {
        Grupo grupo = comboGrupo.getValue();
        if (grupo == null) {
            estado.setText("Selecciona un grupo.");
            return;
        }
        tareas.ejecutar(() -> reporteDAO.obtenerListaGrupo(grupo.getId()), filas -> {
            tablaGrupo.getItems().setAll(filas);
            resumenGrupo.setText(grupo + " / Profesor: " + grupo.getProfesor()
                    + " / Aula: " + grupo.getAula() + " / Inscritos: " + filas.size());
            estado.setText(filas.isEmpty() ? "El grupo no tiene alumnos inscritos." : "Lista de grupo generada.");
        }, "Consultando lista de grupo...");
    }

    @FXML
    private void generarPendientes() {
        Alumno alumno = comboAlumnoPagos.getValue();
        boolean todos = todosAlumnos.isSelected();
        if (!todos && alumno == null) {
            estado.setText("Selecciona un alumno o marca Todos los alumnos.");
            return;
        }
        int alumnoId = todos ? 0 : alumno.getId();
        tareas.ejecutar(() -> reporteDAO.obtenerPagosPendientes(alumnoId), filas -> {
            tablaPendientes.getItems().setAll(filas);
            BigDecimal total = BigDecimal.ZERO;
            for (PagoPendiente fila : filas) {
                total = total.add(fila.getSaldo());
            }
            resumenPendientes.setText((todos ? "Todos los alumnos" : alumno.toString())
                    + " / Conceptos pendientes: " + filas.size() + " / Saldo total: " + total.setScale(2).toPlainString());
            estado.setText(filas.isEmpty() ? "No hay saldos pendientes para este filtro." : "Pagos pendientes generados.");
        }, "Consultando pagos pendientes...");
    }

    private void limpiarBoleta() {
        tablaBoleta.getItems().clear();
        resumenBoleta.setText("Selecciona alumno y periodo y pulsa Generar boleta.");
    }

    private void limpiarGrupo() {
        tablaGrupo.getItems().clear();
        resumenGrupo.setText("Selecciona un grupo y pulsa Generar lista.");
    }

    private void limpiarPendientes() {
        tablaPendientes.getItems().clear();
        resumenPendientes.setText("Elige todos los alumnos o un alumno y pulsa Consultar pendientes.");
    }
}
