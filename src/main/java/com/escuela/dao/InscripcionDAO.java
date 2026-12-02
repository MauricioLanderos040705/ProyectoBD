package com.escuela.dao;

import com.escuela.model.Inscripcion;
import java.sql.SQLException;
import java.util.List;

public interface InscripcionDAO {

    List<Inscripcion> listar() throws SQLException;

    List<Inscripcion> buscar(String texto) throws SQLException;

    void guardar(Inscripcion inscripcion) throws SQLException;

    void actualizar(Inscripcion inscripcion) throws SQLException;

    void eliminar(int id) throws SQLException;
}
