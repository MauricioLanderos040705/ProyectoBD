package com.escuela.util;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Label;

/** Ejecuta consultas en segundo plano y actualiza los controles en JavaFX. */
public class TareasBD {

    private final Node contenido;
    private final Label estado;
    private boolean ocupada;

    public TareasBD(Node contenido, Label estado) {
        this.contenido = contenido;
        this.estado = estado;
    }

    public <T> void ejecutar(Callable<T> operacion, Consumer<T> alTerminar, String mensaje) {
        if (ocupada) {
            return;
        }
        long versionSesion = Sesion.getVersion();
        ocupada = true;
        contenido.setDisable(true);
        estado.setText(mensaje);

        Task<T> tarea = new Task<>() {
            @Override
            protected T call() throws Exception {
                return operacion.call();
            }
        };
        tarea.setOnSucceeded(evento -> {
            ocupada = false;
            if (Sesion.getVersion() != versionSesion) {
                return;
            }
            contenido.setDisable(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(evento -> {
            ocupada = false;
            if (Sesion.getVersion() != versionSesion) {
                return;
            }
            contenido.setDisable(false);
            if (tarea.getException() instanceof IllegalArgumentException
                    || tarea.getException() instanceof SecurityException) {
                estado.setText(tarea.getException().getMessage());
            } else if (tarea.getException() instanceof SQLIntegrityConstraintViolationException) {
                estado.setText("Revisa los datos relacionados. Ya existe un registro con esos datos o falta una relación.");
            } else {
                estado.setText("No se pudo completar la operación. Revisa MySQL y vuelve a intentar.");
            }
        });
        Thread hilo = new Thread(tarea);
        hilo.setDaemon(true);
        hilo.start();
    }
}
