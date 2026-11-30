package persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionBD {

    private static final String URL =
            "jdbc:mysql://localhost:3306/taller_mecanico?useSSL=false&serverTimezone=America/Lima";
    private static final String USUARIO = "root";
    private static final String CONTRASENA = "TU_CLAVE_AQUI"; // Colocar clave local antes de ejecutar en MySQL

    public static Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, CONTRASENA);
    }
}