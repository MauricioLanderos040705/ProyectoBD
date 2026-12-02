package com.escuela.dao;

import com.escuela.model.Carrera;
import java.sql.SQLException;
import java.util.List;

public interface CarreraDAO {

    List<Carrera> listar() throws SQLException;

    List<Carrera> buscar(String texto) throws SQLException;

    void guardar(Carrera carrera) throws SQLException;

    void actualizar(Carrera carrera) throws SQLException;

    void eliminar(int id) throws SQLException;
}
