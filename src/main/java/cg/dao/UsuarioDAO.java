/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cg.dao;

import cg.conexion.Conexion;
import cg.modelo.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UsuarioDAO {

    public Optional<Usuario> buscarPorNombreUsuario(String nombreUsuario)
            throws SQLException {

        String sql = """
                SELECT
                    u.id_usuario,
                    u.nombre_usuario,
                    u.password_hash,
                    u.id_rol,
                    r.nombre AS nombre_rol,
                    u.estado
                FROM usuario u
                INNER JOIN rol r ON u.id_rol = r.id_rol
                WHERE u.nombre_usuario = ?
                """;

        try (Connection conexion = Conexion.abrir();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setString(1, nombreUsuario);

            try (ResultSet resultado = consulta.executeQuery()) {

                if (resultado.next()) {

                    Usuario usuario = new Usuario(
                            resultado.getInt("id_usuario"),
                            resultado.getString("nombre_usuario"),
                            resultado.getString("password_hash"),
                            resultado.getInt("id_rol"),
                            resultado.getString("nombre_rol"),
                            resultado.getBoolean("estado")
                    );

                    return Optional.of(usuario);
                }
            }
        }

        return Optional.empty();
    }
        // Registra el primer administrador de la aplicación.
    public boolean crearPrimerAdministrador(
            String nombreUsuario, String passwordHash)
            throws SQLException {

        String sql = """
                INSERT INTO usuario (
                    nombre_usuario,
                    password_hash,
                    id_rol
                )
                SELECT ?, ?, r.id_rol
                FROM rol r
                WHERE r.nombre = 'ADMIN'
                AND NOT EXISTS (
                    SELECT 1
                    FROM usuario u
                    INNER JOIN rol existente
                        ON u.id_rol = existente.id_rol
                    WHERE existente.nombre = 'ADMIN'
                )
                """;

        try (Connection conexion = Conexion.abrir();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setString(1, nombreUsuario);
            consulta.setString(2, passwordHash);

            return consulta.executeUpdate() == 1;
        }
    }
}
