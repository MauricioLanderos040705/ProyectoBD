package com.escuela.ui;

import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;

// Un emblema vectorial: se mantiene nítido al cambiar el tamaño de la ventana.
public class Insignia extends Region {

    private final Pane dibujo = new Pane();

    public Insignia() {
        setPrefSize(88, 88);
        setMinSize(48, 48);
        setAccessibleText("Lince · TecNM en Celaya");
        Circle fondo = new Circle(50, 50, 47, Color.web("#002B20"));
        fondo.setStroke(Color.web("#C9AA71"));
        fondo.setStrokeWidth(1.2);
        Circle aro = new Circle(50, 50, 41, Color.TRANSPARENT);
        aro.setStroke(Color.web("#577060"));
        aro.setStrokeWidth(0.5);
        dibujo.getChildren().addAll(fondo, aro);
        agregar("M24 19 L43 31 L60 29 L72 15 L72 40 L83 56 L72 72 L59 81 L48 76 L32 79 L36 67 L23 57 L30 43 Z",
                "#C9AA71", "#F1EBDD", 1.2);
        agregar("M27 24 L39 37 L32 43 Z M68 23 L65 39 L71 42 Z", "#002B20", null, 0);
        agregar("M34 47 L48 46 L55 53 L44 52 Z M59 49 L70 46 L73 52 L64 54 Z", "#002B20", null, 0);
        agregar("M39 48 L47 48 L49 50 L43 50 Z M63 50 L69 49 L68 51 Z", "#F1EBDD", null, 0);
        agregar("M37 58 Q49 55 57 62 Q66 57 75 58 L70 68 L60 76 L48 71 L39 73 L43 65 Z",
                "#F1EBDD", "#002B20", 1.4);
        agregar("M54 60 L63 60 L60 65 L57 65 Z", "#002B20", null, 0);
        agregar("M59 65 L59 69 L52 68 M59 69 L65 68 M34 56 L47 59 M33 61 L46 62 M69 59 L79 56 M69 63 L78 62",
                null, "#002B20", 1);
        dibujo.setManaged(false);
        getChildren().add(dibujo);
        setMouseTransparent(true);
    }

    private void agregar(String trazo, String relleno, String borde, double grosor) {
        SVGPath figura = new SVGPath();
        figura.setContent(trazo);
        figura.setFill(relleno == null ? Color.TRANSPARENT : Color.web(relleno));
        if (borde != null) {
            figura.setStroke(Color.web(borde));
            figura.setStrokeWidth(grosor);
        }
        dibujo.getChildren().add(figura);
    }

    @Override
    protected void layoutChildren() {
        dibujo.resize(100, 100);
        double escala = Math.min(getWidth(), getHeight()) / 100;
        dibujo.setScaleX(escala);
        dibujo.setScaleY(escala);
        dibujo.relocate((getWidth() - 100) / 2, (getHeight() - 100) / 2);
    }
}
