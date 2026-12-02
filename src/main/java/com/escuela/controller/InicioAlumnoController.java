package com.escuela.controller;

import com.escuela.ui.EstilosTabla;

import com.escuela.dao.PortalAlumnoDAO;
import com.escuela.dao.impl.PortalAlumnoDAOImpl;
import com.escuela.model.Grupo;
import com.escuela.model.Horario;
import com.escuela.model.MateriaCargada;
import com.escuela.model.PlanEstudios;
import com.escuela.model.Profesor;
import com.escuela.model.Usuario;
import com.escuela.util.Sesion;
import com.escuela.util.TareasBD;
import com.escuela.util.Ventanas;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class InicioAlumnoController {

    private final PortalAlumnoDAO portalDAO = new PortalAlumnoDAOImpl();
    private TareasBD tareas;

    @FXML private VBox contenido;
    @FXML private Label saludo;
    @FXML private Label identificacion;
    @FXML private Label carrera;
    @FXML private Label estado;
    @FXML private TableView<PlanEstudios> tablaMaterias;
    @FXML private TableColumn<PlanEstudios, Number> materiaId;
    @FXML private TableColumn<PlanEstudios, String> materiaNombre;
    @FXML private TableColumn<PlanEstudios, Number> materiaSemestre;
    @FXML private TableColumn<PlanEstudios, Number> materiaCreditos;
    @FXML private TableColumn<PlanEstudios, String> materiaDepartamento;
    @FXML private TableView<Profesor> tablaProfesores;
    @FXML private TableColumn<Profesor, Number> profesorId;
    @FXML private TableColumn<Profesor, String> profesorNombre;
    @FXML private TableColumn<Profesor, String> profesorCorreo;
    @FXML private TableColumn<Profesor, String> profesorDepartamento;
    @FXML private TableView<Grupo> tablaGrupos;
    @FXML private TableColumn<Grupo, Number> grupoId;
    @FXML private TableColumn<Grupo, String> grupoMateria;
    @FXML private TableColumn<Grupo, String> grupoProfesor;
    @FXML private TableColumn<Grupo, String> grupoPeriodo;
    @FXML private TableColumn<Grupo, String> grupoAula;
    @FXML private TableColumn<Grupo, Number> grupoCupo;
    @FXML private TableView<Horario> tablaHorarios;
    @FXML private TableColumn<Horario, Number> horarioGrupo;
    @FXML private TableColumn<Horario, String> horarioMateria;
    @FXML private TableColumn<Horario, String> horarioPeriodo;
    @FXML private TableColumn<Horario, String> horarioAula;
    @FXML private TableColumn<Horario, String> horarioDia;
    @FXML private TableColumn<Horario, LocalTime> horarioInicio;
    @FXML private TableColumn<Horario, LocalTime> horarioFin;
    @FXML private TableView<MateriaCargada> tablaCargadas;
    @FXML private TableColumn<MateriaCargada, Number> cargadaId;
    @FXML private TableColumn<MateriaCargada, Number> cargadaGrupo;
    @FXML private TableColumn<MateriaCargada, String> cargadaMateria;
    @FXML private TableColumn<MateriaCargada, String> cargadaProfesor;
    @FXML private TableColumn<MateriaCargada, String> cargadaPeriodo;
    @FXML private TableColumn<MateriaCargada, LocalDate> cargadaFecha;
    @FXML private TableView<MateriaCargada> tablaCalificaciones;
    @FXML private TableColumn<MateriaCargada, Number> calificacionGrupo;
    @FXML private TableColumn<MateriaCargada, String> calificacionMateria;
    @FXML private TableColumn<MateriaCargada, String> calificacionPeriodo;
    @FXML private TableColumn<MateriaCargada, BigDecimal> calificacionParcial1;
    @FXML private TableColumn<MateriaCargada, BigDecimal> calificacionParcial2;
    @FXML private TableColumn<MateriaCargada, BigDecimal> calificacionParcial3;
    @FXML private TableColumn<MateriaCargada, BigDecimal> calificacionParcial4;
    @FXML private TableColumn<MateriaCargada, BigDecimal> calificacionPromedio;
    @FXML private TableColumn<MateriaCargada, String> calificacionEstado;

    @FXML
    private void initialize() {
        Sesion.exigirAlumno();
        Usuario usuario = Sesion.getUsuario();
        saludo.setText("Bienvenido, " + usuario.getAlumnoNombre());
        identificacion.setText("Usuario: " + usuario.getNombreUsuario() + " / ID de alumno: " + usuario.getAlumnoId());
        tareas = new TareasBD(contenido, estado);
        materiaId.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getMateria().getId()));
        materiaNombre.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getMateria().getNombre()));
        materiaSemestre.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getSemestre()));
        materiaCreditos.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getMateria().getCreditos()));
        materiaDepartamento.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getMateria().getDepartamento().getNombre()));
        profesorId.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getId()));
        profesorNombre.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getNombre() + " " + f.getValue().getApellidos()));
        profesorCorreo.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getCorreo()));
        profesorDepartamento.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getDepartamento().getNombre()));
        grupoId.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getId()));
        grupoMateria.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getMateria().getNombre()));
        grupoProfesor.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getProfesor().toString()));
        grupoPeriodo.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getPeriodo().getNombre()));
        grupoAula.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getAula().toString()));
        grupoCupo.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getCupo()));
        horarioGrupo.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getGrupo().getId()));
        horarioMateria.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getGrupo().getMateria().getNombre()));
        horarioPeriodo.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getGrupo().getPeriodo().getNombre()));
        horarioAula.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getGrupo().getAula().toString()));
        horarioDia.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getNombreDia()));
        horarioInicio.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getHoraInicio()));
        horarioFin.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getHoraFin()));
        cargadaId.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getInscripcion().getId()));
        cargadaGrupo.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getInscripcion().getGrupo().getId()));
        cargadaMateria.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getInscripcion().getGrupo().getMateria().getNombre()));
        cargadaProfesor.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getInscripcion().getGrupo().getProfesor().toString()));
        cargadaPeriodo.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getInscripcion().getGrupo().getPeriodo().getNombre()));
        cargadaFecha.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getInscripcion().getFecha()));
        calificacionGrupo.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getInscripcion().getGrupo().getId()));
        calificacionMateria.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getInscripcion().getGrupo().getMateria().getNombre()));
        calificacionPeriodo.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getInscripcion().getGrupo().getPeriodo().getNombre()));
        calificacionParcial1.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getCalificaciones().getParcial1()));
        calificacionParcial2.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getCalificaciones().getParcial2()));
        calificacionParcial3.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getCalificaciones().getParcial3()));
        calificacionParcial4.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getCalificaciones().getParcial4()));
        calificacionPromedio.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getCalificaciones().getPromedio()));
        calificacionEstado.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getCalificaciones().getEstado()));
        EstilosTabla.mostrarEstado(calificacionEstado);
        tablaMaterias.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaProfesores.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaGrupos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaHorarios.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaCargadas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaCalificaciones.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        actualizar();
    }

    @FXML
    private void actualizar() {
        Sesion.exigirAlumno();
        tablaMaterias.getItems().clear();
        tablaProfesores.getItems().clear();
        tablaGrupos.getItems().clear();
        tablaHorarios.getItems().clear();
        tablaCargadas.getItems().clear();
        tablaCalificaciones.getItems().clear();
        carrera.setText("Consultando carrera...");
        tareas.ejecutar(() -> portalDAO.obtenerDatos(), datos -> {
            saludo.setText("Bienvenido, " + datos.getAlumno().getNombre() + " " + datos.getAlumno().getApellidos());
            carrera.setText("Carrera: " + datos.getAlumno().getCarrera().getNombre());
            tablaMaterias.getItems().setAll(datos.getMaterias());
            tablaProfesores.getItems().setAll(datos.getProfesores());
            tablaGrupos.getItems().setAll(datos.getGrupos());
            tablaHorarios.getItems().setAll(datos.getHorarios());
            tablaCargadas.getItems().setAll(datos.getCargadas());
            tablaCalificaciones.getItems().setAll(datos.getCargadas());
            estado.setText("Información actualizada. " + datos.getMaterias().size() + " materias del plan y "
                    + datos.getCargadas().size() + " inscripciones de tu carrera.");
        }, "Cargando tu información académica...");
    }

    @FXML
    private void cerrarSesion() {
        try {
            Ventanas.cerrarSesion((Stage) saludo.getScene().getWindow());
        } catch (IOException e) {
            estado.setText("No se pudo abrir el inicio de sesión. Cierra la aplicación y vuelve a entrar.");
        }
    }
}
