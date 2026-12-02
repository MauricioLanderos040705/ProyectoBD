package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.dao.AsistenciaDAO;
import com.escuela.dao.InscripcionDAO;
import com.escuela.dao.impl.AsistenciaDAOImpl;
import com.escuela.dao.impl.InscripcionDAOImpl;
import com.escuela.model.Asistencia;
import com.escuela.model.Inscripcion;
import com.escuela.util.TareasBD;
import com.escuela.util.Dialogos;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class AsistenciasController {

    private final AsistenciaDAO asistenciaDAO = new AsistenciaDAOImpl();
    private final InscripcionDAO inscripcionDAO = new InscripcionDAOImpl();
    private TareasBD tareas;
    private int asistenciaId;

    @FXML private VBox contenido;
    @FXML private TableView<Asistencia> tablaAsistencias;
    @FXML private TableColumn<Asistencia, Number> columnaId;
    @FXML private TableColumn<Asistencia, Number> columnaInscripcion;
    @FXML private TableColumn<Asistencia, String> columnaAlumno;
    @FXML private TableColumn<Asistencia, Number> columnaGrupo;
    @FXML private TableColumn<Asistencia, String> columnaMateria;
    @FXML private TableColumn<Asistencia, LocalDate> columnaFecha;
    @FXML private TableColumn<Asistencia, String> columnaPresente;
    @FXML private TextField campoBusqueda;
    @FXML private ComboBox<Inscripcion> comboInscripcion;
    @FXML private DatePicker fechaAsistencia;
    @FXML private CheckBox casillaPresente;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaAsistencias.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaInscripcion.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getInscripcion().getId()));
        columnaAlumno.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getInscripcion().getAlumno().toString()));
        columnaGrupo.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getInscripcion().getGrupo().getId()));
        columnaMateria.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getInscripcion().getGrupo().getMateria().getNombre()));
        columnaFecha.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getFecha()));
        columnaPresente.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().isPresente() ? "Presente" : "Ausente"));
        tablaAsistencias.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaAsistencias.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, asistencia) -> {
            if (asistencia != null) {
                asistenciaId = asistencia.getId();
                comboInscripcion.setValue(comboInscripcion.getItems().stream()
                        .filter(item -> item.getId() == asistencia.getInscripcion().getId()).findFirst().orElse(null));
                establecerFecha(asistencia.getFecha());
                casillaPresente.setSelected(asistencia.isPresente());
                tituloFormulario.setText("Editar asistencia #" + asistenciaId);
                botonGuardar.setText("Guardar cambios");
                mensajeFormulario.setText("");
            }
        });
    }

    @FXML
    public void recargar() {
        tareas.ejecutar(() -> inscripcionDAO.listar(), inscripciones -> {
            nuevo();
            comboInscripcion.getItems().setAll(inscripciones);
            buscar();
        }, "Cargando inscripciones...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> asistenciaDAO.buscar(filtro), asistencias -> {
            tablaAsistencias.getItems().setAll(asistencias);
            estado.setText(asistencias.size() + " asistencia(s) encontrada(s).");
            if (comboInscripcion.getItems().isEmpty()) {
                estado.setText("Registra inscripciones para capturar asistencias.");
            }
        }, "Buscando asistencias...");
    }

    @FXML
    private void nuevo() {
        asistenciaId = 0;
        tablaAsistencias.getSelectionModel().clearSelection();
        comboInscripcion.getSelectionModel().clearSelection();
        establecerFecha(LocalDate.now());
        casillaPresente.setSelected(true);
        tituloFormulario.setText("Nueva asistencia");
        botonGuardar.setText("Guardar asistencia");
        mensajeFormulario.setText("");
    }

    private void establecerFecha(LocalDate fecha) {
        fechaAsistencia.setValue(fecha);
        fechaAsistencia.getEditor().setText(fechaAsistencia.getConverter().toString(fecha));
    }

    @FXML
    private void guardar() {
        if (comboInscripcion.getValue() == null) {
            mensajeFormulario.setText("Selecciona una inscripción.");
            return;
        }
        LocalDate fecha;
        try {
            fecha = fechaAsistencia.getConverter().fromString(fechaAsistencia.getEditor().getText());
        } catch (DateTimeParseException e) {
            mensajeFormulario.setText("Escribe una fecha válida.");
            return;
        }
        if (fecha == null || fecha.getYear() < 1000 || fecha.getYear() > 9999) {
            mensajeFormulario.setText("Selecciona una fecha con un año entre 1000 y 9999.");
            return;
        }

        Asistencia asistencia = new Asistencia(asistenciaId, comboInscripcion.getValue(), fecha, casillaPresente.isSelected());
        tareas.ejecutar(() -> {
            if (asistencia.getId() == 0) {
                asistenciaDAO.guardar(asistencia);
            } else {
                asistenciaDAO.actualizar(asistencia);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Asistencia guardada correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando asistencia...");
    }

    @FXML
    private void eliminar() {
        Asistencia seleccionado = tablaAsistencias.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Asistencia #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            asistenciaDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
