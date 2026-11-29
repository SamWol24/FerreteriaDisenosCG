/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cg.vista;

import javax.swing.*;
import java.awt.*;

public class LoginVista extends JPanel {

    // Campos para ingresar las credenciales.
    public final JTextField nombreUsuario = new JTextField(18);
    public final JPasswordField password = new JPasswordField(18);

    // Botones del formulario.
    public final JButton ingresar = new JButton("Iniciar sesión");
    public final JButton cancelar = new JButton("Cancelar");

    public LoginVista() {

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titulo = new JLabel("Acceso de administrador");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 18f));

        JPanel formulario = new JPanel(new GridLayout(2, 2, 10, 12));

        formulario.add(new JLabel("Nombre de usuario:"));
        formulario.add(nombreUsuario);

        formulario.add(new JLabel("Contraseña:"));
        formulario.add(password);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(cancelar);
        botones.add(ingresar);

        add(titulo, BorderLayout.NORTH);
        add(formulario, BorderLayout.CENTER);
        add(botones, BorderLayout.SOUTH);
    }
}