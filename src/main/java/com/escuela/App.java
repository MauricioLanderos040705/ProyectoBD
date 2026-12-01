package com.escuela;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage ventana) throws Exception {
        FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/principal.fxml"));
        Scene escena = new Scene(cargador.load(), 800, 600);
        escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

        ventana.setTitle("Sistema Escolar");
        ventana.setScene(escena);
        ventana.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
