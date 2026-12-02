package com.escuela.dao;

import com.escuela.model.Grupo;
import java.sql.SQLException;
import java.util.List;

public interface GrupoDAO {

    List<Grupo> listar() throws SQLException;

    List<Grupo> buscar(String texto) throws SQLException;

    void guardar(Grupo grupo) throws SQLException;

    void actualizar(Grupo grupo) throws SQLException;

    void eliminar(int id) throws SQLException;
}
