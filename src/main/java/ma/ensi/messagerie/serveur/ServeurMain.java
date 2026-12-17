package ma.ensi.messagerie.serveur;

import ma.ensi.messagerie.dao.ConnexionBD;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

/**
 * Point d'entrée du serveur.
 * Pour l'instant : vérifie la connexion à la base de données.
 * L'acceptation des clients sera ajoutée à l'étape 2 du TODO.
 */
public class ServeurMain {

    /** Port TCP sur lequel les clients se connecteront. */
    public static final int PORT = 5000;

    public static void main(String[] args) {
        System.out.println("=== Serveur de messagerie ===");

        try (Connection connexion = ConnexionBD.getConnection()) {
            DatabaseMetaData meta = connexion.getMetaData();
            System.out.println("Connexion MySQL OK : " + meta.getDatabaseProductName()
                    + " " + meta.getDatabaseProductVersion() + " (" + meta.getURL() + ")");
        } catch (SQLException | IllegalStateException e) {
            System.err.println("Connexion MySQL impossible : " + e.getMessage());
            System.exit(1);
        }

        // Étape 2 : ouvrir un ServerSocket sur PORT et lancer un ClientHandler (thread) par client.
        System.out.println("Port prévu pour les clients : " + PORT + " (à implémenter à l'étape 2)");
    }
}
