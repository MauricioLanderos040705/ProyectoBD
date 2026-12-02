package com.escuela.controller;

import com.escuela.model.Usuario;
import com.escuela.util.Sesion;
import com.escuela.util.Ventanas;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class InicioAlumnoController {

    @FXML private Label saludo;
    @FXML private Label identificacion;
    @FXML private Label estado;

    @FXML
    private void initialize() {
        Sesion.exigirAlumno();
        Usuario usuario = Sesion.getUsuario();
        saludo.setText("Bienvenido, " + usuario.getAlumnoNombre());
        identificacion.setText("Usuario: " + usuario.getNombreUsuario() + " / ID de alumno: " + usuario.getAlumnoId());
    }

    @FXML
    private void cerrarSesion() {
        try {
            Ventanas.cerrarSesion((Stage) saludo.getScene().getWindow());
        } catch (IOException e) {
            estado.setText("No se pudo abrir el inicio de sesión. Cierra la aplicación y vuelve a entrar.");
        }
    }
}
