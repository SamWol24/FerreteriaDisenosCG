/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cg.servicio;

import org.mindrot.jbcrypt.BCrypt;

public class AutenticacionServicio {

    // Genera un hash seguro para almacenar la contraseña.
    public String generarHash(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "La contraseña no puede estar vacía.");
        }

        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    // Comprueba si la contraseña ingresada coincide con el hash.
    public boolean verificarPassword(String password, String hash) {
        if (password == null || hash == null
                || password.isBlank() || hash.isBlank()) {
            return false;
        }

        return BCrypt.checkpw(password, hash);
    }
}