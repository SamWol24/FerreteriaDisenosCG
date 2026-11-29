package cg;

import cg.controlador.CatalogoControlador;
import cg.controlador.CotizacionControlador;
import cg.dao.ProductoDAO;
import cg.dao.CotizacionDAO;
import cg.dao.UsuarioDAO;
import cg.modelo.Usuario;
import cg.servicio.AutenticacionServicio;
import cg.vista.CatalogoVista;
import cg.vista.CotizacionVista;
import cg.vista.LoginVista;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.Arrays;

public final class App {

    private static final Color AZUL_OSCURO = new Color(17, 34, 52);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(App::mostrar);
    }

    private static void mostrar() {

        JFrame ventana = new JFrame("Ferretería y Diseños CG");
        ventana.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        // Título principal.
        JLabel titulo = new JLabel("Ferretería y Diseños CG");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 24f));
        titulo.setForeground(Color.WHITE);
        titulo.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        titulo.setOpaque(true);
        titulo.setBackground(AZUL_OSCURO);

        // Botón para acceder a la administración.
        JButton botonAdministracion = new JButton("Administración");

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.add(titulo, BorderLayout.CENTER);
        encabezado.add(botonAdministracion, BorderLayout.EAST);

        // Vistas principales.
        CatalogoVista catalogo = new CatalogoVista();
        CotizacionVista cotizacion = new CotizacionVista();

        // Controladores.
        var controlCotizacion = new CotizacionControlador(
                cotizacion,
                new CotizacionDAO()
        );

        var controlCatalogo = new CatalogoControlador(
                catalogo,
                new ProductoDAO(),
                controlCotizacion::materiales
        );

        // Clases para autenticación y usuarios.
        UsuarioDAO usuarioDAO = new UsuarioDAO();
        AutenticacionServicio autenticacion = new AutenticacionServicio();

        // Guarda el administrador que haya iniciado sesión.
        Usuario[] usuarioActual = {null};

        // Pestañas de navegación.
        JTabbedPane navegacion = new JTabbedPane(JTabbedPane.LEFT);
        navegacion.addTab("Materiales e inventario", catalogo);
        navegacion.addTab("Calculadora y cotizaciones", cotizacion);
        navegacion.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Acción del botón de administración.
        botonAdministracion.addActionListener(e -> {

            // Si ya existe una sesión, se cierra.
            if (usuarioActual[0] != null) {

                controlCatalogo.establecerUsuario(null);
                usuarioActual[0] = null;

                botonAdministracion.setText("Administración");

                JOptionPane.showMessageDialog(
                        ventana,
                        "Sesión cerrada correctamente."
                );

                return;
            }

            // Mostrar formulario de inicio de sesión.
            LoginVista login = new LoginVista();

            JDialog dialogo = new JDialog(
                    ventana,
                    "Acceso de administrador",
                    true
            );

            dialogo.setContentPane(login);

            // Acción para iniciar sesión.
            login.ingresar.addActionListener(ev -> {

                String nombreUsuario = login.nombreUsuario.getText().strip();

                char[] caracteres = login.password.getPassword();
                String password = new String(caracteres);
                Arrays.fill(caracteres, '\0');

                if (nombreUsuario.isBlank() || password.isBlank()) {
                    JOptionPane.showMessageDialog(
                            dialogo,
                            "Ingresa el usuario y la contraseña."
                    );
                    return;
                }

                try {

                    var resultado = usuarioDAO.buscarPorNombreUsuario(
                            nombreUsuario
                    );

                    if (resultado.isPresent()) {

                        Usuario usuario = resultado.get();

                        if (usuario.activo()
                                && usuario.esAdministrador()
                                && autenticacion.verificarPassword(
                                        password,
                                        usuario.passwordHash()
                                )) {

                            usuarioActual[0] = usuario;

                            controlCatalogo.establecerUsuario(usuario);

                            botonAdministracion.setText("Cerrar sesión");

                            JOptionPane.showMessageDialog(
                                    ventana,
                                    "Bienvenido, " + usuario.nombreUsuario()
                            );

                            dialogo.dispose();

                        } else {

                            JOptionPane.showMessageDialog(
                                    dialogo,
                                    "Usuario o contraseña incorrectos."
                            );
                        }

                    } else {

                        JOptionPane.showMessageDialog(
                                dialogo,
                                "Usuario o contraseña incorrectos."
                        );
                    }

                } catch (SQLException ex) {

                    JOptionPane.showMessageDialog(
                            dialogo,
                            "No fue posible iniciar sesión:\n" + ex.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                } finally {
                    login.password.setText("");
                }
            });

            // Acción para cancelar.
            login.cancelar.addActionListener(ev -> dialogo.dispose());

            dialogo.getRootPane().setDefaultButton(login.ingresar);
            dialogo.pack();
            dialogo.setLocationRelativeTo(ventana);
            dialogo.setVisible(true);
        });

        // Distribución de la ventana.
        ventana.add(encabezado, BorderLayout.NORTH);
        ventana.add(navegacion, BorderLayout.CENTER);

        ventana.setSize(1150, 650);
        ventana.setMinimumSize(new Dimension(940, 500));
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);

        // Cargar información del catálogo.
        controlCatalogo.cargar();
    }
}
