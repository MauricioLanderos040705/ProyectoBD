package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.dao.CalificacionDAO;
import com.escuela.dao.InscripcionDAO;
import com.escuela.dao.impl.CalificacionDAOImpl;
import com.escuela.dao.impl.InscripcionDAOImpl;
import com.escuela.model.Calificacion;
import com.escuela.model.Inscripcion;
import com.escuela.util.TareasBD;
import com.escuela.util.Dialogos;
import java.math.BigDecimal;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class CalificacionesController {

    private final CalificacionDAO calificacionDAO = new CalificacionDAOImpl();
    private final InscripcionDAO inscripcionDAO = new InscripcionDAOImpl();
    private TareasBD tareas;
    private int calificacionId;

    @FXML private VBox contenido;
    @FXML private TableView<Calificacion> tablaCalificaciones;
    @FXML private TableColumn<Calificacion, Number> columnaId;
    @FXML private TableColumn<Calificacion, Number> columnaInscripcion;
    @FXML private TableColumn<Calificacion, String> columnaAlumno;
    @FXML private TableColumn<Calificacion, Number> columnaGrupo;
    @FXML private TableColumn<Calificacion, String> columnaMateria;
    @FXML private TableColumn<Calificacion, Number> columnaParcial;
    @FXML private TableColumn<Calificacion, BigDecimal> columnaNota;
    @FXML private TextField campoBusqueda;
    @FXML private ComboBox<Inscripcion> comboInscripcion;
    @FXML private TextField campoParcial;
    @FXML private TextField campoNota;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaCalificaciones.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaInscripcion.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getInscripcion().getId()));
        columnaAlumno.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getInscripcion().getAlumno().toString()));
        columnaGrupo.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getInscripcion().getGrupo().getId()));
        columnaMateria.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getInscripcion().getGrupo().getMateria().getNombre()));
        columnaParcial.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getParcial()));
        columnaNota.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getNota()));
        tablaCalificaciones.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaCalificaciones.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, calificacion) -> {
            if (calificacion != null) {
                calificacionId = calificacion.getId();
                comboInscripcion.setValue(comboInscripcion.getItems().stream()
                        .filter(item -> item.getId() == calificacion.getInscripcion().getId()).findFirst().orElse(null));
                campoParcial.setText(String.valueOf(calificacion.getParcial()));
                campoNota.setText(calificacion.getNota().toPlainString());
                tituloFormulario.setText("Editar calificación #" + calificacionId);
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
        tareas.ejecutar(() -> calificacionDAO.buscar(filtro), calificaciones -> {
            tablaCalificaciones.getItems().setAll(calificaciones);
            estado.setText(calificaciones.size() + " calificación(es) encontrada(s).");
            if (comboInscripcion.getItems().isEmpty()) {
                estado.setText("Registra inscripciones para capturar calificaciones.");
            }
        }, "Buscando calificaciones...");
    }

    @FXML
    private void nuevo() {
        calificacionId = 0;
        tablaCalificaciones.getSelectionModel().clearSelection();
        comboInscripcion.getSelectionModel().clearSelection();
        campoParcial.clear();
        campoNota.clear();
        tituloFormulario.setText("Nueva calificación");
        botonGuardar.setText("Guardar calificación");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        if (comboInscripcion.getValue() == null) {
            mensajeFormulario.setText("Selecciona una inscripción.");
            return;
        }
        int parcial;
        BigDecimal nota;
        try {
            parcial = Integer.parseInt(campoParcial.getText().trim());
        } catch (NumberFormatException e) {
            mensajeFormulario.setText("El parcial debe ser un número entero.");
            return;
        }
        if (parcial < 1 || parcial > 255) {
            mensajeFormulario.setText("El parcial debe estar entre 1 y 255.");
            return;
        }
        try {
            nota = new BigDecimal(campoNota.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            mensajeFormulario.setText("Escribe una nota numérica.");
            return;
        }
        if (nota.compareTo(BigDecimal.ZERO) < 0 || nota.compareTo(BigDecimal.TEN) > 0) {
            mensajeFormulario.setText("La nota debe estar entre 0 y 10.");
            return;
        }
        if (nota.stripTrailingZeros().scale() > 2) {
            mensajeFormulario.setText("La nota admite hasta dos decimales.");
            return;
        }

        Calificacion calificacion = new Calificacion(calificacionId, comboInscripcion.getValue(), parcial, nota);
        tareas.ejecutar(() -> {
            if (calificacion.getId() == 0) {
                calificacionDAO.guardar(calificacion);
            } else {
                calificacionDAO.actualizar(calificacion);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Calificación guardada correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando calificación...");
    }

    @FXML
    private void eliminar() {
        Calificacion seleccionado = tablaCalificaciones.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Calificación #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            calificacionDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
