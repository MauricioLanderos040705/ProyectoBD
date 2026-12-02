package com.escuela.dao.impl;

import com.escuela.dao.ConceptoPagoDAO;
import com.escuela.model.ConceptoPago;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ConceptoPagoDAOImpl implements ConceptoPagoDAO {

    @Override
    public List<ConceptoPago> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<ConceptoPago> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<ConceptoPago> conceptos = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT id, descripcion, monto_base
                FROM conceptos_pago
                WHERE CAST(id AS CHAR) = ? OR descripcion LIKE ? ESCAPE '!'
                ORDER BY descripcion, id
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, filtro);
            consulta.setString(2, patron);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    conceptos.add(new ConceptoPago(resultado.getInt("id"), resultado.getString("descripcion"),
                            resultado.getBigDecimal("monto_base")));
                }
            }
        }
        return conceptos;
    }

    @Override
    public void guardar(ConceptoPago conceptoPago) throws SQLException {
        Sesion.exigirAdministrador();
        validar(conceptoPago);
        String sql = "INSERT INTO conceptos_pago (descripcion, monto_base) VALUES (?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, conceptoPago);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del registro.");
                }
                conceptoPago.setId(claves.getInt(1));
            }
        }
    }

    @Override
    public void actualizar(ConceptoPago conceptoPago) throws SQLException {
        Sesion.exigirAdministrador();
        validar(conceptoPago);
        String sql = "UPDATE conceptos_pago SET descripcion = ?, monto_base = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, conceptoPago);
            consulta.setInt(3, conceptoPago.getId());
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        }
    }

    private void validar(ConceptoPago conceptoPago) {
        String descripcion = conceptoPago.getDescripcion();
        if (descripcion == null || descripcion.isBlank() || descripcion.length() > 150) {
            throw new IllegalArgumentException("Escribe una descripción de hasta 150 caracteres.");
        }
        BigDecimal monto = conceptoPago.getMontoBase();
        if (monto == null || monto.compareTo(BigDecimal.ZERO) < 0
                || monto.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("El monto base debe estar entre 0 y 99999999.99.");
        }
        if (monto.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("El monto base admite hasta dos decimales.");
        }
    }

    private void prepararDatos(PreparedStatement consulta, ConceptoPago conceptoPago) throws SQLException {
        consulta.setString(1, conceptoPago.getDescripcion());
        consulta.setBigDecimal(2, conceptoPago.getMontoBase());
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM conceptos_pago WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar el concepto de pago porque tiene pagos relacionados.", e);
            }
            throw e;
        }
    }
}
