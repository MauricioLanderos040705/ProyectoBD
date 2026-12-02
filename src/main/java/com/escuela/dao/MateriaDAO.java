package com.escuela.dao;

import com.escuela.model.Materia;
import java.sql.SQLException;
import java.util.List;

public interface MateriaDAO {

    List<Materia> listar() throws SQLException;

    List<Materia> buscar(String texto) throws SQLException;

    void guardar(Materia materia) throws SQLException;

    void actualizar(Materia materia) throws SQLException;

    void eliminar(int id) throws SQLException;
}
