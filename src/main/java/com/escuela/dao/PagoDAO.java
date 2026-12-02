package com.escuela.dao;

import com.escuela.model.Pago;
import java.sql.SQLException;
import java.util.List;

public interface PagoDAO {

    List<Pago> listar() throws SQLException;

    List<Pago> buscar(String texto) throws SQLException;

    void guardar(Pago pago) throws SQLException;

    void actualizar(Pago pago) throws SQLException;

    void eliminar(int id) throws SQLException;
}
