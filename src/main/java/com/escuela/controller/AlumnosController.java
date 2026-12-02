package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.dao.AlumnoDAO;
import com.escuela.dao.CarreraDAO;
import com.escuela.dao.impl.AlumnoDAOImpl;
import com.escuela.dao.impl.CarreraDAOImpl;
import com.escuela.util.TareasBD;
import com.escuela.model.Alumno;
import com.escuela.model.Carrera;
import com.escuela.util.Dialogos;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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

public class AlumnosController {

    private final AlumnoDAO alumnoDAO = new AlumnoDAOImpl();
    private final CarreraDAO carreraDAO = new CarreraDAOImpl();
    private TareasBD tareas;

    private int alumnoId;

    @FXML private VBox contenido;
    @FXML private TableView<Alumno> tablaAlumnos;
    @FXML private TableColumn<Alumno, Number> columnaId;
    @FXML private TableColumn<Alumno, String> columnaNombre;
    @FXML private TableColumn<Alumno, String> columnaApellidos;
    @FXML private TableColumn<Alumno, LocalDate> columnaFecha;
    @FXML private TableColumn<Alumno, String> columnaCorreo;
    @FXML private TableColumn<Alumno, String> columnaCarrera;
    @FXML private TextField campoBusqueda;
    @FXML private TextField campoNombre;
    @FXML private TextField campoApellidos;
    @FXML private DatePicker fechaNacimiento;
    @FXML private TextField campoCorreo;
    @FXML private ComboBox<Carrera> comboCarrera;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaAlumnos.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaNombre.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getNombre()));
        columnaApellidos.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getApellidos()));
        columnaFecha.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getFechaNacimiento()));
        columnaCorreo.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getCorreo()));
        columnaCarrera.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getCarrera().getNombre()));
        tablaAlumnos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaAlumnos.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, alumno) -> {
            if (alumno != null) {
                mostrarAlumno(alumno);
            }
        });
        cargarDatos();
    }

    @FXML
    private void cargarDatos() {
        tareas.ejecutar(() -> carreraDAO.listar(), carreras -> {
            nuevo();
            comboCarrera.getItems().setAll(carreras);
            buscar();
        }, "Cargando carreras...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> alumnoDAO.buscar(filtro), alumnos -> {
            tablaAlumnos.getItems().setAll(alumnos);
            estado.setText(alumnos.size() + " alumno(s) encontrados.");
            if (comboCarrera.getItems().isEmpty()) {
                estado.setText("Registra una carrera en MySQL para poder dar de alta alumnos.");
            }
        }, "Buscando alumnos...");
    }

    @FXML
    private void nuevo() {
        alumnoId = 0;
        tablaAlumnos.getSelectionModel().clearSelection();
        campoNombre.clear();
        campoApellidos.clear();
        fechaNacimiento.setValue(null);
        fechaNacimiento.getEditor().clear();
        campoCorreo.clear();
        comboCarrera.getSelectionModel().clearSelection();
        tituloFormulario.setText("Nuevo alumno");
        botonGuardar.setText("Guardar alumno");
        mensajeFormulario.setText("");
    }

    private void mostrarAlumno(Alumno alumno) {
        alumnoId = alumno.getId();
        campoNombre.setText(alumno.getNombre());
        campoApellidos.setText(alumno.getApellidos());
        fechaNacimiento.setValue(alumno.getFechaNacimiento());
        campoCorreo.setText(alumno.getCorreo());
        Carrera carrera = comboCarrera.getItems().stream()
                .filter(item -> item.getId() == alumno.getCarrera().getId())
                .findFirst().orElse(null);
        comboCarrera.setValue(carrera);
        tituloFormulario.setText("Editar alumno #" + alumnoId);
        botonGuardar.setText("Guardar cambios");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        String nombre = campoNombre.getText().trim();
        String apellidos = campoApellidos.getText().trim();
        String correo = campoCorreo.getText().trim();
        LocalDate fecha;

        try {
            fecha = fechaNacimiento.getConverter().fromString(fechaNacimiento.getEditor().getText());
        } catch (DateTimeParseException e) {
            mensajeFormulario.setText("Escribe una fecha de nacimiento válida.");
            return;
        }

        if (nombre.isBlank() || apellidos.isBlank() || correo.isBlank()
                || fecha == null || comboCarrera.getValue() == null) {
            mensajeFormulario.setText("Completa todos los campos y selecciona una carrera.");
            return;
        }
        if (nombre.length() > 80 || apellidos.length() > 120 || correo.length() > 254) {
            mensajeFormulario.setText("Máximos permitidos. Nombre 80, apellidos 120 y correo 254 caracteres.");
            return;
        }
        if (fecha.isAfter(LocalDate.now())) {
            mensajeFormulario.setText("La fecha de nacimiento debe ser de hoy o anterior.");
            return;
        }
        if (!correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            mensajeFormulario.setText("Escribe un correo válido.");
            return;
        }

        Alumno alumno = new Alumno(alumnoId, nombre, apellidos, fecha, correo, comboCarrera.getValue());
        tareas.ejecutar(() -> {
            if (alumno.getId() == 0) {
                alumnoDAO.guardar(alumno);
            } else {
                alumnoDAO.actualizar(alumno);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Alumno guardado correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando alumno...");
    }


    @FXML
    private void eliminar() {
        Alumno seleccionado = tablaAlumnos.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Alumno #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            alumnoDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
