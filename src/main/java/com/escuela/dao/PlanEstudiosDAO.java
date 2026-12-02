package com.escuela.dao;

import com.escuela.model.PlanEstudios;
import java.sql.SQLException;
import java.util.List;

public interface PlanEstudiosDAO {

    List<PlanEstudios> listar() throws SQLException;

    List<PlanEstudios> buscar(String texto) throws SQLException;

    void guardar(PlanEstudios plan) throws SQLException;

    void actualizar(PlanEstudios anterior, PlanEstudios actual) throws SQLException;

    void eliminar(int carreraId, int materiaId) throws SQLException;
}
