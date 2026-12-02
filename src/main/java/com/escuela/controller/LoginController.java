package com.escuela.controller;

import com.escuela.model.Usuario;
import com.escuela.service.AutenticacionService;
import com.escuela.util.Sesion;
import com.escuela.util.TareasBD;
import com.escuela.util.Ventanas;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginController {

    private final AutenticacionService acceso = new AutenticacionService();
    private TareasBD tareas;
    private boolean primerIngreso;

    @FXML private VBox contenido;
    @FXML private Label titulo;
    @FXML private Label indicaciones;
    @FXML private TextField campoUsuario;
    @FXML private PasswordField campoClave;
    @FXML private VBox confirmacion;
    @FXML private PasswordField campoConfirmacion;
    @FXML private Button botonIngresar;
    @FXML private Label estado;

    @FXML
    private void initialize() {
        tareas = new TareasBD(contenido, estado);
        actualizar();
    }

    @FXML
    private void actualizar() {
        botonIngresar.setDisable(true);
        tareas.ejecutar(() -> acceso.hayUsuarios(), existe -> {
            primerIngreso = !existe;
            titulo.setText(primerIngreso ? "Crear administrador" : "Iniciar sesión");
            indicaciones.setText(primerIngreso
                    ? "Configura la contraseña del primer administrador. Su usuario será admin."
                    : "Administrador: admin. Alumno: el ID que aparece en su registro.");
            campoUsuario.setText(primerIngreso ? "admin" : "");
            campoUsuario.setEditable(!primerIngreso);
            campoClave.clear();
            campoConfirmacion.clear();
            confirmacion.setVisible(primerIngreso);
            confirmacion.setManaged(primerIngreso);
            botonIngresar.setText(primerIngreso ? "Crear administrador" : "Entrar");
            botonIngresar.setDisable(false);
            estado.setText("");
        }, "Comprobando acceso...");
    }

    @FXML
    private void ingresar() {
        String nombre = campoUsuario.getText();
        String clave = campoClave.getText();
        if (primerIngreso && !clave.equals(campoConfirmacion.getText())) {
            estado.setText("Las contraseñas no coinciden.");
            return;
        }
        campoClave.clear();
        campoConfirmacion.clear();
        if (primerIngreso) {
            tareas.ejecutar(() -> {
                acceso.crearPrimerAdministrador(clave);
                return null;
            }, resultado -> {
                actualizar();
            }, "Creando administrador...");
        } else {
            tareas.ejecutar(() -> acceso.autenticar(nombre, clave), this::abrirInicio, "Verificando usuario...");
        }
    }

    private void abrirInicio(Usuario usuario) {
        Sesion.iniciar(usuario);
        try {
            Ventanas.mostrarInicio((Stage) contenido.getScene().getWindow());
        } catch (IOException | RuntimeException e) {
            Sesion.cerrar();
            estado.setText("No se pudo abrir la pantalla de inicio. Vuelve a entrar.");
        }
    }
}
