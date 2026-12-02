package com.escuela.dao;

import com.escuela.model.Periodo;
import java.sql.SQLException;
import java.util.List;

public interface PeriodoDAO {

    List<Periodo> listar() throws SQLException;

    List<Periodo> buscar(String texto) throws SQLException;

    void guardar(Periodo periodo) throws SQLException;

    void actualizar(Periodo periodo) throws SQLException;

    void eliminar(int id) throws SQLException;
}
