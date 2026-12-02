package com.escuela.dao;

import com.escuela.model.Horario;
import java.sql.SQLException;
import java.util.List;

public interface HorarioDAO {

    List<Horario> listar() throws SQLException;

    List<Horario> buscar(String texto) throws SQLException;

    void guardar(Horario horario) throws SQLException;

    void actualizar(Horario horario) throws SQLException;

    void eliminar(int id) throws SQLException;
}
