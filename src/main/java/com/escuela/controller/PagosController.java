package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.dao.AlumnoDAO;
import com.escuela.dao.ConceptoPagoDAO;
import com.escuela.dao.PagoDAO;
import com.escuela.dao.impl.AlumnoDAOImpl;
import com.escuela.dao.impl.ConceptoPagoDAOImpl;
import com.escuela.dao.impl.PagoDAOImpl;
import com.escuela.model.Alumno;
import com.escuela.model.ConceptoPago;
import com.escuela.model.Pago;
import com.escuela.util.TareasBD;
import com.escuela.util.Dialogos;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class PagosController {

    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("99999999.99");
    private final PagoDAO pagoDAO = new PagoDAOImpl();
    private final AlumnoDAO alumnoDAO = new AlumnoDAOImpl();
    private final ConceptoPagoDAO conceptoDAO = new ConceptoPagoDAOImpl();
    private TareasBD tareas;
    private int pagoId;

    @FXML private VBox contenido;
    @FXML private TableView<Pago> tablaPagos;
    @FXML private TableColumn<Pago, Number> columnaId;
    @FXML private TableColumn<Pago, String> columnaAlumno;
    @FXML private TableColumn<Pago, String> columnaConcepto;
    @FXML private TableColumn<Pago, BigDecimal> columnaMonto;
    @FXML private TableColumn<Pago, LocalDate> columnaFecha;
    @FXML private TextField campoBusqueda;
    @FXML private ComboBox<Alumno> comboAlumno;
    @FXML private ComboBox<ConceptoPago> comboConcepto;
    @FXML private TextField campoMonto;
    @FXML private DatePicker fechaPago;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    private record Catalogos(List<Alumno> alumnos, List<ConceptoPago> conceptos) {
    }

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaPagos.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaAlumno.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getAlumno().toString()));
        columnaConcepto.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getConcepto().getDescripcion()));
        columnaMonto.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getMonto()));
        columnaFecha.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getFecha()));
        tablaPagos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        comboConcepto.valueProperty().addListener((propiedad, anterior, concepto) -> {
            if (concepto != null) {
                campoMonto.setText(concepto.getMontoBase().toPlainString());
            }
        });
        tablaPagos.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, pago) -> {
            if (pago != null) {
                pagoId = pago.getId();
                comboAlumno.setValue(comboAlumno.getItems().stream()
                        .filter(item -> item.getId() == pago.getAlumno().getId()).findFirst().orElse(null));
                comboConcepto.setValue(comboConcepto.getItems().stream()
                        .filter(item -> item.getId() == pago.getConcepto().getId()).findFirst().orElse(null));
                // Se carga el monto recibido después de seleccionar el concepto.
                campoMonto.setText(pago.getMonto().toPlainString());
                establecerFecha(pago.getFecha());
                tituloFormulario.setText("Editar pago #" + pagoId);
                botonGuardar.setText("Guardar cambios");
                mensajeFormulario.setText("");
            }
        });
        recargar();
    }

    @FXML
    private void recargar() {
        tareas.ejecutar(() -> new Catalogos(alumnoDAO.listar(), conceptoDAO.listar()), catalogos -> {
            nuevo();
            comboAlumno.getItems().setAll(catalogos.alumnos());
            comboConcepto.getItems().setAll(catalogos.conceptos());
            buscar();
        }, "Cargando alumnos y conceptos de pago...");
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> pagoDAO.buscar(filtro), pagos -> {
            tablaPagos.getItems().setAll(pagos);
            estado.setText(pagos.size() + " pago(s) encontrado(s).");
            if (comboAlumno.getItems().isEmpty() || comboConcepto.getItems().isEmpty()) {
                estado.setText("Registra alumnos y conceptos de pago para capturar pagos.");
            }
        }, "Buscando pagos...");
    }

    @FXML
    private void nuevo() {
        pagoId = 0;
        tablaPagos.getSelectionModel().clearSelection();
        comboAlumno.getSelectionModel().clearSelection();
        comboConcepto.getSelectionModel().clearSelection();
        campoMonto.clear();
        establecerFecha(LocalDate.now());
        tituloFormulario.setText("Nuevo pago");
        botonGuardar.setText("Guardar pago");
        mensajeFormulario.setText("");
    }

    private void establecerFecha(LocalDate fecha) {
        fechaPago.setValue(fecha);
        fechaPago.getEditor().setText(fechaPago.getConverter().toString(fecha));
    }

    @FXML
    private void guardar() {
        if (comboAlumno.getValue() == null || comboConcepto.getValue() == null) {
            mensajeFormulario.setText("Selecciona un alumno y un concepto de pago.");
            return;
        }
        BigDecimal monto;
        try {
            monto = new BigDecimal(campoMonto.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            mensajeFormulario.setText("Escribe un monto numérico.");
            return;
        }
        if (monto.compareTo(BigDecimal.ZERO) <= 0 || monto.compareTo(MONTO_MAXIMO) > 0) {
            mensajeFormulario.setText("El monto debe ser mayor que 0 y no superar 99999999.99.");
            return;
        }
        if (monto.stripTrailingZeros().scale() > 2) {
            mensajeFormulario.setText("El monto admite hasta dos decimales.");
            return;
        }
        LocalDate fecha;
        try {
            fecha = fechaPago.getConverter().fromString(fechaPago.getEditor().getText());
        } catch (DateTimeParseException e) {
            mensajeFormulario.setText("Escribe una fecha válida.");
            return;
        }
        if (fecha == null || fecha.getYear() < 1000 || fecha.getYear() > 9999) {
            mensajeFormulario.setText("Selecciona una fecha con un año entre 1000 y 9999.");
            return;
        }

        Pago pago = new Pago(pagoId, comboAlumno.getValue(), comboConcepto.getValue(), monto, fecha);
        tareas.ejecutar(() -> {
            if (pago.getId() == 0) {
                pagoDAO.guardar(pago);
            } else {
                pagoDAO.actualizar(pago);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Pago guardado correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando pago...");
    }

    @FXML
    private void eliminar() {
        Pago seleccionado = tablaPagos.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Pago #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            pagoDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
