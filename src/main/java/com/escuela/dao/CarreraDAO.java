package com.escuela.dao;

import com.escuela.model.Carrera;
import java.sql.SQLException;
import java.util.List;

public interface CarreraDAO {

    List<Carrera> listar() throws SQLException;
}
