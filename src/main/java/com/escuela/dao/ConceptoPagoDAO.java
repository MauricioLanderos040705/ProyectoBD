package com.escuela.dao;

import com.escuela.model.ConceptoPago;
import java.sql.SQLException;
import java.util.List;

public interface ConceptoPagoDAO {

    List<ConceptoPago> listar() throws SQLException;

    List<ConceptoPago> buscar(String texto) throws SQLException;

    void guardar(ConceptoPago conceptoPago) throws SQLException;

    void actualizar(ConceptoPago conceptoPago) throws SQLException;

    void eliminar(int id) throws SQLException;
}
