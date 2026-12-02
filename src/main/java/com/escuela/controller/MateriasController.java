package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.util.Dialogos;
import com.escuela.dao.DepartamentoDAO;
import com.escuela.dao.MateriaDAO;
import com.escuela.dao.impl.DepartamentoDAOImpl;
import com.escuela.dao.impl.MateriaDAOImpl;
import com.escuela.model.Departamento;
import com.escuela.model.Materia;
import com.escuela.util.TareasBD;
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

public class MateriasController {

    private final MateriaDAO materiaDAO = new MateriaDAOImpl();
    private final DepartamentoDAO departamentoDAO = new DepartamentoDAOImpl();
    private TareasBD tareas;
    private int materiaId;

    @FXML private VBox contenido;
    @FXML private TableView<Materia> tablaMaterias;
    @FXML private TableColumn<Materia, Number> columnaId;
    @FXML private TableColumn<Materia, String> columnaNombre;
    @FXML private TableColumn<Materia, Number> columnaCreditos;
    @FXML private TableColumn<Materia, String> columnaDepartamento;
    @FXML private TextField campoBusqueda;
    @FXML private TextField campoNombre;
    @FXML private TextField campoCreditos;
    @FXML private ComboBox<Departamento> comboDepartamento;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaMaterias.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaNombre.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getNombre()));
        columnaCreditos.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getCreditos()));
        columnaDepartamento.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getDepartamento().getNombre()));
        tablaMaterias.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaMaterias.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, materia) -> {
            if (materia != null) {
                materiaId = materia.getId();
                campoNombre.setText(materia.getNombre());
                campoCreditos.setText(String.valueOf(materia.getCreditos()));
                Departamento departamento = comboDepartamento.getItems().stream()
                        .filter(item -> item.getId() == materia.getDepartamento().getId())
                        .findFirst().orElse(null);
                comboDepartamento.setValue(departamento);
                tituloFormulario.setText("Editar materia #" + materiaId);
                botonGuardar.setText("Guardar cambios");
                mensajeFormulario.setText("");
            }
        });
    }

    @FXML
    public void recargar() {
        tareas.ejecutar(() -> departamentoDAO.listar(), departamentos -> {
            nuevo();
            comboDepartamento.getItems().setAll(departamentos);
            buscar();
        }, "Cargando departamentos...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> materiaDAO.buscar(filtro), materias -> {
            tablaMaterias.getItems().setAll(materias);
            estado.setText(materias.size() + " materia(s) encontrada(s).");
            if (comboDepartamento.getItems().isEmpty()) {
                estado.setText("Registra un departamento en MySQL para dar de alta materias.");
            }
        }, "Buscando materias...");
    }

    @FXML
    private void nuevo() {
        materiaId = 0;
        tablaMaterias.getSelectionModel().clearSelection();
        campoNombre.clear();
        campoCreditos.clear();
        comboDepartamento.getSelectionModel().clearSelection();
        tituloFormulario.setText("Nueva materia");
        botonGuardar.setText("Guardar materia");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        String nombre = campoNombre.getText().trim();
        int creditos;
        if (nombre.isBlank() || nombre.length() > 120 || comboDepartamento.getValue() == null) {
            mensajeFormulario.setText("Escribe un nombre de hasta 120 caracteres y selecciona un departamento.");
            return;
        }
        try {
            creditos = Integer.parseInt(campoCreditos.getText().trim());
        } catch (NumberFormatException e) {
            mensajeFormulario.setText("Los créditos deben ser un número entero.");
            return;
        }
        if (creditos < 0 || creditos > 255) {
            mensajeFormulario.setText("Los créditos deben estar entre 0 y 255.");
            return;
        }

        Materia materia = new Materia(materiaId, nombre, creditos, comboDepartamento.getValue());
        tareas.ejecutar(() -> {
            if (materia.getId() == 0) {
                materiaDAO.guardar(materia);
            } else {
                materiaDAO.actualizar(materia);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Materia guardada correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando materia...");
    }

    @FXML
    private void eliminar() {
        Materia seleccionado = tablaMaterias.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Materia #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            materiaDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
