package com.escuela.dao.impl;

import com.escuela.dao.PagoDAO;
import com.escuela.model.Alumno;
import com.escuela.model.Carrera;
import com.escuela.model.ConceptoPago;
import com.escuela.model.Pago;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PagoDAOImpl implements PagoDAO {

    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("99999999.99");

    @Override
    public List<Pago> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Pago> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Pago> pagos = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT p.id AS pago_id, p.monto, p.fecha,
                       a.id AS alumno_id, a.nombre, a.apellidos, a.fecha_nacimiento, a.correo,
                       c.id AS carrera_id, c.nombre AS carrera_nombre, c.duracion_semestres,
                       cp.id AS concepto_id, cp.descripcion, cp.monto_base
                FROM pagos p
                JOIN alumnos a ON a.id = p.alumno_id
                JOIN carreras c ON c.id = a.carrera_id
                JOIN conceptos_pago cp ON cp.id = p.concepto_id
                WHERE CAST(p.id AS CHAR) = ?
                   OR CONCAT(a.nombre, ' ', a.apellidos) LIKE ? ESCAPE '!'
                   OR a.correo LIKE ? ESCAPE '!'
                   OR cp.descripcion LIKE ? ESCAPE '!'
                   OR CAST(p.fecha AS CHAR) LIKE ? ESCAPE '!'
                ORDER BY p.fecha DESC, p.id DESC
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, filtro);
            for (int parametro = 2; parametro <= 5; parametro++) {
                consulta.setString(parametro, patron);
            }
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    Carrera carrera = new Carrera(resultado.getInt("carrera_id"),
                            resultado.getString("carrera_nombre"), resultado.getInt("duracion_semestres"));
                    Alumno alumno = new Alumno(resultado.getInt("alumno_id"), resultado.getString("nombre"),
                            resultado.getString("apellidos"), resultado.getDate("fecha_nacimiento").toLocalDate(),
                            resultado.getString("correo"), carrera);
                    ConceptoPago concepto = new ConceptoPago(resultado.getInt("concepto_id"),
                            resultado.getString("descripcion"), resultado.getBigDecimal("monto_base"));
                    pagos.add(new Pago(resultado.getInt("pago_id"), alumno, concepto,
                            resultado.getBigDecimal("monto"), resultado.getDate("fecha").toLocalDate()));
                }
            }
        }
        return pagos;
    }

    @Override
    public void guardar(Pago pago) throws SQLException {
        Sesion.exigirAdministrador();
        validar(pago);
        String sql = "INSERT INTO pagos (alumno_id, concepto_id, monto, fecha) VALUES (?, ?, ?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, pago);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del pago.");
                }
                pago.setId(claves.getInt(1));
            }
        }
    }

    @Override
    public void actualizar(Pago pago) throws SQLException {
        Sesion.exigirAdministrador();
        validar(pago);
        String sql = "UPDATE pagos SET alumno_id = ?, concepto_id = ?, monto = ?, fecha = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, pago);
            consulta.setInt(5, pago.getId());
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El pago ya no existe. Actualiza el listado.");
            }
        }
    }

    private void validar(Pago pago) {
        if (pago.getAlumno() == null || pago.getAlumno().getId() < 1
                || pago.getConcepto() == null || pago.getConcepto().getId() < 1) {
            throw new IllegalArgumentException("Selecciona un alumno y un concepto de pago.");
        }
        BigDecimal monto = pago.getMonto();
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0 || monto.compareTo(MONTO_MAXIMO) > 0) {
            throw new IllegalArgumentException("El monto debe ser mayor que 0 y no superar 99999999.99.");
        }
        if (monto.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("El monto admite hasta dos decimales.");
        }
        if (pago.getFecha() == null || pago.getFecha().getYear() < 1000 || pago.getFecha().getYear() > 9999) {
            throw new IllegalArgumentException("Selecciona una fecha con un año entre 1000 y 9999.");
        }
    }

    private void prepararDatos(PreparedStatement consulta, Pago pago) throws SQLException {
        consulta.setInt(1, pago.getAlumno().getId());
        consulta.setInt(2, pago.getConcepto().getId());
        consulta.setBigDecimal(3, pago.getMonto());
        consulta.setDate(4, Date.valueOf(pago.getFecha()));
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM pagos WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        }
    }
}
