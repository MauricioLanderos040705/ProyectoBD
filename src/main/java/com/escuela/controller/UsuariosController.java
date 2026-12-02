package com.escuela.controller;

import com.escuela.dao.AlumnoDAO;
import com.escuela.dao.UsuarioDAO;
import com.escuela.dao.impl.AlumnoDAOImpl;
import com.escuela.dao.impl.UsuarioDAOImpl;
import com.escuela.model.Alumno;
import com.escuela.model.Usuario;
import com.escuela.service.AutenticacionService;
import com.escuela.util.Dialogos;
import com.escuela.util.Sesion;
import com.escuela.util.TareasBD;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class UsuariosController {

    private final UsuarioDAO usuarioDAO = new UsuarioDAOImpl();
    private final AlumnoDAO alumnoDAO = new AlumnoDAOImpl();
    private final AutenticacionService acceso = new AutenticacionService();
    private TareasBD tareas;
    private int usuarioId;

    @FXML private VBox contenido;
    @FXML private TableView<Usuario> tablaUsuarios;
    @FXML private TableColumn<Usuario, Number> columnaId;
    @FXML private TableColumn<Usuario, String> columnaUsuario;
    @FXML private TableColumn<Usuario, Number> columnaAlumnoId;
    @FXML private TableColumn<Usuario, String> columnaAlumno;
    @FXML private TextField campoBusqueda;
    @FXML private ComboBox<Alumno> comboAlumno;
    @FXML private Label nombreUsuario;
    @FXML private PasswordField campoClave;
    @FXML private PasswordField campoConfirmacion;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getId()));
        columnaUsuario.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getNombreUsuario()));
        columnaAlumnoId.setCellValueFactory(f -> new ReadOnlyObjectWrapper<>(f.getValue().getAlumnoId()));
        columnaAlumno.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().getAlumnoNombre()));
        tablaUsuarios.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        botonEliminar.disableProperty().bind(tablaUsuarios.getSelectionModel().selectedItemProperty().isNull());
        comboAlumno.disableProperty().bind(tablaUsuarios.getSelectionModel().selectedItemProperty().isNotNull());
        comboAlumno.valueProperty().addListener((p, anterior, alumno) -> {
            nombreUsuario.setText(alumno == null ? "Selecciona un alumno." : String.valueOf(alumno.getId()));
        });
        tablaUsuarios.getSelectionModel().selectedItemProperty().addListener((p, anterior, usuario) -> {
            limpiarFormulario();
            if (usuario != null) {
                usuarioId = usuario.getId();
                comboAlumno.setValue(comboAlumno.getItems().stream()
                        .filter(a -> a.getId() == usuario.getAlumnoId()).findFirst().orElse(null));
                tituloFormulario.setText("Restablecer contraseña de " + usuario.getNombreUsuario());
                botonGuardar.setText("Restablecer contraseña");
            }
        });
        recargar();
    }

    @FXML
    private void recargar() {
        tareas.ejecutar(() -> alumnoDAO.listar(), alumnos -> {
            nuevo();
            comboAlumno.getItems().setAll(alumnos);
            buscar();
        }, "Cargando alumnos...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> usuarioDAO.buscar(filtro), usuarios -> {
            tablaUsuarios.getItems().setAll(usuarios);
            estado.setText(usuarios.size() + " cuenta(s) de alumno encontrada(s).");
        }, "Buscando cuentas...");
    }

    @FXML
    private void nuevo() {
        tablaUsuarios.getSelectionModel().clearSelection();
        limpiarFormulario();
    }

    private void limpiarFormulario() {
        usuarioId = 0;
        comboAlumno.getSelectionModel().clearSelection();
        nombreUsuario.setText("Selecciona un alumno.");
        campoClave.clear();
        campoConfirmacion.clear();
        tituloFormulario.setText("Nueva cuenta de alumno");
        botonGuardar.setText("Crear cuenta");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        Alumno alumno = comboAlumno.getValue();
        String clave = campoClave.getText();
        if (alumno == null) {
            mensajeFormulario.setText("Selecciona un alumno.");
            return;
        }
        if (!clave.equals(campoConfirmacion.getText())) {
            mensajeFormulario.setText("Las contraseñas no coinciden.");
            return;
        }
        int id = usuarioId;
        campoClave.clear();
        campoConfirmacion.clear();
        tareas.ejecutar(() -> {
            if (id == 0) {
                acceso.crearCuentaAlumno(alumno.getId(), clave);
            } else {
                acceso.restablecerContrasena(id, clave);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText(id == 0 ? "Cuenta creada correctamente." : "Contraseña restablecida.");
            buscar();
        }, "Guardando cuenta...");
    }

    @FXML
    private void eliminar() {
        Usuario usuario = tablaUsuarios.getSelectionModel().getSelectedItem();
        if (usuario == null || !Dialogos.confirmarEliminacion(contenido,
                "Cuenta del alumno " + usuario.getNombreUsuario() + " / " + usuario.getAlumnoNombre())) {
            return;
        }
        tareas.ejecutar(() -> {
            usuarioDAO.eliminar(usuario.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Cuenta eliminada. El registro del alumno se conserva.");
            buscar();
        }, "Eliminando cuenta...");
    }
}
