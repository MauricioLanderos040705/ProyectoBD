package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.util.Dialogos;
import com.escuela.dao.AulaDAO;
import com.escuela.dao.impl.AulaDAOImpl;
import com.escuela.model.Aula;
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

public class AulasController {

    private final AulaDAO aulaDAO = new AulaDAOImpl();
    private TareasBD tareas;
    private int aulaId;

    @FXML private VBox contenido;
    @FXML private TableView<Aula> tablaAulas;
    @FXML private TableColumn<Aula, Number> columnaId;
    @FXML private TableColumn<Aula, String> columnaEdificio;
    @FXML private TableColumn<Aula, String> columnaNumero;
    @FXML private TableColumn<Aula, Number> columnaCapacidad;
    @FXML private TextField campoEdificio;
    @FXML private TextField campoNumero;
    @FXML private TextField campoCapacidad;
    @FXML private TextField campoBusqueda;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaAulas.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaEdificio.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getEdificio()));
        columnaNumero.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getNumero()));
        columnaCapacidad.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getCapacidad()));
        tablaAulas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaAulas.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, registro) -> {
            if (registro != null) {
                aulaId = registro.getId();
                campoEdificio.setText(registro.getEdificio());
                campoNumero.setText(registro.getNumero());
                campoCapacidad.setText(String.valueOf(registro.getCapacidad()));
                tituloFormulario.setText("Editar registro #" + aulaId);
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
        tareas.ejecutar(() -> aulaDAO.buscar(filtro), registros -> {
            tablaAulas.getItems().setAll(registros);
            estado.setText(registros.size() + " registro(s) encontrado(s).");
        }, "Buscando aulas...");
    }

    @FXML
    private void nuevo() {
        aulaId = 0;
        tablaAulas.getSelectionModel().clearSelection();
        campoEdificio.clear();
        campoNumero.clear();
        campoCapacidad.clear();
        tituloFormulario.setText("Nueva aula");
        botonGuardar.setText("Guardar aula");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        String edificio = campoEdificio.getText().trim();
        String numero = campoNumero.getText().trim();
        if (edificio.isBlank() || edificio.length() > 60 || numero.isBlank() || numero.length() > 20) {
            mensajeFormulario.setText("Escribe un edificio de hasta 60 caracteres y un número de hasta 20.");
            return;
        }
        int capacidad;
        try {
            capacidad = Integer.parseInt(campoCapacidad.getText().trim());
        } catch (NumberFormatException e) {
            mensajeFormulario.setText("La capacidad debe ser un número entero.");
            return;
        }
        if (capacidad < 1 || capacidad > 65535) {
            mensajeFormulario.setText("La capacidad debe estar entre 1 y 65535.");
            return;
        }

        Aula registro = new Aula(aulaId, edificio, numero, capacidad);
        tareas.ejecutar(() -> {
            if (registro.getId() == 0) {
                aulaDAO.guardar(registro);
            } else {
                aulaDAO.actualizar(registro);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Aula guardada correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando registro...");
    }

    @FXML
    private void eliminar() {
        Aula seleccionado = tablaAulas.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Aula #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            aulaDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
