package com.escuela.controller;

import com.escuela.util.ConexionBD;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class PrincipalController {

    private Stage ventanaAlumnos;

    @FXML
    private Button botonConexion;

    @FXML
    private Label estadoConexion;

    @FXML
    private void abrirAlumnos() {
        if (ventanaAlumnos != null && ventanaAlumnos.isShowing()) {
            ventanaAlumnos.toFront();
            return;
        }

        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/alumnos.fxml"));
            Scene escena = new Scene(cargador.load(), 1100, 650);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

            ventanaAlumnos = new Stage();
            ventanaAlumnos.initOwner(botonConexion.getScene().getWindow());
            ventanaAlumnos.setTitle("Alumnos");
            ventanaAlumnos.setMinWidth(1000);
            ventanaAlumnos.setMinHeight(620);
            ventanaAlumnos.setScene(escena);
            ventanaAlumnos.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el módulo de alumnos.");
        }
    }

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
