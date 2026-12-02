package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.dao.AulaDAO;
import com.escuela.dao.GrupoDAO;
import com.escuela.dao.MateriaDAO;
import com.escuela.dao.PeriodoDAO;
import com.escuela.dao.ProfesorDAO;
import com.escuela.dao.impl.AulaDAOImpl;
import com.escuela.dao.impl.GrupoDAOImpl;
import com.escuela.dao.impl.MateriaDAOImpl;
import com.escuela.dao.impl.PeriodoDAOImpl;
import com.escuela.dao.impl.ProfesorDAOImpl;
import com.escuela.model.Aula;
import com.escuela.model.Grupo;
import com.escuela.model.Materia;
import com.escuela.model.Periodo;
import com.escuela.model.Profesor;
import com.escuela.util.TareasBD;
import com.escuela.util.Dialogos;
import java.util.List;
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

public class GruposController {

    private final GrupoDAO grupoDAO = new GrupoDAOImpl();
    private final MateriaDAO materiaDAO = new MateriaDAOImpl();
    private final ProfesorDAO profesorDAO = new ProfesorDAOImpl();
    private final PeriodoDAO periodoDAO = new PeriodoDAOImpl();
    private final AulaDAO aulaDAO = new AulaDAOImpl();
    private TareasBD tareas;
    private int grupoId;

    @FXML private VBox contenido;
    @FXML private TableView<Grupo> tablaGrupos;
    @FXML private TableColumn<Grupo, Number> columnaId;
    @FXML private TableColumn<Grupo, String> columnaMateria;
    @FXML private TableColumn<Grupo, String> columnaProfesor;
    @FXML private TableColumn<Grupo, String> columnaPeriodo;
    @FXML private TableColumn<Grupo, String> columnaAula;
    @FXML private TableColumn<Grupo, Number> columnaCupo;
    @FXML private TextField campoBusqueda;
    @FXML private ComboBox<Materia> comboMateria;
    @FXML private ComboBox<Profesor> comboProfesor;
    @FXML private ComboBox<Periodo> comboPeriodo;
    @FXML private ComboBox<Aula> comboAula;
    @FXML private TextField campoCupo;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    // Agrupa los datos que necesitan los cuatro selectores.
    private record Catalogos(List<Materia> materias, List<Profesor> profesores,
                             List<Periodo> periodos, List<Aula> aulas) {
    }

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaGrupos.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaMateria.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getMateria().getNombre()));
        columnaProfesor.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getProfesor().toString()));
        columnaPeriodo.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getPeriodo().getNombre()));
        columnaAula.setCellValueFactory(fila -> new ReadOnlyStringWrapper(
                fila.getValue().getAula().getEdificio() + "-" + fila.getValue().getAula().getNumero()));
        columnaCupo.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getCupo()));
        tablaGrupos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaGrupos.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, grupo) -> {
            if (grupo != null) {
                mostrarGrupo(grupo);
            }
        });
    }

    @FXML
    public void recargar() {
        tareas.ejecutar(() -> new Catalogos(materiaDAO.listar(), profesorDAO.listar(),
                periodoDAO.listar(), aulaDAO.listar()), catalogos -> {
            nuevo();
            comboMateria.getItems().setAll(catalogos.materias());
            comboProfesor.getItems().setAll(catalogos.profesores());
            comboPeriodo.getItems().setAll(catalogos.periodos());
            comboAula.getItems().setAll(catalogos.aulas());
            buscar();
        }, "Cargando materias, profesores, periodos y aulas...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> grupoDAO.buscar(filtro), grupos -> {
            tablaGrupos.getItems().setAll(grupos);
            estado.setText(grupos.size() + " grupo(s) encontrado(s).");
            if (comboMateria.getItems().isEmpty() || comboProfesor.getItems().isEmpty()
                    || comboPeriodo.getItems().isEmpty() || comboAula.getItems().isEmpty()) {
                estado.setText("Registra materias, profesores, periodos y aulas para crear grupos.");
            }
        }, "Buscando grupos...");
    }

    private void mostrarGrupo(Grupo grupo) {
        grupoId = grupo.getId();
        comboMateria.setValue(comboMateria.getItems().stream()
                .filter(item -> item.getId() == grupo.getMateria().getId()).findFirst().orElse(null));
        comboProfesor.setValue(comboProfesor.getItems().stream()
                .filter(item -> item.getId() == grupo.getProfesor().getId()).findFirst().orElse(null));
        comboPeriodo.setValue(comboPeriodo.getItems().stream()
                .filter(item -> item.getId() == grupo.getPeriodo().getId()).findFirst().orElse(null));
        comboAula.setValue(comboAula.getItems().stream()
                .filter(item -> item.getId() == grupo.getAula().getId()).findFirst().orElse(null));
        campoCupo.setText(String.valueOf(grupo.getCupo()));
        tituloFormulario.setText("Editar grupo #" + grupoId);
        botonGuardar.setText("Guardar cambios");
        mensajeFormulario.setText("");
    }

    @FXML
    private void nuevo() {
        grupoId = 0;
        tablaGrupos.getSelectionModel().clearSelection();
        comboMateria.getSelectionModel().clearSelection();
        comboProfesor.getSelectionModel().clearSelection();
        comboPeriodo.getSelectionModel().clearSelection();
        comboAula.getSelectionModel().clearSelection();
        campoCupo.clear();
        tituloFormulario.setText("Nuevo grupo");
        botonGuardar.setText("Guardar grupo");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        if (comboMateria.getValue() == null || comboProfesor.getValue() == null
                || comboPeriodo.getValue() == null || comboAula.getValue() == null) {
            mensajeFormulario.setText("Selecciona materia, profesor, periodo y aula.");
            return;
        }
        int cupo;
        try {
            cupo = Integer.parseInt(campoCupo.getText().trim());
        } catch (NumberFormatException e) {
            mensajeFormulario.setText("El cupo debe ser un número entero.");
            return;
        }
        if (cupo < 1 || cupo > 65535) {
            mensajeFormulario.setText("El cupo debe estar entre 1 y 65535.");
            return;
        }
        if (cupo > comboAula.getValue().getCapacidad()) {
            mensajeFormulario.setText("El cupo no puede superar la capacidad del aula.");
            return;
        }

        Grupo grupo = new Grupo(grupoId, comboMateria.getValue(), comboProfesor.getValue(),
                comboPeriodo.getValue(), comboAula.getValue(), cupo);
        tareas.ejecutar(() -> {
            if (grupo.getId() == 0) {
                grupoDAO.guardar(grupo);
            } else {
                grupoDAO.actualizar(grupo);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Grupo guardado correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando grupo...");
    }

    @FXML
    private void eliminar() {
        Grupo seleccionado = tablaGrupos.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Grupo #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            grupoDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
