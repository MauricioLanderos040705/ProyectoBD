import com.escuela.util.ConexionBD;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class DatosVerificacion {

    public static void main(String[] args) throws Exception {
        // Datos mínimos y estables para las verificaciones de cada módulo.
        // El ejemplo completo que usa el alumno está en sql/datos_prueba.sql.
        try (Connection conexion = ConexionBD.getConexion()) {
            conexion.setAutoCommit(false);
            try (Statement sql = conexion.createStatement()) {
                try (ResultSet resultado = sql.executeQuery("SELECT COUNT(*) FROM carreras")) {
                    resultado.next();
                    if (resultado.getInt(1) != 0) {
                        throw new IllegalStateException("La verificación requiere una base escolar vacía.");
                    }
                }
                sql.executeUpdate("INSERT INTO carreras VALUES (1,'Ingeniería en Sistemas Computacionales',9)");
                sql.executeUpdate("INSERT INTO departamentos VALUES (1,'Sistemas')");
                sql.executeUpdate("INSERT INTO periodos VALUES (1,'2026-2','2026-08-17','2026-12-11')");
                sql.executeUpdate("INSERT INTO aulas VALUES (1,'A','101',30)");
                sql.executeUpdate("INSERT INTO conceptos_pago VALUES (1,'Inscripción',1500),(2,'Colegiatura',1200)");
                sql.executeUpdate("INSERT INTO alumnos VALUES (1,'Sofía','Rivera Luna','2006-04-12','sofia.rivera@example.com',1)");
                sql.executeUpdate("INSERT INTO profesores VALUES (1,'Daniel','Torres Vega','daniel.torres@example.com',1)");
                sql.executeUpdate("INSERT INTO materias VALUES (1,'Bases de Datos',5,1)");
                sql.executeUpdate("INSERT INTO plan_estudios VALUES (1,1,1)");
                sql.executeUpdate("INSERT INTO grupos VALUES (1,1,1,1,1,25)");
                sql.executeUpdate("INSERT INTO inscripciones VALUES (1,1,1,'2026-08-18')");
                conexion.commit();
            } catch (Exception error) {
                conexion.rollback();
                throw error;
            }
        }
        System.out.println("Datos mínimos de verificación cargados.");
    }
}
