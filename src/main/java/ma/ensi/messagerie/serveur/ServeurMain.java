package ma.ensi.messagerie.serveur;

import ma.ensi.messagerie.common.Protocol;
import ma.ensi.messagerie.dao.ConnexionBD;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

/**
 * Point d'entrée du serveur.
 * Vérifie la connexion à la base de données, puis démarre le serveur.
 */
public class ServeurMain {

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

        Serveur serveur = new Serveur(Protocol.PORT_TCP);
        serveur.demarrer();
    }
}
