package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.dao.GrupoDAO;
import com.escuela.dao.HorarioDAO;
import com.escuela.dao.impl.GrupoDAOImpl;
import com.escuela.dao.impl.HorarioDAOImpl;
import com.escuela.model.Grupo;
import com.escuela.model.Horario;
import com.escuela.util.TareasBD;
import com.escuela.util.Dialogos;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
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

public class HorariosController {

    private final GrupoDAO grupoDAO = new GrupoDAOImpl();
    private final HorarioDAO horarioDAO = new HorarioDAOImpl();
    private TareasBD tareas;
    private int horarioId;

    @FXML private VBox contenido;
    @FXML private TableView<Horario> tablaHorarios;
    @FXML private TableColumn<Horario, Number> columnaId;
    @FXML private TableColumn<Horario, Number> columnaGrupo;
    @FXML private TableColumn<Horario, String> columnaMateria;
    @FXML private TableColumn<Horario, String> columnaPeriodo;
    @FXML private TableColumn<Horario, String> columnaDia;
    @FXML private TableColumn<Horario, LocalTime> columnaInicio;
    @FXML private TableColumn<Horario, LocalTime> columnaFin;
    @FXML private TextField campoBusqueda;
    @FXML private ComboBox<Grupo> comboGrupo;
    @FXML private ComboBox<String> comboDia;
    @FXML private TextField campoInicio;
    @FXML private TextField campoFin;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaHorarios.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        comboDia.getItems().setAll("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo");
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaGrupo.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getGrupo().getId()));
        columnaMateria.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getGrupo().getMateria().getNombre()));
        columnaPeriodo.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getGrupo().getPeriodo().getNombre()));
        columnaDia.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getNombreDia()));
        columnaInicio.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getHoraInicio()));
        columnaFin.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getHoraFin()));
        tablaHorarios.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaHorarios.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, horario) -> {
            if (horario != null) {
                horarioId = horario.getId();
                comboGrupo.setValue(comboGrupo.getItems().stream()
                        .filter(item -> item.getId() == horario.getGrupo().getId()).findFirst().orElse(null));
                comboDia.getSelectionModel().select(horario.getDia() - 1);
                campoInicio.setText(horario.getHoraInicio().toString());
                campoFin.setText(horario.getHoraFin().toString());
                tituloFormulario.setText("Editar horario #" + horarioId);
                botonGuardar.setText("Guardar cambios");
                mensajeFormulario.setText("");
            }
        });
    }

    @FXML
    public void recargar() {
        tareas.ejecutar(() -> grupoDAO.listar(), grupos -> {
            nuevo();
            comboGrupo.getItems().setAll(grupos);
            buscar();
        }, "Cargando grupos...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> horarioDAO.buscar(filtro), horarios -> {
            tablaHorarios.getItems().setAll(horarios);
            estado.setText(horarios.size() + " horario(s) encontrado(s).");
            if (comboGrupo.getItems().isEmpty()) {
                estado.setText("Registra un grupo para agregar horarios.");
            }
        }, "Buscando horarios...");
    }

    @FXML
    private void nuevo() {
        horarioId = 0;
        tablaHorarios.getSelectionModel().clearSelection();
        comboGrupo.getSelectionModel().clearSelection();
        comboDia.getSelectionModel().clearSelection();
        campoInicio.clear();
        campoFin.clear();
        tituloFormulario.setText("Nuevo horario");
        botonGuardar.setText("Guardar horario");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        if (comboGrupo.getValue() == null || comboDia.getSelectionModel().getSelectedIndex() < 0) {
            mensajeFormulario.setText("Selecciona un grupo y un día.");
            return;
        }
        LocalTime inicio;
        LocalTime fin;
        try {
            inicio = LocalTime.parse(campoInicio.getText().trim());
            fin = LocalTime.parse(campoFin.getText().trim());
        } catch (DateTimeParseException e) {
            mensajeFormulario.setText("Escribe horas con formato HH:mm o HH:mm:ss.");
            return;
        }
        if (inicio.getNano() != 0 || fin.getNano() != 0) {
            mensajeFormulario.setText("Escribe horas con formato HH:mm o HH:mm:ss.");
            return;
        }
        if (!fin.isAfter(inicio)) {
            mensajeFormulario.setText("La hora final debe ser posterior a la inicial.");
            return;
        }

        Horario horario = new Horario(horarioId, comboGrupo.getValue(),
                comboDia.getSelectionModel().getSelectedIndex() + 1, inicio, fin);
        tareas.ejecutar(() -> {
            if (horario.getId() == 0) {
                horarioDAO.guardar(horario);
            } else {
                horarioDAO.actualizar(horario);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Horario guardado correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando horario...");
    }

    @FXML
    private void eliminar() {
        Horario seleccionado = tablaHorarios.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Horario #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            horarioDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
