package com.escuela.dao;

import com.escuela.model.Calificacion;
import java.sql.SQLException;
import java.util.List;

public interface CalificacionDAO {

    List<Calificacion> listar() throws SQLException;

    List<Calificacion> buscar(String texto) throws SQLException;

    void guardar(Calificacion calificacion) throws SQLException;

    void actualizar(Calificacion calificacion) throws SQLException;

    void eliminar(int id) throws SQLException;
}
