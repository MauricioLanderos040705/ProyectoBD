package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.util.Dialogos;
import com.escuela.dao.CarreraDAO;
import com.escuela.dao.impl.CarreraDAOImpl;
import com.escuela.model.Carrera;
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

public class CarrerasController {

    private final CarreraDAO carreraDAO = new CarreraDAOImpl();
    private TareasBD tareas;
    private int carreraId;

    @FXML private VBox contenido;
    @FXML private TableView<Carrera> tablaCarreras;
    @FXML private TableColumn<Carrera, Number> columnaId;
    @FXML private TableColumn<Carrera, String> columnaNombre;
    @FXML private TableColumn<Carrera, Number> columnaDuracion;
    @FXML private TextField campoBusqueda;
    @FXML private TextField campoNombre;
    @FXML private TextField campoDuracion;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaCarreras.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaNombre.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getNombre()));
        columnaDuracion.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getDuracionSemestres()));
        tablaCarreras.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaCarreras.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, carrera) -> {
            if (carrera != null) {
                carreraId = carrera.getId();
                campoNombre.setText(carrera.getNombre());
                campoDuracion.setText(String.valueOf(carrera.getDuracionSemestres()));
                tituloFormulario.setText("Editar carrera #" + carreraId);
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
        tareas.ejecutar(() -> carreraDAO.buscar(filtro), carreras -> {
            tablaCarreras.getItems().setAll(carreras);
            estado.setText(carreras.size() + " carrera(s) encontrada(s).");
        }, "Buscando carreras...");
    }

    @FXML
    private void nuevo() {
        carreraId = 0;
        tablaCarreras.getSelectionModel().clearSelection();
        campoNombre.clear();
        campoDuracion.clear();
        tituloFormulario.setText("Nueva carrera");
        botonGuardar.setText("Guardar carrera");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        String nombre = campoNombre.getText().trim();
        int duracion;
        if (nombre.isBlank() || nombre.length() > 120) {
            mensajeFormulario.setText("Escribe un nombre de hasta 120 caracteres.");
            return;
        }
        try {
            duracion = Integer.parseInt(campoDuracion.getText().trim());
        } catch (NumberFormatException e) {
            mensajeFormulario.setText("La duración debe ser un número entero.");
            return;
        }
        if (duracion < 1 || duracion > 255) {
            mensajeFormulario.setText("La duración debe estar entre 1 y 255 semestres.");
            return;
        }

        Carrera carrera = new Carrera(carreraId, nombre, duracion);
        tareas.ejecutar(() -> {
            if (carrera.getId() == 0) {
                carreraDAO.guardar(carrera);
            } else {
                carreraDAO.actualizar(carrera);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Carrera guardada correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando carrera...");
    }

    @FXML
    private void eliminar() {
        Carrera seleccionado = tablaCarreras.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Carrera #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            carreraDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
