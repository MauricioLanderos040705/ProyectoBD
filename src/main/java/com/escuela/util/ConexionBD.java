package com.escuela.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class ConexionBD {

    private ConexionBD() {
    }

    /**
     * Abre una conexión nueva. Quien la use debe cerrarla con try-with-resources.
     */
    public static Connection getConexion() throws SQLException {
        Properties configuracion = new Properties();

        try (InputStream archivo = ConexionBD.class.getResourceAsStream("/config.properties")) {
            if (archivo == null) {
                throw new SQLException(
                        "Falta config.properties. Copia config.example.properties y configura MySQL.");
            }

            configuracion.load(new InputStreamReader(archivo, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new SQLException("No se pudo leer config.properties.", e);
        }

        String url = configuracion.getProperty("db.url", "").trim();
        String usuario = configuracion.getProperty("db.usuario", "").trim();
        String password = configuracion.getProperty("db.password");

        if (url.isBlank() || usuario.isBlank() || password == null) {
            throw new SQLException(
                    "Revisa db.url, db.usuario y db.password en config.properties.");
        }

        return DriverManager.getConnection(url, usuario, password);
    }
}
