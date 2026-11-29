/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cg.servicio;

import cg.dao.UsuarioDAO;
import javax.swing.*;
import java.sql.SQLException;
import java.util.Arrays;

public class ConfiguracionInicial {

    public static void main(String[] args) {

        UsuarioDAO usuarioDAO = new UsuarioDAO();
        AutenticacionServicio autenticacion = new AutenticacionServicio();

        try {
            String nombreUsuario = JOptionPane.showInputDialog(
                    null,
                    "Crea el nombre de usuario del administrador:",
                    "Configuración inicial",
                    JOptionPane.QUESTION_MESSAGE
            );

            if (nombreUsuario == null) {
                return;
            }

            nombreUsuario = nombreUsuario.strip();

            if (nombreUsuario.isBlank()) {
                JOptionPane.showMessageDialog(
                        null, "El nombre de usuario no puede estar vacío.");
                return;
            }

            JPasswordField campoPassword = new JPasswordField();

            int opcion = JOptionPane.showConfirmDialog(
                    null,
                    campoPassword,
                    "Crea la contraseña del administrador:",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            );

            if (opcion != JOptionPane.OK_OPTION) {
                return;
            }

            char[] caracteres = campoPassword.getPassword();
            String password = new String(caracteres);
            Arrays.fill(caracteres, '\0');

            if (password.isBlank()) {
                JOptionPane.showMessageDialog(
                        null, "La contraseña no puede estar vacía.");
                return;
            }

            String hash = autenticacion.generarHash(password);

            boolean creado = usuarioDAO.crearPrimerAdministrador(
                    nombreUsuario, hash);

            if (creado) {
                JOptionPane.showMessageDialog(
                        null,
                        "Administrador creado correctamente.");
            } else {
                JOptionPane.showMessageDialog(
                        null,
                        "Ya existe un administrador. "
                        + "No se puede crear otro mediante esta configuración."
                );
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    null,
                    "Error al crear el administrador:\n" + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}