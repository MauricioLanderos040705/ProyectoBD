package com.escuela;

import com.escuela.util.Sesion;
import com.escuela.util.Ventanas;
import javafx.application.Application;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage ventana) throws Exception {
        Sesion.cerrar();
        ventana.setOnCloseRequest(evento -> {
            Sesion.cerrar();
            Ventanas.cerrarSecundarias(ventana);
        });
        Ventanas.mostrarLogin(ventana);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
