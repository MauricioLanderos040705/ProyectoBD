package com.escuela.dao.impl;

import com.escuela.dao.ConceptoPagoDAO;
import com.escuela.model.ConceptoPago;
import com.escuela.util.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ConceptoPagoDAOImpl implements ConceptoPagoDAO {

    @Override
    public List<ConceptoPago> listar() throws SQLException {
        List<ConceptoPago> conceptos = new ArrayList<>();
        String sql = "SELECT id, descripcion, monto_base FROM conceptos_pago ORDER BY descripcion, id";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                conceptos.add(new ConceptoPago(resultado.getInt("id"), resultado.getString("descripcion"),
                        resultado.getBigDecimal("monto_base")));
            }
        }
        return conceptos;
    }
}
