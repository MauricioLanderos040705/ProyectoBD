package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.util.Dialogos;
import com.escuela.dao.ProfesorDAO;
import com.escuela.dao.DepartamentoDAO;
import com.escuela.dao.impl.ProfesorDAOImpl;
import com.escuela.dao.impl.DepartamentoDAOImpl;
import com.escuela.util.TareasBD;
import com.escuela.model.Profesor;
import com.escuela.model.Departamento;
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

public class ProfesoresController {

    private final ProfesorDAO profesorDAO = new ProfesorDAOImpl();
    private final DepartamentoDAO departamentoDAO = new DepartamentoDAOImpl();
    private TareasBD tareas;

    private int profesorId;

    @FXML private VBox contenido;
    @FXML private TableView<Profesor> tablaProfesores;
    @FXML private TableColumn<Profesor, Number> columnaId;
    @FXML private TableColumn<Profesor, String> columnaNombre;
    @FXML private TableColumn<Profesor, String> columnaApellidos;
    @FXML private TableColumn<Profesor, String> columnaCorreo;
    @FXML private TableColumn<Profesor, String> columnaDepartamento;
    @FXML private TextField campoBusqueda;
    @FXML private TextField campoNombre;
    @FXML private TextField campoApellidos;
    @FXML private TextField campoCorreo;
    @FXML private ComboBox<Departamento> comboDepartamento;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaProfesores.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaNombre.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getNombre()));
        columnaApellidos.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getApellidos()));
        columnaCorreo.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getCorreo()));
        columnaDepartamento.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getDepartamento().getNombre()));
        tablaProfesores.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaProfesores.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, profesor) -> {
            if (profesor != null) {
                mostrarProfesor(profesor);
            }
        });
        cargarDatos();
    }

    @FXML
    private void cargarDatos() {
        tareas.ejecutar(() -> departamentoDAO.listar(), departamentos -> {
            nuevo();
            comboDepartamento.getItems().setAll(departamentos);
            buscar();
        }, "Cargando departamentos...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> profesorDAO.buscar(filtro), profesores -> {
            tablaProfesores.getItems().setAll(profesores);
            estado.setText(profesores.size() + " profesor(es) encontrado(s).");
            if (comboDepartamento.getItems().isEmpty()) {
                estado.setText("Registra un departamento en MySQL para poder dar de alta profesores.");
            }
        }, "Buscando profesores...");
    }

    @FXML
    private void nuevo() {
        profesorId = 0;
        tablaProfesores.getSelectionModel().clearSelection();
        campoNombre.clear();
        campoApellidos.clear();
        campoCorreo.clear();
        comboDepartamento.getSelectionModel().clearSelection();
        tituloFormulario.setText("Nuevo profesor");
        botonGuardar.setText("Guardar profesor");
        mensajeFormulario.setText("");
    }

    private void mostrarProfesor(Profesor profesor) {
        profesorId = profesor.getId();
        campoNombre.setText(profesor.getNombre());
        campoApellidos.setText(profesor.getApellidos());
        campoCorreo.setText(profesor.getCorreo());
        Departamento departamento = comboDepartamento.getItems().stream()
                .filter(item -> item.getId() == profesor.getDepartamento().getId())
                .findFirst().orElse(null);
        comboDepartamento.setValue(departamento);
        tituloFormulario.setText("Editar profesor #" + profesorId);
        botonGuardar.setText("Guardar cambios");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        String nombre = campoNombre.getText().trim();
        String apellidos = campoApellidos.getText().trim();
        String correo = campoCorreo.getText().trim();
        if (nombre.isBlank() || apellidos.isBlank() || correo.isBlank()
                || comboDepartamento.getValue() == null) {
            mensajeFormulario.setText("Completa todos los campos y selecciona un departamento.");
            return;
        }
        if (nombre.length() > 80 || apellidos.length() > 120 || correo.length() > 254) {
            mensajeFormulario.setText("Máximos permitidos. Nombre 80, apellidos 120 y correo 254 caracteres.");
            return;
        }
        if (!correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            mensajeFormulario.setText("Escribe un correo válido.");
            return;
        }

        Profesor profesor = new Profesor(profesorId, nombre, apellidos, correo, comboDepartamento.getValue());
        tareas.ejecutar(() -> {
            if (profesor.getId() == 0) {
                profesorDAO.guardar(profesor);
            } else {
                profesorDAO.actualizar(profesor);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Profesor guardado correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando profesor...");
    }


    @FXML
    private void eliminar() {
        Profesor seleccionado = tablaProfesores.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Profesor #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            profesorDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
