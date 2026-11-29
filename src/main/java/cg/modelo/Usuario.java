/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cg.modelo;

public record Usuario(
        int id,
        String nombreUsuario,
        String passwordHash,
        int idRol,
        String nombreRol,
        boolean activo
) {
    public boolean esAdministrador() {
        return "ADMIN".equalsIgnoreCase(nombreRol);
    }
}