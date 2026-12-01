import com.escuela.App;
import com.escuela.util.ConexionBD;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class VerificarBase {

    public static void main(String[] args) throws Exception {
        Path configuracion = Path.of("target/classes/config.properties");

        try {
            ConexionBD.getConexion();
            throw new AssertionError("Debe avisar cuando falta config.properties.");
        } catch (SQLException error) {
            if (!error.getMessage().contains("Falta config.properties")) {
                throw error;
            }
        }

        Files.writeString(configuracion, "db.url=\ndb.usuario=\ndb.password=\n");
        try {
            ConexionBD.getConexion();
            throw new AssertionError("Debe rechazar una configuración incompleta.");
        } catch (SQLException error) {
            if (!error.getMessage().contains("Revisa db.url")) {
                throw error;
            }
        }

        Files.copy(Path.of("src/main/resources/config.properties"), configuracion,
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        try (Connection conexion = ConexionBD.getConexion();
             var consulta = conexion.prepareStatement(
                     "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ?");
        ) {
            consulta.setString(1, "escuela");
            try (ResultSet resultado = consulta.executeQuery()) {
                resultado.next();
                if (resultado.getInt(1) != 15) {
                    throw new AssertionError("Se esperaban las 15 tablas de escuela.");
                }
            }
            System.out.println("JDBC conectado a MySQL " + conexion.getMetaData().getDatabaseProductVersion());
        }

        CountDownLatch terminado = new CountDownLatch(1);
        AtomicReference<Throwable> fallo = new AtomicReference<>();
        Platform.startup(() -> {
            try {
                Stage ventana = new Stage();
                new App().start(ventana);
                Button boton = (Button) ventana.getScene().lookup("#botonConexion");
                Label estado = (Label) ventana.getScene().lookup("#estadoConexion");
                if (boton == null || estado == null) {
                    throw new AssertionError("No se cargaron los controles FXML.");
                }
                estado.textProperty().addListener((propiedad, anterior, actual) -> {
                    if (actual.equals("Conexión con MySQL establecida.")) {
                        System.out.println("JavaFX cargó FXML y CSS y el botón confirmó la conexión.");
                        ventana.close();
                        terminado.countDown();
                    } else if (actual.startsWith("No se pudo conectar")) {
                        fallo.set(new AssertionError(actual));
                        ventana.close();
                        terminado.countDown();
                    }
                });
                boton.fire();
            } catch (Throwable error) {
                fallo.set(error);
                terminado.countDown();
            }
        });

        boolean completo = terminado.await(30, TimeUnit.SECONDS);
        Platform.exit();
        if (!completo) {
            throw new AssertionError("La prueba de la ventana agotó el tiempo.");
        }
        if (fallo.get() != null) {
            throw new AssertionError("Falló la ventana inicial.", fallo.get());
        }
        System.out.println("Base Maven, JavaFX y ConexionBD verificada.");
    }
}
