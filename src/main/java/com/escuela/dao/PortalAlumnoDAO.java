package com.escuela.dao;

import com.escuela.model.PortalAlumno;
import java.sql.SQLException;

public interface PortalAlumnoDAO {

    PortalAlumno obtenerDatos() throws SQLException;
}
