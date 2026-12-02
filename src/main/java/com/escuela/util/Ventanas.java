package com.escuela.util;

import com.escuela.model.Rol;
import java.io.IOException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.Window;

public final class Ventanas {

    private Ventanas() {
    }

    public static void mostrarLogin(Stage ventana) throws IOException {
        cargar(ventana, "login.fxml", 1020, 700);
        ventana.setMinWidth(920);
        ventana.setMinHeight(640);
    }

    public static void mostrarInicio(Stage ventana) throws IOException {
        if (Sesion.getUsuario() == null) {
            throw new SecurityException("Inicia sesión para continuar.");
        }
        if (Sesion.getUsuario().getRol() == Rol.ADMIN) {
            cargar(ventana, "principal.fxml", 1200, 780);
            ventana.setMinWidth(1080);
            ventana.setMinHeight(700);
        } else {
            cargar(ventana, "inicio_alumno.fxml", 1240, 780);
            ventana.setMinWidth(1100);
            ventana.setMinHeight(700);
        }
    }

    public static void cerrarSesion(Stage principal) throws IOException {
        Sesion.cerrar();
        cerrarSecundarias(principal);
        mostrarLogin(principal);
    }

    public static void cerrarSecundarias(Stage principal) {
        for (Window actual : Window.getWindows().toArray(Window[]::new)) {
            if (actual != principal) {
                actual.hide();
            }
        }
    }

    private static void cargar(Stage ventana, String archivo, int ancho, int alto) throws IOException {
        FXMLLoader cargador = new FXMLLoader(Ventanas.class.getResource("/fxml/" + archivo));
        Scene escena = new Scene(cargador.load(), ancho, alto);
        escena.getStylesheets().add(Ventanas.class.getResource("/css/estilos.css").toExternalForm());
        ventana.setMinWidth(0);
        ventana.setMinHeight(0);
        ventana.setTitle("Linces · Sistema Escolar");
        ventana.setScene(escena);
        ventana.show();
    }
}
