package com.escuela.dao.impl;

import com.escuela.dao.DashboardDAO;
import com.escuela.model.ResumenDashboard;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DashboardDAOImpl implements DashboardDAO {

    @Override
    public ResumenDashboard obtenerResumen() throws SQLException {
        Sesion.exigirAdministrador();
        String sql = """
                SELECT (SELECT COUNT(*) FROM alumnos) AS alumnos,
                       (SELECT COUNT(*) FROM profesores) AS profesores,
                       (SELECT COUNT(*) FROM grupos) AS grupos,
                       (SELECT COUNT(*) FROM inscripciones) AS inscripciones,
                       COUNT(*) AS pagos,
                       COALESCE(SUM(monto), 0) AS importe_recibido
                FROM pagos
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {
            resultado.next();
            return new ResumenDashboard(resultado.getLong("alumnos"), resultado.getLong("profesores"),
                    resultado.getLong("grupos"), resultado.getLong("inscripciones"),
                    resultado.getLong("pagos"), resultado.getBigDecimal("importe_recibido"));
        }
    }
}
