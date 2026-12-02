package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.dao.AlumnoDAO;
import com.escuela.dao.GrupoDAO;
import com.escuela.dao.InscripcionDAO;
import com.escuela.dao.impl.AlumnoDAOImpl;
import com.escuela.dao.impl.GrupoDAOImpl;
import com.escuela.dao.impl.InscripcionDAOImpl;
import com.escuela.model.Alumno;
import com.escuela.model.Grupo;
import com.escuela.model.Inscripcion;
import com.escuela.util.TareasBD;
import com.escuela.util.Dialogos;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class InscripcionesController {

    private final InscripcionDAO inscripcionDAO = new InscripcionDAOImpl();
    private final AlumnoDAO alumnoDAO = new AlumnoDAOImpl();
    private final GrupoDAO grupoDAO = new GrupoDAOImpl();
    private TareasBD tareas;
    private int inscripcionId;

    @FXML private VBox contenido;
    @FXML private TableView<Inscripcion> tablaInscripciones;
    @FXML private TableColumn<Inscripcion, Number> columnaId;
    @FXML private TableColumn<Inscripcion, String> columnaAlumno;
    @FXML private TableColumn<Inscripcion, Number> columnaGrupo;
    @FXML private TableColumn<Inscripcion, String> columnaMateria;
    @FXML private TableColumn<Inscripcion, String> columnaPeriodo;
    @FXML private TableColumn<Inscripcion, LocalDate> columnaFecha;
    @FXML private TextField campoBusqueda;
    @FXML private ComboBox<Alumno> comboAlumno;
    @FXML private ComboBox<Grupo> comboGrupo;
    @FXML private DatePicker fechaInscripcion;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    private record Catalogos(List<Alumno> alumnos, List<Grupo> grupos) {
    }

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaInscripciones.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaAlumno.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getAlumno().toString()));
        columnaGrupo.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getGrupo().getId()));
        columnaMateria.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getGrupo().getMateria().getNombre()));
        columnaPeriodo.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getGrupo().getPeriodo().getNombre()));
        columnaFecha.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getFecha()));
        tablaInscripciones.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaInscripciones.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, inscripcion) -> {
            if (inscripcion != null) {
                inscripcionId = inscripcion.getId();
                comboAlumno.setValue(comboAlumno.getItems().stream()
                        .filter(item -> item.getId() == inscripcion.getAlumno().getId()).findFirst().orElse(null));
                comboGrupo.setValue(comboGrupo.getItems().stream()
                        .filter(item -> item.getId() == inscripcion.getGrupo().getId()).findFirst().orElse(null));
                establecerFecha(inscripcion.getFecha());
                tituloFormulario.setText("Editar inscripción #" + inscripcionId);
                botonGuardar.setText("Guardar cambios");
                mensajeFormulario.setText("");
            }
        });
        recargar();
    }

    @FXML
    private void recargar() {
        tareas.ejecutar(() -> new Catalogos(alumnoDAO.listar(), grupoDAO.listar()), catalogos -> {
            nuevo();
            comboAlumno.getItems().setAll(catalogos.alumnos());
            comboGrupo.getItems().setAll(catalogos.grupos());
            buscar();
        }, "Cargando alumnos y grupos...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> inscripcionDAO.buscar(filtro), inscripciones -> {
            tablaInscripciones.getItems().setAll(inscripciones);
            estado.setText(inscripciones.size() + " inscripción(es) encontrada(s).");
            if (comboAlumno.getItems().isEmpty() || comboGrupo.getItems().isEmpty()) {
                estado.setText("Registra alumnos y grupos para crear inscripciones.");
            }
        }, "Buscando inscripciones...");
    }

    @FXML
    private void nuevo() {
        inscripcionId = 0;
        tablaInscripciones.getSelectionModel().clearSelection();
        comboAlumno.getSelectionModel().clearSelection();
        comboGrupo.getSelectionModel().clearSelection();
        establecerFecha(LocalDate.now());
        tituloFormulario.setText("Nueva inscripción");
        botonGuardar.setText("Guardar inscripción");
        mensajeFormulario.setText("");
    }

    private void establecerFecha(LocalDate fecha) {
        fechaInscripcion.setValue(fecha);
        fechaInscripcion.getEditor().setText(fechaInscripcion.getConverter().toString(fecha));
    }

    @FXML
    private void guardar() {
        if (comboAlumno.getValue() == null || comboGrupo.getValue() == null) {
            mensajeFormulario.setText("Selecciona un alumno y un grupo.");
            return;
        }
        LocalDate fecha;
        try {
            fecha = fechaInscripcion.getConverter().fromString(fechaInscripcion.getEditor().getText());
        } catch (DateTimeParseException e) {
            mensajeFormulario.setText("Escribe una fecha válida.");
            return;
        }
        if (fecha == null || fecha.getYear() < 1000 || fecha.getYear() > 9999) {
            mensajeFormulario.setText("Selecciona una fecha con un año entre 1000 y 9999.");
            return;
        }

        Inscripcion inscripcion = new Inscripcion(inscripcionId, comboAlumno.getValue(), comboGrupo.getValue(), fecha);
        tareas.ejecutar(() -> {
            if (inscripcion.getId() == 0) {
                inscripcionDAO.guardar(inscripcion);
            } else {
                inscripcionDAO.actualizar(inscripcion);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Inscripción guardada correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando inscripción...");
    }

    @FXML
    private void eliminar() {
        Inscripcion seleccionado = tablaInscripciones.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Inscripción #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            inscripcionDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
