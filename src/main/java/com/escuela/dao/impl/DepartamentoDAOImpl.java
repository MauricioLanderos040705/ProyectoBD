package com.escuela.dao.impl;

import com.escuela.dao.DepartamentoDAO;
import com.escuela.model.Departamento;
import com.escuela.util.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DepartamentoDAOImpl implements DepartamentoDAO {

    @Override
    public List<Departamento> listar() throws SQLException {
        List<Departamento> departamentos = new ArrayList<>();
        String sql = "SELECT id, nombre FROM departamentos ORDER BY nombre";

        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                departamentos.add(new Departamento(resultado.getInt("id"), resultado.getString("nombre")));
            }
        }
        return departamentos;
    }
}
