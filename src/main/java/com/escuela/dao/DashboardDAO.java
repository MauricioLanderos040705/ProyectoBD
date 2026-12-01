package com.escuela.dao;

import com.escuela.model.ResumenDashboard;
import java.sql.SQLException;

public interface DashboardDAO {

    ResumenDashboard obtenerResumen() throws SQLException;
}
