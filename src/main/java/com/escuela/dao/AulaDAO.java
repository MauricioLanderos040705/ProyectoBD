package com.escuela.dao;

import com.escuela.model.Aula;
import java.sql.SQLException;
import java.util.List;

public interface AulaDAO {

    List<Aula> listar() throws SQLException;
}
