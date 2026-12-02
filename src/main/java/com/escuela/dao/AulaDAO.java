package com.escuela.dao;

import com.escuela.model.Aula;
import java.sql.SQLException;
import java.util.List;

public interface AulaDAO {

    List<Aula> listar() throws SQLException;

    List<Aula> buscar(String texto) throws SQLException;

    void guardar(Aula aula) throws SQLException;

    void actualizar(Aula aula) throws SQLException;

    void eliminar(int id) throws SQLException;
}
