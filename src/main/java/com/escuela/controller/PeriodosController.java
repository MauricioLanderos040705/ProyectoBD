package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.dao.PeriodoDAO;
import com.escuela.dao.impl.PeriodoDAOImpl;
import com.escuela.model.Periodo;
import com.escuela.util.TareasBD;
import com.escuela.util.Dialogos;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class PeriodosController {

    private final PeriodoDAO periodoDAO = new PeriodoDAOImpl();
    private TareasBD tareas;
    private int periodoId;

    @FXML private VBox contenido;
    @FXML private TableView<Periodo> tablaPeriodos;
    @FXML private TableColumn<Periodo, Number> columnaId;
    @FXML private TableColumn<Periodo, String> columnaNombre;
    @FXML private TableColumn<Periodo, LocalDate> columnaInicio;
    @FXML private TableColumn<Periodo, LocalDate> columnaFin;
    @FXML private TextField campoBusqueda;
    @FXML private TextField campoNombre;
    @FXML private DatePicker fechaInicio;
    @FXML private DatePicker fechaFin;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaPeriodos.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaNombre.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getNombre()));
        columnaInicio.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getInicio()));
        columnaFin.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getFin()));
        tablaPeriodos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaPeriodos.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, periodo) -> {
            if (periodo != null) {
                periodoId = periodo.getId();
                campoNombre.setText(periodo.getNombre());
                fechaInicio.setValue(periodo.getInicio());
                fechaInicio.getEditor().setText(fechaInicio.getConverter().toString(periodo.getInicio()));
                fechaFin.setValue(periodo.getFin());
                fechaFin.getEditor().setText(fechaFin.getConverter().toString(periodo.getFin()));
                tituloFormulario.setText("Editar periodo #" + periodoId);
                botonGuardar.setText("Guardar cambios");
                mensajeFormulario.setText("");
            }
        });
    }

    @FXML
    public void recargar() {
        nuevo();
        buscar();
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> periodoDAO.buscar(filtro), periodos -> {
            tablaPeriodos.getItems().setAll(periodos);
            estado.setText(periodos.size() + " periodo(s) encontrado(s).");
        }, "Buscando periodos...");
    }

    @FXML
    private void nuevo() {
        periodoId = 0;
        tablaPeriodos.getSelectionModel().clearSelection();
        campoNombre.clear();
        fechaInicio.setValue(null);
        fechaInicio.getEditor().clear();
        fechaFin.setValue(null);
        fechaFin.getEditor().clear();
        tituloFormulario.setText("Nuevo periodo");
        botonGuardar.setText("Guardar periodo");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        String nombre = campoNombre.getText().trim();
        if (nombre.isBlank() || nombre.length() > 80) {
            mensajeFormulario.setText("Escribe un nombre de hasta 80 caracteres.");
            return;
        }
        LocalDate inicio;
        LocalDate fin;
        try {
            inicio = fechaInicio.getConverter().fromString(fechaInicio.getEditor().getText());
            fin = fechaFin.getConverter().fromString(fechaFin.getEditor().getText());
        } catch (DateTimeParseException e) {
            mensajeFormulario.setText("Escribe fechas válidas.");
            return;
        }
        if (inicio == null || fin == null || inicio.getYear() < 1000 || inicio.getYear() > 9999
                || fin.getYear() < 1000 || fin.getYear() > 9999) {
            mensajeFormulario.setText("Selecciona fechas con años entre 1000 y 9999.");
            return;
        }
        if (fin.isBefore(inicio)) {
            mensajeFormulario.setText("La fecha final debe ser igual o posterior a la inicial.");
            return;
        }

        Periodo periodo = new Periodo(periodoId, nombre, inicio, fin);
        tareas.ejecutar(() -> {
            if (periodo.getId() == 0) {
                periodoDAO.guardar(periodo);
            } else {
                periodoDAO.actualizar(periodo);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Periodo guardado correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando periodo...");
    }

    @FXML
    private void eliminar() {
        Periodo seleccionado = tablaPeriodos.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Periodo #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            periodoDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
