package com.escuela.util;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;

public class Dialogos {

    private Dialogos() {
    }

    public static boolean confirmarEliminacion(Node origen, String descripcion) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION);
        alerta.initOwner(origen.getScene().getWindow());
        alerta.setTitle("Eliminar registro");
        alerta.setHeaderText("¿Eliminar el registro seleccionado?");
        alerta.setContentText(descripcion + "\nEsta acción no se puede deshacer.");
        ButtonType cancelar = new ButtonType("Cancelar", ButtonData.CANCEL_CLOSE);
        ButtonType eliminar = new ButtonType("Eliminar", ButtonData.OK_DONE);
        alerta.getButtonTypes().setAll(cancelar, eliminar);
        ((Button) alerta.getDialogPane().lookupButton(eliminar)).setDefaultButton(false);
        ((Button) alerta.getDialogPane().lookupButton(cancelar)).setDefaultButton(true);
        return alerta.showAndWait().orElse(cancelar) == eliminar;
    }
}
