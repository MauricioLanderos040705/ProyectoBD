package com.escuela.dao;

import com.escuela.model.Asistencia;
import java.sql.SQLException;
import java.util.List;

public interface AsistenciaDAO {

    List<Asistencia> listar() throws SQLException;

    List<Asistencia> buscar(String texto) throws SQLException;

    void guardar(Asistencia asistencia) throws SQLException;

    void actualizar(Asistencia asistencia) throws SQLException;

    void eliminar(int id) throws SQLException;
}
