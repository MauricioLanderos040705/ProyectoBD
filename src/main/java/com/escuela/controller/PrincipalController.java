package com.escuela.controller;

import com.escuela.util.ConexionBD;
import java.sql.Connection;
import java.sql.SQLException;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class PrincipalController {

    @FXML
    private Button botonConexion;

    @FXML
    private Label estadoConexion;

    @FXML
    private void probarConexion() {
        botonConexion.setDisable(true);
        estadoConexion.setText("Conectando con MySQL...");

        Task<Void> tarea = new Task<>() {
            @Override
            protected Void call() throws Exception {
                try (Connection conexion = ConexionBD.getConexion()) {
                    if (!conexion.isValid(5)) {
                        throw new SQLException("MySQL no respondió.");
                    }
                }
                return null;
            }
        };

        tarea.setOnSucceeded(evento -> {
            estadoConexion.setText("Conexión con MySQL establecida.");
            botonConexion.setDisable(false);
        });

        tarea.setOnFailed(evento -> {
            estadoConexion.setText("No se pudo conectar. Revisa MySQL y config.properties.");
            botonConexion.setDisable(false);
        });

        // La conexión se prueba en otro hilo para que la ventana siga respondiendo.
        Thread hilo = new Thread(tarea);
        hilo.setDaemon(true);
        hilo.start();
    }
}
