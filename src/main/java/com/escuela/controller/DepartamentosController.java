package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.util.Dialogos;
import com.escuela.dao.DepartamentoDAO;
import com.escuela.dao.impl.DepartamentoDAOImpl;
import com.escuela.model.Departamento;
import com.escuela.util.TareasBD;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class DepartamentosController {

    private final DepartamentoDAO departamentoDAO = new DepartamentoDAOImpl();
    private TareasBD tareas;
    private int departamentoId;

    @FXML private VBox contenido;
    @FXML private TableView<Departamento> tablaDepartamentos;
    @FXML private TableColumn<Departamento, Number> columnaId;
    @FXML private TableColumn<Departamento, String> columnaNombre;
    @FXML private TextField campoNombre;
    @FXML private TextField campoBusqueda;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaDepartamentos.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaNombre.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getNombre()));
        tablaDepartamentos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaDepartamentos.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, registro) -> {
            if (registro != null) {
                departamentoId = registro.getId();
                campoNombre.setText(registro.getNombre());
                tituloFormulario.setText("Editar registro #" + departamentoId);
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
        tareas.ejecutar(() -> departamentoDAO.buscar(filtro), registros -> {
            tablaDepartamentos.getItems().setAll(registros);
            estado.setText(registros.size() + " registro(s) encontrado(s).");
        }, "Buscando departamentos...");
    }

    @FXML
    private void nuevo() {
        departamentoId = 0;
        tablaDepartamentos.getSelectionModel().clearSelection();
        campoNombre.clear();
        tituloFormulario.setText("Nuevo departamento");
        botonGuardar.setText("Guardar departamento");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        String nombre = campoNombre.getText().trim();
        if (nombre.isBlank() || nombre.length() > 120) {
            mensajeFormulario.setText("Escribe un nombre de hasta 120 caracteres.");
            return;
        }

        Departamento registro = new Departamento(departamentoId, nombre);
        tareas.ejecutar(() -> {
            if (registro.getId() == 0) {
                departamentoDAO.guardar(registro);
            } else {
                departamentoDAO.actualizar(registro);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Departamento guardado correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando registro...");
    }

    @FXML
    private void eliminar() {
        Departamento seleccionado = tablaDepartamentos.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Departamento #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            departamentoDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
