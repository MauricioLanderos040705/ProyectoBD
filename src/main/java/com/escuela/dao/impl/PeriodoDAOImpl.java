package com.escuela.dao.impl;

import com.escuela.dao.PeriodoDAO;
import com.escuela.model.Periodo;
import com.escuela.util.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PeriodoDAOImpl implements PeriodoDAO {

    @Override
    public List<Periodo> listar() throws SQLException {
        List<Periodo> periodos = new ArrayList<>();
        String sql = "SELECT id, nombre, inicio, fin FROM periodos ORDER BY inicio DESC, id";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                periodos.add(new Periodo(resultado.getInt("id"), resultado.getString("nombre"),
                        resultado.getDate("inicio").toLocalDate(), resultado.getDate("fin").toLocalDate()));
            }
        }
        return periodos;
    }
}
