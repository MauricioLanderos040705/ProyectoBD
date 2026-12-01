package com.escuela.dao;

import com.escuela.model.Departamento;
import java.sql.SQLException;
import java.util.List;

public interface DepartamentoDAO {

    List<Departamento> listar() throws SQLException;
}
