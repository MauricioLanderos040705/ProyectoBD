package com.escuela.controller;

import com.escuela.util.Sesion;

import com.escuela.dao.ConceptoPagoDAO;
import com.escuela.dao.impl.ConceptoPagoDAOImpl;
import com.escuela.model.ConceptoPago;
import com.escuela.util.TareasBD;
import com.escuela.util.Dialogos;
import java.math.BigDecimal;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class ConceptosPagoController {

    private final ConceptoPagoDAO conceptoPagoDAO = new ConceptoPagoDAOImpl();
    private TareasBD tareas;
    private int conceptoId;

    @FXML private VBox contenido;
    @FXML private TableView<ConceptoPago> tablaConceptos;
    @FXML private TableColumn<ConceptoPago, Number> columnaId;
    @FXML private TableColumn<ConceptoPago, String> columnaDescripcion;
    @FXML private TableColumn<ConceptoPago, BigDecimal> columnaMontoBase;
    @FXML private TextField campoDescripcion;
    @FXML private TextField campoMontoBase;
    @FXML private TextField campoBusqueda;
    @FXML private Label tituloFormulario;
    @FXML private Label mensajeFormulario;
    @FXML private Label estado;
    @FXML private Button botonGuardar;
    @FXML private Button botonEliminar;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        botonEliminar.disableProperty().bind(tablaConceptos.getSelectionModel().selectedItemProperty().isNull());
        tareas = new TareasBD(contenido, estado);
        columnaId.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getId()));
        columnaDescripcion.setCellValueFactory(fila -> new ReadOnlyStringWrapper(fila.getValue().getDescripcion()));
        columnaMontoBase.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getMontoBase()));
        tablaConceptos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaConceptos.getSelectionModel().selectedItemProperty().addListener((propiedad, anterior, registro) -> {
            if (registro != null) {
                conceptoId = registro.getId();
                campoDescripcion.setText(registro.getDescripcion());
                campoMontoBase.setText(registro.getMontoBase().toPlainString());
                tituloFormulario.setText("Editar registro #" + conceptoId);
                botonGuardar.setText("Guardar cambios");
                mensajeFormulario.setText("");
            }
        });
    }

    @FXML
    public void recargar() {
        nuevo();
        buscar();
    }

    @FXML
    private void buscar() {
        String filtro = campoBusqueda.getText().trim();
        tareas.ejecutar(() -> conceptoPagoDAO.buscar(filtro), registros -> {
            tablaConceptos.getItems().setAll(registros);
            estado.setText(registros.size() + " registro(s) encontrado(s).");
        }, "Buscando conceptos...");
    }

    @FXML
    private void nuevo() {
        conceptoId = 0;
        tablaConceptos.getSelectionModel().clearSelection();
        campoDescripcion.clear();
        campoMontoBase.clear();
        tituloFormulario.setText("Nuevo concepto");
        botonGuardar.setText("Guardar concepto");
        mensajeFormulario.setText("");
    }

    @FXML
    private void guardar() {
        String descripcion = campoDescripcion.getText().trim();
        if (descripcion.isBlank() || descripcion.length() > 150) {
            mensajeFormulario.setText("Escribe una descripción de hasta 150 caracteres.");
            return;
        }
        BigDecimal monto;
        try {
            monto = new BigDecimal(campoMontoBase.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            mensajeFormulario.setText("Escribe un monto base numérico.");
            return;
        }
        if (monto.compareTo(BigDecimal.ZERO) < 0 || monto.compareTo(new BigDecimal("99999999.99")) > 0) {
            mensajeFormulario.setText("El monto base debe estar entre 0 y 99999999.99.");
            return;
        }
        if (monto.stripTrailingZeros().scale() > 2) {
            mensajeFormulario.setText("El monto base admite hasta dos decimales.");
            return;
        }

        ConceptoPago registro = new ConceptoPago(conceptoId, descripcion, monto);
        tareas.ejecutar(() -> {
            if (registro.getId() == 0) {
                conceptoPagoDAO.guardar(registro);
            } else {
                conceptoPagoDAO.actualizar(registro);
            }
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Concepto guardado correctamente.");
            campoBusqueda.clear();
            buscar();
        }, "Guardando registro...");
    }

    @FXML
    private void eliminar() {
        ConceptoPago seleccionado = tablaConceptos.getSelectionModel().getSelectedItem();
        if (seleccionado == null || !Dialogos.confirmarEliminacion(contenido, "Concepto de pago #" + seleccionado.getId())) {
            return;
        }
        tareas.ejecutar(() -> {
            conceptoPagoDAO.eliminar(seleccionado.getId());
            return null;
        }, resultado -> {
            nuevo();
            mensajeFormulario.setText("Registro eliminado correctamente.");
            buscar();
        }, "Eliminando registro...");
    }
}
