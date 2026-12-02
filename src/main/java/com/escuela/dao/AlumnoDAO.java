package com.escuela.dao;

import com.escuela.model.Alumno;
import java.sql.SQLException;
import java.util.List;

public interface AlumnoDAO {

    List<Alumno> listar() throws SQLException;

    List<Alumno> buscar(String texto) throws SQLException;

    void guardar(Alumno alumno) throws SQLException;

    void actualizar(Alumno alumno) throws SQLException;

    void eliminar(int id) throws SQLException;
}
