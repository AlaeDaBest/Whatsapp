package ma.ensi.messagerie.dao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Fournit les connexions JDBC vers la base MySQL.
 * <p>
 * Les paramètres (url, utilisateur, mot de passe) sont lus dans le fichier
 * {@code db.properties} du dossier de lancement. Ce fichier n'est pas versionné :
 * copier {@code db.properties.example} pour le créer.
 */
public final class ConnexionBD {

    private static final Path FICHIER = Path.of("db.properties");
    private static Properties config;

    private ConnexionBD() {
        // classe utilitaire : pas d'instance
    }

    /** Ouvre une nouvelle connexion. À fermer après usage (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        Properties p = config();
        return DriverManager.getConnection(
                p.getProperty("db.url"),
                p.getProperty("db.user"),
                p.getProperty("db.password", ""));
    }

    private static synchronized Properties config() {
        if (config == null) {
            if (!Files.exists(FICHIER)) {
                throw new IllegalStateException("Fichier " + FICHIER.toAbsolutePath()
                        + " introuvable : copiez db.properties.example en db.properties");
            }
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(FICHIER)) {
                p.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Lecture impossible de " + FICHIER.toAbsolutePath(), e);
            }
            config = p;
        }
        return config;
    }
}
