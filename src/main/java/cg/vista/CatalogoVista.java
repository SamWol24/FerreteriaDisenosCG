package cg.vista;

import cg.modelo.Categoria;
import cg.modelo.Marca;
import cg.modelo.Producto;
import javax.swing.*;
import java.awt.*;

public final class CatalogoVista extends JPanel {

    private static final long serialVersionUID = 1L;

    public final JTextField codigo = new JTextField();
    public final JTextField nombre = new JTextField();
    public final JTextField compra = new JTextField();
    public final JTextField venta = new JTextField();
    public final JTextField unidad = new JTextField();
    public final JTextField cobertura = new JTextField();
    public final JTextField stock = new JTextField();
    public final JTextField minimo = new JTextField();
    public final JTextField buscar = new JTextField(25);

    public final JComboBox<Categoria> categoria = new JComboBox<>();
    public final JComboBox<Marca> marca = new JComboBox<>();

    public final JComboBox<String> tipoRendimiento = new JComboBox<>(
            new String[]{
                "M2_POR_UNIDAD",
                "UNIDADES_POR_M2",
                "KG_POR_M2",
                "M3_POR_M2"
            });

    public final JCheckBox activo = new JCheckBox("Activo", true);

    public final JButton nuevo = new JButton("Nuevo");
    public final JButton guardar = new JButton("Guardar");
    public final JButton cargar = new JButton("Recargar");
    public final JButton eliminar = new JButton("Eliminar");

    public final JTable tabla = new JTable(Estilo.columnas(
            "Código", "Material", "Categoría", "Marca",
            "Unidad", "Precio", "Stock", "Mínimo", "Estado"));

    // Panel de especificaciones para visitantes.
    private final JPanel especificaciones = new JPanel(
            new BorderLayout(8, 8));

    private final JLabel tituloDetalle =
            new JLabel("Especificaciones del material");

    private final JLabel detalleCodigo = new JLabel("Código: -");
    private final JLabel detalleNombre = new JLabel("Material: -");
    private final JLabel detalleCategoria = new JLabel("Categoría: -");
    private final JLabel detalleMarca = new JLabel("Marca: -");
    private final JLabel detalleUnidad = new JLabel("Unidad: -");
    private final JLabel detallePrecio = new JLabel("Precio de venta: -");
    private final JLabel detalleStock = new JLabel("Stock: -");
    private final JLabel detalleEstado = new JLabel("Estado: -");

    // Paneles administrativos.
    private final JPanel datos = Estilo.formulario();
    private final JLabel etiquetaRendimiento =
        new JLabel("Cobertura (m²/unidad)");

    private final JPanel botones = new JPanel(
            new FlowLayout(FlowLayout.RIGHT));

