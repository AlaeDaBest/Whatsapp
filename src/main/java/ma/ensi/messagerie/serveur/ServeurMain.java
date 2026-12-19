package ma.ensi.messagerie.serveur;

import ma.ensi.messagerie.common.Protocol;
import ma.ensi.messagerie.dao.ConnexionBD;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.Collections;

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

        afficherAdresses();
        Serveur serveur = new Serveur(Protocol.PORT_TCP);
        serveur.demarrer();
    }

    /** Affiche les adresses IP de ce PC : une par carte réseau (Wi-Fi, Ethernet, cartes virtuelles...). */
    private static void afficherAdresses() {
        System.out.println("Adresses de ce PC, pour le champ « Serveur » des autres PC :");
        try {
            for (NetworkInterface carte : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (InetAddress adresse : Collections.list(carte.getInetAddresses())) {
                    if (adresse instanceof Inet4Address && !adresse.isLoopbackAddress() && carte.isUp()) {
                        System.out.println("  " + adresse.getHostAddress() + "  (" + carte.getDisplayName() + ")");
                    }
                }
            }
        } catch (SocketException e) {
            System.out.println("  inconnues : " + e.getMessage());
        }
    }
}
