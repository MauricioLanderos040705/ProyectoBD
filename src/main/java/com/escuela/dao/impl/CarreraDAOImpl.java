package com.escuela.dao.impl;

import com.escuela.dao.CarreraDAO;
import com.escuela.model.Carrera;
import com.escuela.util.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CarreraDAOImpl implements CarreraDAO {

    @Override
    public List<Carrera> listar() throws SQLException {
        List<Carrera> carreras = new ArrayList<>();
        String sql = "SELECT id, nombre FROM carreras ORDER BY nombre";

        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                carreras.add(new Carrera(resultado.getInt("id"), resultado.getString("nombre")));
            }
        }
        return carreras;
    }
}
