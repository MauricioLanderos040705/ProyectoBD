package com.escuela.controller;

import com.escuela.util.Sesion;
import com.escuela.util.Ventanas;

import com.escuela.dao.DashboardDAO;
import com.escuela.dao.impl.DashboardDAOImpl;
import com.escuela.util.ConexionBD;
import com.escuela.util.TareasBD;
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

    private final DashboardDAO dashboardDAO = new DashboardDAOImpl();
    private TareasBD tareasDashboard;

    private Stage ventanaAlumnos;
    private Stage ventanaProfesores;
    private Stage ventanaAcademico;
    private Stage ventanaGruposHorarios;
    private Stage ventanaInscripciones;
    private Stage ventanaEvaluaciones;
    private Stage ventanaPagos;
    private Stage ventanaCatalogos;
    private Stage ventanaReportes;
    private Stage ventanaUsuarios;

    @FXML
    private Button botonConexion;

    @FXML
    private Label estadoConexion;

    @FXML private Label usuarioActual;
    @FXML private Button botonActualizar;
    @FXML private Label totalAlumnos;
    @FXML private Label totalProfesores;
    @FXML private Label totalGrupos;
    @FXML private Label totalInscripciones;
    @FXML private Label totalPagos;
    @FXML private Label importeRecibido;
    @FXML private Label estadoDashboard;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        usuarioActual.setText("Administrador: " + Sesion.getUsuario().getNombreUsuario());
        tareasDashboard = new TareasBD(botonActualizar, estadoDashboard);
        actualizarTotales();
    }

    @FXML
    private void actualizarTotales() {
        Sesion.exigirAdministrador();
        tareasDashboard.ejecutar(() -> dashboardDAO.obtenerResumen(), resumen -> {
            totalAlumnos.setText(String.valueOf(resumen.getAlumnos()));
            totalProfesores.setText(String.valueOf(resumen.getProfesores()));
            totalGrupos.setText(String.valueOf(resumen.getGrupos()));
            totalInscripciones.setText(String.valueOf(resumen.getInscripciones()));
            totalPagos.setText(String.valueOf(resumen.getPagos()));
            importeRecibido.setText(resumen.getImporteRecibido().setScale(2).toPlainString());
            estadoDashboard.setText("Totales actualizados.");
        }, "Actualizando totales...");
    }

    @FXML
    private void abrirAlumnos() {
        Sesion.exigirAdministrador();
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
    private void abrirProfesores() {
        Sesion.exigirAdministrador();
        if (ventanaProfesores != null && ventanaProfesores.isShowing()) {
            ventanaProfesores.toFront();
            return;
        }

        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/profesores.fxml"));
            Scene escena = new Scene(cargador.load(), 1100, 650);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

            ventanaProfesores = new Stage();
            ventanaProfesores.initOwner(botonConexion.getScene().getWindow());
            ventanaProfesores.setTitle("Profesores");
            ventanaProfesores.setMinWidth(1000);
            ventanaProfesores.setMinHeight(620);
            ventanaProfesores.setScene(escena);
            ventanaProfesores.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el módulo de profesores.");
        }
    }

    @FXML
    private void abrirAcademico() {
        Sesion.exigirAdministrador();
        if (ventanaAcademico != null && ventanaAcademico.isShowing()) {
            ventanaAcademico.toFront();
            return;
        }

        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/academico.fxml"));
            Scene escena = new Scene(cargador.load(), 1100, 700);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

            ventanaAcademico = new Stage();
            ventanaAcademico.initOwner(botonConexion.getScene().getWindow());
            ventanaAcademico.setTitle("Carreras y materias");
            ventanaAcademico.setMinWidth(1000);
            ventanaAcademico.setMinHeight(650);
            ventanaAcademico.setScene(escena);
            ventanaAcademico.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el módulo de carreras y materias.");
        }
    }

    @FXML
    private void abrirGruposHorarios() {
        Sesion.exigirAdministrador();
        if (ventanaGruposHorarios != null && ventanaGruposHorarios.isShowing()) {
            ventanaGruposHorarios.toFront();
            return;
        }

        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/grupos_horarios.fxml"));
            Scene escena = new Scene(cargador.load(), 1200, 750);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

            ventanaGruposHorarios = new Stage();
            ventanaGruposHorarios.initOwner(botonConexion.getScene().getWindow());
            ventanaGruposHorarios.setTitle("Grupos y horarios");
            ventanaGruposHorarios.setMinWidth(1100);
            ventanaGruposHorarios.setMinHeight(700);
            ventanaGruposHorarios.setScene(escena);
            ventanaGruposHorarios.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el módulo de grupos y horarios.");
        }
    }

    @FXML
    private void abrirInscripciones() {
        Sesion.exigirAdministrador();
        if (ventanaInscripciones != null && ventanaInscripciones.isShowing()) {
            ventanaInscripciones.toFront();
            return;
        }

        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/inscripciones.fxml"));
            Scene escena = new Scene(cargador.load(), 1200, 750);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

            ventanaInscripciones = new Stage();
            ventanaInscripciones.initOwner(botonConexion.getScene().getWindow());
            ventanaInscripciones.setTitle("Inscripciones");
            ventanaInscripciones.setMinWidth(1100);
            ventanaInscripciones.setMinHeight(700);
            ventanaInscripciones.setScene(escena);
            ventanaInscripciones.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el módulo de inscripciones.");
        }
    }

    @FXML
    private void abrirEvaluaciones() {
        Sesion.exigirAdministrador();
        if (ventanaEvaluaciones != null && ventanaEvaluaciones.isShowing()) {
            ventanaEvaluaciones.toFront();
            return;
        }

        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/evaluaciones.fxml"));
            Scene escena = new Scene(cargador.load(), 1200, 750);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

            ventanaEvaluaciones = new Stage();
            ventanaEvaluaciones.initOwner(botonConexion.getScene().getWindow());
            ventanaEvaluaciones.setTitle("Calificaciones y asistencias");
            ventanaEvaluaciones.setMinWidth(1100);
            ventanaEvaluaciones.setMinHeight(700);
            ventanaEvaluaciones.setScene(escena);
            ventanaEvaluaciones.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el módulo de calificaciones y asistencias.");
        }
    }

    @FXML
    private void abrirPagos() {
        Sesion.exigirAdministrador();
        if (ventanaPagos != null && ventanaPagos.isShowing()) {
            ventanaPagos.toFront();
            return;
        }

        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/pagos.fxml"));
            Scene escena = new Scene(cargador.load(), 1200, 750);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

            ventanaPagos = new Stage();
            ventanaPagos.initOwner(botonConexion.getScene().getWindow());
            ventanaPagos.setTitle("Pagos");
            ventanaPagos.setMinWidth(1100);
            ventanaPagos.setMinHeight(700);
            ventanaPagos.setScene(escena);
            ventanaPagos.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el módulo de pagos.");
        }
    }

    @FXML
    private void abrirCatalogos() {
        Sesion.exigirAdministrador();
        if (ventanaCatalogos != null && ventanaCatalogos.isShowing()) {
            ventanaCatalogos.toFront();
            return;
        }

        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/catalogos.fxml"));
            Scene escena = new Scene(cargador.load(), 1200, 750);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

            ventanaCatalogos = new Stage();
            ventanaCatalogos.initOwner(botonConexion.getScene().getWindow());
            ventanaCatalogos.setTitle("Catálogos");
            ventanaCatalogos.setMinWidth(1100);
            ventanaCatalogos.setMinHeight(700);
            ventanaCatalogos.setScene(escena);
            ventanaCatalogos.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el módulo de catálogos.");
        }
    }

    @FXML
    private void abrirReportes() {
        Sesion.exigirAdministrador();
        if (ventanaReportes != null && ventanaReportes.isShowing()) {
            ventanaReportes.toFront();
            return;
        }

        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/reportes.fxml"));
            Scene escena = new Scene(cargador.load(), 1200, 750);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());

            ventanaReportes = new Stage();
            ventanaReportes.initOwner(botonConexion.getScene().getWindow());
            ventanaReportes.setTitle("Reportes");
            ventanaReportes.setMinWidth(1100);
            ventanaReportes.setMinHeight(700);
            ventanaReportes.setScene(escena);
            ventanaReportes.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el módulo de reportes.");
        }
    }

    @FXML
    private void probarConexion() {
        Sesion.exigirAdministrador();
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

    @FXML
    private void abrirUsuarios() {
        Sesion.exigirAdministrador();
        if (ventanaUsuarios != null && ventanaUsuarios.isShowing()) {
            ventanaUsuarios.toFront();
            return;
        }
        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/usuarios.fxml"));
            Scene escena = new Scene(cargador.load(), 1100, 650);
            escena.getStylesheets().add(getClass().getResource("/css/estilos.css").toExternalForm());
            ventanaUsuarios = new Stage();
            ventanaUsuarios.initOwner(botonConexion.getScene().getWindow());
            ventanaUsuarios.setTitle("Cuentas de alumnos");
            ventanaUsuarios.setMinWidth(1000);
            ventanaUsuarios.setMinHeight(620);
            ventanaUsuarios.setScene(escena);
            ventanaUsuarios.show();
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir la gestión de cuentas.");
        }
    }

    @FXML
    private void cerrarSesion() {
        try {
            Ventanas.cerrarSesion((Stage) botonConexion.getScene().getWindow());
        } catch (IOException e) {
            estadoConexion.setText("No se pudo abrir el inicio de sesión. Cierra la aplicación y vuelve a entrar.");
        }
    }

}
