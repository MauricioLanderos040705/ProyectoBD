package com.escuela.dao.impl;

import com.escuela.dao.AulaDAO;
import com.escuela.model.Aula;
import com.escuela.util.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AulaDAOImpl implements AulaDAO {

    @Override
    public List<Aula> listar() throws SQLException {
        List<Aula> aulas = new ArrayList<>();
        String sql = "SELECT id, edificio, numero, capacidad FROM aulas ORDER BY edificio, numero, id";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                aulas.add(new Aula(resultado.getInt("id"), resultado.getString("edificio"),
                        resultado.getString("numero"), resultado.getInt("capacidad")));
            }
        }
        return aulas;
    }
}
