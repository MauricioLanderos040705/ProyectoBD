package com.escuela.dao;

import com.escuela.model.ConceptoPago;
import java.sql.SQLException;
import java.util.List;

public interface ConceptoPagoDAO {

    List<ConceptoPago> listar() throws SQLException;
}
