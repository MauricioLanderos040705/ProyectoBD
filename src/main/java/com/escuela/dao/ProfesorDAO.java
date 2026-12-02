package com.escuela.dao;

import com.escuela.model.Profesor;
import java.sql.SQLException;
import java.util.List;

public interface ProfesorDAO {

    List<Profesor> listar() throws SQLException;

    List<Profesor> buscar(String texto) throws SQLException;

    void guardar(Profesor profesor) throws SQLException;

    void actualizar(Profesor profesor) throws SQLException;

    void eliminar(int id) throws SQLException;
}
