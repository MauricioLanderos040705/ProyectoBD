package com.escuela.dao;

import com.escuela.model.Departamento;
import java.sql.SQLException;
import java.util.List;

public interface DepartamentoDAO {

    List<Departamento> listar() throws SQLException;

    List<Departamento> buscar(String texto) throws SQLException;

    void guardar(Departamento departamento) throws SQLException;

    void actualizar(Departamento departamento) throws SQLException;

    void eliminar(int id) throws SQLException;
}
