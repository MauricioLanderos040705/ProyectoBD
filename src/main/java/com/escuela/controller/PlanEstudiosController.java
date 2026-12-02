package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.util.Dialogos;
import com.escuela.dao.CarreraDAO;
import com.escuela.dao.MateriaDAO;
import com.escuela.dao.PlanEstudiosDAO;
import com.escuela.dao.impl.CarreraDAOImpl;
import com.escuela.dao.impl.MateriaDAOImpl;
import com.escuela.dao.impl.PlanEstudiosDAOImpl;
import com.escuela.model.Carrera;
import com.escuela.model.Materia;
import com.escuela.model.PlanEstudios;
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

public class PlanEstudiosController {

    private final CarreraDAO carreraDAO = new CarreraDAOImpl();
    private final MateriaDAO materiaDAO = new MateriaDAOImpl();
    private final PlanEstudiosDAO planDAO = new PlanEstudiosDAOImpl();
    private TareasBD tareas;
    private PlanEstudios planEnEdicion;

    @FXML private VBox contenido;
    @FXML private TableView<PlanEstudios> tablaPlan;
    @FXML private TableColumn<PlanEstudios, String> columnaCarrera;
    @FXML private TableColumn<PlanEstudios, Number> columnaMateriaId;
    @FXML private TableColumn<PlanEstudios, String> columnaMateria;
    @FXML private TableColumn<PlanEstudios, Number> columnaSemestre;
    @FXML private TextField campoBusqueda;
    @FXML private ComboBox<Carrera> comboCarrera;
    @FXML private ComboBox<Materia> comboMateria;
    @FXML private TextField campoSemestre;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaPlan.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaCarrera.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getCarrera().getNombre()));
        columnaMateriaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getMateria().getId()));
        columnaMateria.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getMateria().getNombre()));
        columnaSemestre.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getSemestre()));
        tablaPlan.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaPlan.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, plan) -> {
            if (plan != null) {
                planEnEdicion = plan;
                comboCarrera.setValue(comboCarrera.getItems().stream()
                        .filter(item -> item.getId() == plan.getCarrera().getId()).findFirst().orElse(null));
                comboMateria.setValue(comboMateria.getItems().stream()
                        .filter(item -> item.getId() == plan.getMateria().getId()).findFirst().orElse(null));
                campoSemestre.setText(String.valueOf(plan.getSemestre()));
                tituloFormulario.setText("Editar asignación");
                botonGuardar.setText("Guardar cambios");
                mensajeFormulario.setText("");
            }
        });
    }

    @FXML
    public void recargar() {
        tareas.ejecutar(() -> carreraDAO.listar(), carreras -> {
            nuevo();
            comboCarrera.getItems().setAll(carreras);
            cargarMaterias();
        }, "Cargando carreras...");
    }

    private void cargarMaterias() {
        tareas.ejecutar(() -> materiaDAO.listar(), materias -> {
            comboMateria.getItems().setAll(materias);
            buscar();
        }, "Cargando materias...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> planDAO.buscar(filtro), planes -> {
            tablaPlan.getItems().setAll(planes);
            estado.setText(planes.size() + " asignación(es) encontrada(s).");
            if (comboCarrera.getItems().isEmpty() || comboMateria.getItems().isEmpty()) {
                estado.setText("Registra carreras y materias para crear el plan de estudios.");
            }
        }, "Buscando asignaciones...");
    }

    @FXML
    private void nuevo() {
        planEnEdicion = null;
        tablaPlan.getSelectionModel().clearSelection();
        comboCarrera.getSelectionModel().clearSelection();
        comboMateria.getSelectionModel().clearSelection();
        campoSemestre.clear();
        tituloFormulario.setText("Nueva asignación");
        botonGuardar.setText("Guardar asignación");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        int semestre;
        if (comboCarrera.getValue() == null || comboMateria.getValue() == null) {
            mensajeFormulario.setText("Selecciona una carrera y una materia.");
            return;
        }
        try {
            semestre = Integer.parseInt(campoSemestre.getText().trim());
        } catch (NumberFormatException e) {
            mensajeFormulario.setText("El semestre debe ser un número entero.");
            return;
        }
        if (semestre < 1 || semestre > 255) {
            mensajeFormulario.setText("El semestre debe estar entre 1 y 255.");
            return;
        }

        PlanEstudios anterior = planEnEdicion;
        PlanEstudios actual = new PlanEstudios(comboCarrera.getValue(), comboMateria.getValue(), semestre);
        tareas.ejecutar(() -> {
            if (anterior == null) {
                planDAO.guardar(actual);
            } else {
                planDAO.actualizar(anterior, actual);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Asignación guardada correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando asignación...");
    }

    @FXML
    private void eliminar() {
        PlanEstudios seleccionado = tablaPlan.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Asignación de " + seleccionado.getMateria().getNombre() + " a " + seleccionado.getCarrera().getNombre())) {
            return;
        }
        tareas.ejecutar(() -> {
            planDAO.eliminar(seleccionado.getCarrera().getId(), seleccionado.getMateria().getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
