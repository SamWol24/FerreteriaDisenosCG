package cg.controlador;

import cg.dao.CotizacionDAO;
import cg.modelo.*;
import cg.vista.CotizacionVista;
import cg.vista.Estilo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public final class CotizacionControlador {

    private final CotizacionVista vista;
    private final CotizacionDAO dao;

    private final List<DetalleCotizacion> detalles = new ArrayList<>();
    private final List<Producto> productos = new ArrayList<>();

    // Área acumulada de todas las superficies.
    private BigDecimal areaTotal = BigDecimal.ZERO;

    public CotizacionControlador(CotizacionVista vista, CotizacionDAO dao) {
        this.vista = vista;
        this.dao = dao;

        // El área se calcula automáticamente.
        vista.area.setText("0");
        vista.area.setEditable(false);

        vista.agregar.addActionListener(e -> calcular());
        vista.agregarSuperficie.addActionListener(e -> agregarSuperficie());
        vista.guardar.addActionListener(e -> guardar());
        vista.historial.addActionListener(
                e -> Acciones.consultar(vista, dao::listar, this::historial));
        vista.quitar.addActionListener(e -> quitar());

        // Solo permite seleccionar una tabla a la vez.
        vista.tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()
                    && vista.tabla.getSelectedRow() >= 0) {
                vista.tablaSuperficies.clearSelection();
            }
        });

        vista.tablaSuperficies.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()
                    && vista.tablaSuperficies.getSelectedRow() >= 0) {
                vista.tabla.clearSelection();
            }
        });
    }

    // Carga los productos disponibles.
    public void materiales(List<Producto> listaProductos) {
        productos.clear();
        productos.addAll(listaProductos);

        vista.producto.removeAllItems();
        productos.forEach(vista.producto::addItem);
    }

    // Registra una superficie y calcula su área.
    private void agregarSuperficie() {
        try {
            String nombre = Acciones.texto(
                    vista.nombreSuperficie, "Nombre de superficie", 80);

            BigDecimal alto = Acciones.decimal(
                    vista.alto, "Alto", 6, 3);

            BigDecimal ancho = Acciones.decimal(
                    vista.ancho, "Ancho", 6, 3);

            if (alto.signum() <= 0 || ancho.signum() <= 0) {
                throw new IllegalArgumentException(
                        "El alto y el ancho deben ser mayores que cero.");
            }

            BigDecimal area = alto.multiply(ancho)
                    .setScale(3, RoundingMode.HALF_UP);

            DefaultTableModel tabla =
                    (DefaultTableModel) vista.tablaSuperficies.getModel();

            tabla.addRow(new Object[]{
                nombre,
                alto.toPlainString(),
                ancho.toPlainString(),
                area.toPlainString()
            });

            areaTotal = areaTotal.add(area)
                    .setScale(3, RoundingMode.HALF_UP);

            vista.area.setText(areaTotal.toPlainString());

            vista.nombreSuperficie.setText("");
            vista.alto.setText("");
            vista.ancho.setText("");

            // Actualiza los materiales si ya existen.
            recalcularMateriales();

        } catch (IllegalArgumentException ex) {
            Acciones.error(vista, ex.getMessage());
        }
    }

    // Calcula o actualiza el material seleccionado.
    private void calcular() {
        try {
            Producto productoSeleccionado =
                    (Producto) vista.producto.getSelectedItem();

            if (productoSeleccionado == null) {
                throw new IllegalArgumentException(
                        "Selecciona un producto activo.");
            }

            if (areaTotal.signum() <= 0) {
                throw new IllegalArgumentException(
                        "Agrega al menos una superficie antes de calcular.");
            }

            BigDecimal desperdicio = Acciones.decimal(
                    vista.desperdicio, "Desperdicio", 3, 2);

            DetalleCotizacion linea = CalculadoraMateriales.estimar(
                    productoSeleccionado,
                    areaTotal,
                    desperdicio,
                    vista.entera.isSelected());

            // Si el material ya existe, actualiza su información.
            int posicion = -1;

            for (int i = 0; i < detalles.size(); i++) {
                if (detalles.get(i).productoId()
                        == linea.productoId()) {
                    posicion = i;
                    break;
                }
            }

            if (posicion >= 0) {
                detalles.set(posicion, linea);
            } else {
                detalles.add(linea);
            }

            resumen();

        } catch (IllegalArgumentException ex) {
            Acciones.error(vista, ex.getMessage());
        }
    }

    // Recalcula los materiales cuando cambia el área total.
    private void recalcularMateriales() {
        if (detalles.isEmpty()) {
            return;
        }

        if (areaTotal.signum() <= 0) {
            detalles.clear();
            resumen();
            return;
        }

        try {
            BigDecimal desperdicio = Acciones.decimal(
                    vista.desperdicio, "Desperdicio", 3, 2);

            for (int i = 0; i < detalles.size(); i++) {
                DetalleCotizacion anterior = detalles.get(i);

                Producto producto = productos.stream()
                        .filter(p -> p.id() == anterior.productoId())
                        .findFirst()
                        .orElse(null);

                if (producto != null) {
                    DetalleCotizacion actualizada =
                            CalculadoraMateriales.estimar(
                                    producto,
                                    areaTotal,
                                    desperdicio,
                                    vista.entera.isSelected());

                    detalles.set(i, actualizada);
                }
            }

            resumen();

        } catch (IllegalArgumentException ex) {
            Acciones.error(vista, ex.getMessage());
        }
    }

    // Elimina la fila seleccionada de superficies o materiales.
    private void quitar() {
        int filaMaterial = vista.tabla.getSelectedRow();
        int filaSuperficie = vista.tablaSuperficies.getSelectedRow();

        if (filaMaterial >= 0) {
            detalles.remove(filaMaterial);
            resumen();
            return;
        }

        if (filaSuperficie >= 0) {
            DefaultTableModel tabla =
                    (DefaultTableModel) vista.tablaSuperficies.getModel();

            int filaModelo =
                    vista.tablaSuperficies.convertRowIndexToModel(filaSuperficie);

            BigDecimal areaEliminada = new BigDecimal(
                    tabla.getValueAt(filaModelo, 3).toString());

            tabla.removeRow(filaModelo);

            areaTotal = areaTotal.subtract(areaEliminada)
                    .setScale(3, RoundingMode.HALF_UP);

            vista.area.setText(areaTotal.toPlainString());

            recalcularMateriales();
            return;
        }

        Acciones.error(vista,
                "Selecciona una fila de superficies o materiales.");
    }

    // Actualiza la tabla y el total de materiales.
    private void resumen() {
        DefaultTableModel tabla =
                (DefaultTableModel) vista.tabla.getModel();

        tabla.setRowCount(0);

        detalles.forEach(d -> tabla.addRow(new Object[]{
            d.nombre(),
            d.unidad(),
            d.cantidad().stripTrailingZeros().toPlainString(),
            Estilo.cop(d.precioUnitario()),
            Estilo.cop(d.subtotal())
        }));

        vista.total.setText(
                "Total estimado  "
                + Estilo.cop(
                        new Cotizacion(0, "", "", null, detalles).total()));
    }

    // Guarda la cotización.
    private void guardar() {
        try {
            String cliente = Acciones.texto(
                    vista.cliente, "Cliente", 120);

            if (detalles.isEmpty()) {
                throw new IllegalArgumentException(
                        "Agrega al menos un material.");
            }

            var cotizacion = new Cotizacion(
                    0,
                    cliente,
                    vista.obra.getSelectedItem().toString(),
                    null,
                    detalles
            );

            Acciones.consultar(vista, () -> dao.guardar(cotizacion), id -> {
                detalles.clear();
                areaTotal = BigDecimal.ZERO;

                vista.cliente.setText("");
                vista.area.setText("0");
                vista.nombreSuperficie.setText("");
                vista.alto.setText("");
                vista.ancho.setText("");

                ((DefaultTableModel) vista.tablaSuperficies.getModel())
                        .setRowCount(0);

                resumen();

                JOptionPane.showMessageDialog(
                        vista,
                        "Cotización guardada con el número " + id + ".");
            });

        } catch (IllegalArgumentException ex) {
            Acciones.error(vista, ex.getMessage());
        }
    }

    // Muestra el historial de cotizaciones.
    private void historial(List<Cotizacion> cotizaciones) {
        var modelo = Estilo.columnas(
                "Número", "Cliente", "Obra", "Fecha", "Total");

        DateTimeFormatter fecha =
                DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        cotizaciones.forEach(c -> modelo.addRow(new Object[]{
            c.id(),
            c.cliente(),
            c.obra(),
            c.fecha().format(fecha),
            Estilo.cop(c.total())
        }));

        JTable tabla = new JTable(modelo);
        tabla.setPreferredScrollableViewportSize(
                new java.awt.Dimension(660, 180));

        var lineas = Estilo.columnas(
                "Material", "Unidad", "Cantidad", "Precio", "Subtotal");

        JTable tablaLineas = new JTable(lineas);
        tablaLineas.setPreferredScrollableViewportSize(
                new java.awt.Dimension(660, 120));

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }

            lineas.setRowCount(0);

            int fila = tabla.getSelectedRow();

            if (fila >= 0) {
                cotizaciones.get(fila).detalles().forEach(d ->
                        lineas.addRow(new Object[]{
                            d.nombre(),
                            d.unidad(),
                            d.cantidad(),
                            Estilo.cop(d.precioUnitario()),
                            Estilo.cop(d.subtotal())
                        }));
            }
        });

        JPanel panel = new JPanel(
                new java.awt.GridLayout(2, 1, 0, 10));

        panel.add(Estilo.tabla(tabla));
        panel.add(Estilo.tabla(tablaLineas));

        if (!cotizaciones.isEmpty()) {
            tabla.setRowSelectionInterval(0, 0);
        }

        JOptionPane.showMessageDialog(
                vista,
                panel,
                "Historial de cotizaciones",
                JOptionPane.PLAIN_MESSAGE);
    }
}