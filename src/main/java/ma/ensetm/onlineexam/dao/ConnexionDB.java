package ma.ensetm.onlineexam.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import ma.ensetm.onlineexam.util.Config;

/** Fabrique de connexions JDBC vers MySQL. Paramètres lus dans la configuration (pas dans le code). */
public final class ConnexionDB {

    static {
        try {
            // Nécessaire dans un conteneur web : le pilote est dans WEB-INF/lib
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("Pilote MySQL introuvable : " + e.getMessage());
        }
    }

    private ConnexionDB() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                Config.get("db.url", "jdbc:mysql://localhost:3306/online_examination"),
                Config.get("db.user", "root"),
                Config.get("db.password", ""));
    }

    /** Vrai si la violation de contrainte (clé étrangère, unicité) est à l'origine de l'erreur. */
    public static boolean estViolationContrainte(SQLException e) {
        return e instanceof java.sql.SQLIntegrityConstraintViolationException
                || (e.getSQLState() != null && e.getSQLState().startsWith("23"));
    }
}