    public CatalogoVista() {

        super(new BorderLayout(0, 8));

        // Permite seleccionar o escribir una marca.
        marca.setEditable(true);

        JPanel filtro = new JPanel(
                new FlowLayout(FlowLayout.LEFT));

        Estilo.campo(filtro, "Buscar material", buscar);
        filtro.add(cargar);

        add(filtro, BorderLayout.NORTH);
        add(Estilo.tabla(tabla), BorderLayout.CENTER);

        // Construcción del panel de especificaciones.
        tituloDetalle.setFont(
                tituloDetalle.getFont().deriveFont(Font.BOLD, 15f));

        JPanel camposDetalle = new JPanel(
                new GridLayout(2, 4, 12, 12));

        camposDetalle.add(detalleCodigo);
        camposDetalle.add(detalleNombre);
        camposDetalle.add(detalleCategoria);
        camposDetalle.add(detalleMarca);
        camposDetalle.add(detalleUnidad);
        camposDetalle.add(detallePrecio);
        camposDetalle.add(detalleStock);
        camposDetalle.add(detalleEstado);

        especificaciones.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createTitledBorder(
                                "Información del producto"),
                        BorderFactory.createEmptyBorder(10, 10, 10, 10)));

        especificaciones.add(tituloDetalle, BorderLayout.NORTH);
        especificaciones.add(camposDetalle, BorderLayout.CENTER);

        // Formulario administrativo.
        Estilo.campo(datos, "Código", codigo);
        Estilo.campo(datos, "Nombre", nombre);
        Estilo.campo(datos, "Compra (COP)", compra);
        Estilo.campo(datos, "Venta (COP)", venta);
        Estilo.campo(datos, "Unidad", unidad);
        etiquetaRendimiento.setLabelFor(cobertura);
        datos.add(etiquetaRendimiento);
        datos.add(cobertura);
        Estilo.campo(datos, "Tipo de rendimiento", tipoRendimiento);
        Estilo.campo(datos, "Categoría", categoria);
        Estilo.campo(datos, "Marca", marca);
        Estilo.campo(datos, "Stock", stock);
        Estilo.campo(datos, "Stock mínimo", minimo);

        datos.add(activo);
        tipoRendimiento.addActionListener(
        e -> actualizarEtiquetaRendimiento());
        actualizarEtiquetaRendimiento();

        botones.add(nuevo);
        botones.add(eliminar);
        botones.add(guardar);

        JPanel administracion = new JPanel(new BorderLayout());
        administracion.add(datos, BorderLayout.CENTER);
        administracion.add(botones, BorderLayout.SOUTH);

        // Sección inferior.
        JPanel inferior = new JPanel();
        inferior.setLayout(new BoxLayout(inferior, BoxLayout.Y_AXIS));

        inferior.add(especificaciones);
        inferior.add(administracion);

        add(inferior, BorderLayout.SOUTH);
    }

    // Actualiza las especificaciones del producto seleccionado.
    public void mostrarEspecificaciones(Producto p) {

        if (p == null) {
            detalleCodigo.setText("Código: -");
            detalleNombre.setText("Material: -");
            detalleCategoria.setText("Categoría: -");
            detalleMarca.setText("Marca: -");
            detalleUnidad.setText("Unidad: -");
            detallePrecio.setText("Precio de venta: -");
            detalleStock.setText("Stock: -");
            detalleEstado.setText("Estado: -");
            return;
        }

        detalleCodigo.setText("Código: " + p.codigo());
        detalleNombre.setText("Material: " + p.nombre());
        detalleCategoria.setText(
                "Categoría: " + p.categoria().nombre());

        detalleMarca.setText(
                "Marca: " + (p.marca() == null
                        ? "Genérica"
                        : p.marca().nombre()));

        detalleUnidad.setText("Unidad: " + p.unidad());

        detallePrecio.setText(
                "Precio de venta: " + Estilo.cop(p.venta()));

        detalleStock.setText(
                "Stock disponible: " + p.inventario().cantidad());

        detalleEstado.setText(
                "Estado: " + (!p.activo()
                        ? "Inactivo"
                        : p.inventario().stockBajo()
                        ? "Stock bajo"
                        : "Activo"));
    }

    // Muestra u oculta las opciones según el tipo de usuario.
    public void configurarAdministracion(boolean esAdministrador) {

        datos.setVisible(esAdministrador);
        botones.setVisible(esAdministrador);

        especificaciones.setVisible(!esAdministrador);

        revalidate();
        repaint();
    }
    // Actualiza la etiqueta según el tipo de rendimiento.
private void actualizarEtiquetaRendimiento() {

    String tipo = (String) tipoRendimiento.getSelectedItem();

    switch (tipo == null ? "" : tipo) {

        case "M2_POR_UNIDAD" ->
            etiquetaRendimiento.setText("Cobertura (m²/unidad)");

        case "UNIDADES_POR_M2" ->
            etiquetaRendimiento.setText("Consumo (unidades/m²)");

        case "KG_POR_M2" ->
            etiquetaRendimiento.setText("Consumo (kg/m²)");

        case "M3_POR_M2" ->
            etiquetaRendimiento.setText("Consumo (m³/m²)");

        default ->
            etiquetaRendimiento.setText("Rendimiento");
    }
}
}