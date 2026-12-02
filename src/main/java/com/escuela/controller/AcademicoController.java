package com.escuela.controller;

import com.escuela.util.Sesion;

import javafx.fxml.FXML;
import javafx.scene.control.TabPane;

public class AcademicoController {

    @FXML private TabPane pestanas;
    @FXML private CarrerasController carrerasController;
    @FXML private MateriasController materiasController;
    @FXML private PlanEstudiosController planController;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        carrerasController.recargar();
        pestanas.getSelectionModel().selectedIndexProperty().addListener((propiedad, anterior, indice) -> {
            switch (indice.intValue()) {
                case 0 -> carrerasController.recargar();
                case 1 -> materiasController.recargar();
                case 2 -> planController.recargar();
                default -> { }
            }
        });
    }
}
