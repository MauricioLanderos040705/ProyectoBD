import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;

// Solo se usa en las verificaciones remotas para revisar el diseño real.
public class CapturasInterfaz {

    public static void guardar(Stage ventana, String nombre) throws Exception {
        ventana.getScene().getRoot().applyCss();
        ventana.getScene().getRoot().layout();
        WritableImage imagen = ventana.getScene().snapshot(null);
        int ancho = (int) imagen.getWidth();
        int alto = (int) imagen.getHeight();
        int[] pixeles = new int[ancho * alto];
        imagen.getPixelReader().getPixels(0, 0, ancho, alto, PixelFormat.getIntArgbInstance(),
                pixeles, 0, ancho);
        BufferedImage archivo = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        archivo.setRGB(0, 0, ancho, alto, pixeles, 0, ancho);
        Path carpeta = Path.of("target", "capturas");
        Files.createDirectories(carpeta);
        ImageIO.write(archivo, "png", carpeta.resolve(nombre + ".png").toFile());
        System.out.println("Captura guardada: " + nombre);
    }
}
