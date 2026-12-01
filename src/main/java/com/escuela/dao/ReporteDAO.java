package com.escuela.dao;

import com.escuela.model.AlumnoGrupo;
import com.escuela.model.FilaBoleta;
import com.escuela.model.PagoPendiente;
import java.sql.SQLException;
import java.util.List;

public interface ReporteDAO {

    List<FilaBoleta> obtenerBoleta(int alumnoId, int periodoId) throws SQLException;

    List<AlumnoGrupo> obtenerListaGrupo(int grupoId) throws SQLException;

    // Un alumnoId de 0 incluye a todos los alumnos.
    List<PagoPendiente> obtenerPagosPendientes(int alumnoId) throws SQLException;
}
