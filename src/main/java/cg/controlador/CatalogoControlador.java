package cg.controlador;

import cg.dao.ProductoDAO;
import cg.modelo.*;
import cg.vista.CatalogoVista;
import cg.vista.Estilo;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

public final class CatalogoControlador {

    private final CatalogoVista vista;
    private final ProductoDAO dao;
    private final Consumer<List<Producto>> actualizarCalculadora;

    // Usuario autenticado. Si es null, la aplicación funciona como visitante.
    private Usuario usuario;

    private List<Producto> productos = List.of();
    private final List<Producto> visibles = new ArrayList<>();
    private int id;
    private boolean actualizando;

    private record Catalogo(
            List<Categoria> categorias,
            List<Marca> marcas,
            List<Producto> productos) {}

    public CatalogoControlador(
            CatalogoVista vista,
            ProductoDAO dao,
            Consumer<List<Producto>> actualizarCalculadora) {

        this.vista = vista;
        this.dao = dao;
        this.actualizarCalculadora = actualizarCalculadora;

        vista.nuevo.addActionListener(e -> {
            if (esAdministrador()) {
                limpiar();
            }
        });

        vista.guardar.addActionListener(e -> guardar());
        vista.eliminar.addActionListener(e -> eliminar());

        vista.tabla.getSelectionModel().addListSelectionListener(e -> {

            int fila = vista.tabla.getSelectedRow();

            if (!actualizando && !e.getValueIsAdjusting()) {

                if (fila >= 0 && fila < visibles.size()) {

                    Producto producto = visibles.get(fila);

                    vista.mostrarEspecificaciones(producto);

                    if (esAdministrador()) {
                        editar(producto);
                    }

                } else {
                    vista.mostrarEspecificaciones(null);
                }
            }
        });

        vista.buscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filtrar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filtrar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filtrar();
            }
        });

        vista.configurarAdministracion(false);
        limpiar();
    }

    // Comprueba que exista una sesión administrativa activa.
    private boolean esAdministrador() {
        return usuario != null
                && usuario.activo()
                && usuario.esAdministrador();
    }

    // Permite iniciar o cerrar la sesión administrativa.
    public void establecerUsuario(Usuario usuario) {

        this.usuario = usuario;

        boolean administrador = esAdministrador();

        vista.configurarAdministracion(administrador);

        limpiar();

        if (!administrador) {
            vista.tabla.clearSelection();
        }
    }

    // Consulta los datos del catálogo.
    public void cargar() {
        Acciones.consultar(
                vista,
                () -> new Catalogo(
                        dao.categorias(),
                        dao.marcas(),
                        dao.listar()),
                this::mostrar);
    }

    private void mostrar(Catalogo datos) {

        vista.categoria.removeAllItems();
        datos.categorias().forEach(vista.categoria::addItem);

        vista.marca.removeAllItems();
        vista.marca.addItem(new Marca(0, "Sin marca"));
        datos.marcas().forEach(vista.marca::addItem);

        productos = datos.productos();

        filtrar();
        limpiar();

        actualizarCalculadora.accept(
                productos.stream()
                        .filter(Producto::activo)
                        .toList());
    }

    // Filtra los productos por código, nombre, categoría o marca.
    private void filtrar() {

        actualizando = true;

        String busqueda = vista.buscar.getText()
                .strip()
                .toLowerCase(Locale.ROOT);

        var tabla = (DefaultTableModel) vista.tabla.getModel();

        tabla.setRowCount(0);
        visibles.clear();

        for (Producto p : productos) {

            String marca = p.marca() == null
                    ? ""
                    : p.marca().nombre();

            String clave = String.join(
                    " ",
                    p.codigo(),
                    p.nombre(),
                    p.categoria().nombre(),
                    marca);

            if (clave.toLowerCase(Locale.ROOT).contains(busqueda)) {

                visibles.add(p);

                tabla.addRow(new Object[]{
                    p.codigo(),
                    p.nombre(),
                    p.categoria().nombre(),
                    marca,
                    p.unidad(),
                    Estilo.cop(p.venta()),
                    p.inventario().cantidad(),
                    p.inventario().minimo(),
                    !p.activo()
                    ? "Inactivo"
                    : p.inventario().stockBajo()
                    ? "Stock bajo"
                    : "Activo"
                });
            }
        }

        actualizando = false;
    }

    // Limpia el formulario.
    private void limpiar() {

        id = 0;

        vista.tabla.clearSelection();
        vista.mostrarEspecificaciones(null);
        vista.codigo.setText("");
        vista.nombre.setText("");
        vista.compra.setText("0");
        vista.venta.setText("");
        vista.unidad.setText("unidad");
        vista.cobertura.setText("");
        vista.stock.setText("0");
        vista.minimo.setText("0");
        vista.activo.setSelected(true);

        // Tipo de rendimiento predeterminado.
        vista.tipoRendimiento.setSelectedItem("M2_POR_UNIDAD");

        if (vista.categoria.getItemCount() > 0) {
            vista.categoria.setSelectedIndex(0);
        }

        if (vista.marca.getItemCount() > 0) {
            vista.marca.setSelectedIndex(0);
        }
    }

    // Carga los datos del producto seleccionado en el formulario.
    private void editar(Producto p) {

        if (!esAdministrador()) {
            return;
        }

        id = p.id();

        vista.codigo.setText(p.codigo());
        vista.nombre.setText(p.nombre());
        vista.compra.setText(p.compra().toPlainString());
        vista.venta.setText(p.venta().toPlainString());
        vista.unidad.setText(p.unidad());

        vista.cobertura.setText(
                p.coberturaM2() == null
                ? ""
                : p.coberturaM2().toPlainString());

        vista.tipoRendimiento.setSelectedItem(
                p.tipoRendimiento() == null
                ? "M2_POR_UNIDAD"
                : p.tipoRendimiento());

        vista.stock.setText(
                Integer.toString(p.inventario().cantidad()));

        vista.minimo.setText(
                Integer.toString(p.inventario().minimo()));

        vista.activo.setSelected(p.activo());
        vista.categoria.setSelectedItem(p.categoria());

        if (p.marca() == null) {
            vista.marca.setSelectedIndex(0);
        } else {
            vista.marca.setSelectedItem(p.marca());
        }
    }

    // Guarda un producto nuevo o actualiza uno existente.
    private void guardar() {

        if (!esAdministrador()) {
            Acciones.error(vista,
                    "Debes iniciar sesión como administrador.");
            return;
        }

        try {

            String codigo = Acciones.texto(
                    vista.codigo, "Código", 30);

            String nombre = Acciones.texto(
                    vista.nombre, "Nombre", 120);

            String unidad = Acciones.texto(
                    vista.unidad, "Unidad", 30);

            var compra = Acciones.decimal(
                    vista.compra, "Compra", 10, 2);

            var venta = Acciones.decimal(
                    vista.venta, "Venta", 10, 2);

            // El rendimiento es opcional.
            String textoRendimiento = vista.cobertura.getText().strip();

            java.math.BigDecimal rendimiento = textoRendimiento.isEmpty()
                    ? null
                    : Acciones.decimal(
                            vista.cobertura, "Rendimiento", 7, 3);

            if (rendimiento != null && rendimiento.signum() <= 0) {
                throw new IllegalArgumentException(
                        "El rendimiento debe ser mayor a cero.");
            }

            String tipoRendimiento =
                    (String) vista.tipoRendimiento.getSelectedItem();

            if (tipoRendimiento == null) {
                throw new IllegalArgumentException(
                        "Selecciona un tipo de rendimiento.");
            }
            // Verifica que la unidad corresponda al tipo de rendimiento.
String unidadNormalizada = unidad.toLowerCase(Locale.ROOT);

boolean unidadValida = switch (tipoRendimiento) {
    case "M2_POR_UNIDAD", "UNIDADES_POR_M2" ->
        unidadNormalizada.equals("unidad")
        || unidadNormalizada.equals("unidades");

    case "KG_POR_M2" ->
        unidadNormalizada.equals("kg");

    case "M3_POR_M2" ->
        unidadNormalizada.equals("m3")
        || unidadNormalizada.equals("m³");

    default -> false;
};

if (!unidadValida) {
    throw new IllegalArgumentException(
            "La unidad del producto no corresponde al tipo de rendimiento seleccionado.");
}

            int stock = Acciones.decimal(
                    vista.stock, "Stock", 9, 0).intValueExact();

            int minimo = Acciones.decimal(
                    vista.minimo, "Stock mínimo", 9, 0).intValueExact();

            var categoria = (Categoria) vista.categoria.getSelectedItem();

            // Permite seleccionar una marca existente o escribir una nueva.
            Object valorMarca = vista.marca.getEditor().getItem();

            String nombreMarca = "";
            Marca marcaSeleccionada = null;

            if (valorMarca instanceof Marca m) {

                if (m.id() > 0) {
                    marcaSeleccionada = m;
                }

                nombreMarca = m.nombre();

            } else if (valorMarca != null) {
                nombreMarca = valorMarca.toString().strip();
            }

            if (categoria == null || venta.signum() <= 0) {
                throw new IllegalArgumentException(
                        "Selecciona una categoría y escribe un precio de venta mayor a cero.");
            }

            var producto = new Producto(
                    id,
                    codigo,
                    nombre,
                    compra,
                    venta,
                    unidad,
                    rendimiento,
                    tipoRendimiento,
                    categoria,
                    marcaSeleccionada,
                    new Inventario(stock, minimo),
                    vista.activo.isSelected());

            final String nombreMarcaFinal = nombreMarca;

            Acciones.consultar(vista, () -> {
                dao.guardar(producto, nombreMarcaFinal);
                return producto.codigo();
            }, codigoGuardado -> {

                javax.swing.JOptionPane.showMessageDialog(
                        vista,
                        "Producto guardado: " + codigoGuardado);

                cargar();
            });

        } catch (IllegalArgumentException ex) {
            Acciones.error(vista, ex.getMessage());
        }
    }

    // Elimina el producto del catálogo.
    private void eliminar() {

        if (!esAdministrador()) {
            Acciones.error(vista,
                    "Debes iniciar sesión como administrador.");
            return;
        }

        if (id == 0) {
            Acciones.error(vista,
                    "Selecciona un producto para eliminar.");
            return;
        }

        int confirmacion = javax.swing.JOptionPane.showConfirmDialog(
                vista,
                "¿Deseas eliminar este producto del catálogo?",
                "Confirmar eliminación",
                javax.swing.JOptionPane.YES_NO_OPTION);

        if (confirmacion != javax.swing.JOptionPane.YES_OPTION) {
            return;
        }

        int idProducto = id;

        Acciones.consultar(vista, () -> {
            dao.eliminar(idProducto);
            return idProducto;
        }, resultado -> {

            javax.swing.JOptionPane.showMessageDialog(
                    vista,
                    "Producto desactivado correctamente.");

            cargar();
        });
    }
}