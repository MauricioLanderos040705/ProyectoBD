package com.escuela.dao;

import com.escuela.model.Periodo;
import java.sql.SQLException;
import java.util.List;

public interface PeriodoDAO {

    List<Periodo> listar() throws SQLException;
}
