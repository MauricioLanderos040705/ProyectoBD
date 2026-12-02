package com.escuela.controller;

import com.escuela.util.Sesion;

import javafx.fxml.FXML;
import javafx.scene.control.TabPane;

public class CatalogosController {

    @FXML private TabPane pestanas;
    @FXML private DepartamentosController departamentosController;
    @FXML private PeriodosController periodosController;
    @FXML private AulasController aulasController;
    @FXML private ConceptosPagoController conceptosController;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        departamentosController.recargar();
        pestanas.getSelectionModel().selectedIndexProperty().addListener((propiedad, anterior, indice) -> {
            switch (indice.intValue()) {
                case 0 -> departamentosController.recargar();
                case 1 -> periodosController.recargar();
                case 2 -> aulasController.recargar();
                case 3 -> conceptosController.recargar();
                default -> { }
            }
        });
    }
}
