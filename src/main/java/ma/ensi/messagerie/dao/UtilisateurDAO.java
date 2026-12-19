package ma.ensi.messagerie.dao;

import ma.ensi.messagerie.model.Utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;

/**
 * Donne accès aux utilisateurs de la base.
 */
public class UtilisateurDAO {

    /** Crée un utilisateur et renvoie son id, ou 0 si l'email est déjà utilisé. Le mot de passe est déjà haché. */
    public int creer(String nom, String email, String mdpHache) throws SQLException {
        String sql = "INSERT INTO utilisateur (nom, email, mdp) VALUES (?, ?, ?)";
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nom);
            ps.setString(2, email);
            ps.setString(3, mdpHache);
            ps.executeUpdate();

            ResultSet cles = ps.getGeneratedKeys();   // l'id choisi par MySQL (AUTO_INCREMENT)
            cles.next();
            return cles.getInt(1);
        } catch (SQLIntegrityConstraintViolationException e) {
            return 0;   // la colonne email est UNIQUE : MySQL a refusé le doublon
        }
    }

    /** Renvoie l'utilisateur qui a cet email, ou null s'il n'existe pas. */
    public Utilisateur trouverParEmail(String email) throws SQLException {
        String sql = "SELECT id, nom, email, mdp FROM utilisateur WHERE email = ?";
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            return lireUtilisateur(ps.executeQuery());
        }
    }

    /** Renvoie l'utilisateur qui a cet id, ou null s'il n'existe pas. */
    public Utilisateur trouverParId(int id) throws SQLException {
        String sql = "SELECT id, nom, email, mdp FROM utilisateur WHERE id = ?";
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return lireUtilisateur(ps.executeQuery());
        }
    }

    /** Transforme la ligne trouvée en Utilisateur. Renvoie null s'il n'y a pas de ligne. */
    private Utilisateur lireUtilisateur(ResultSet rs) throws SQLException {
        if (!rs.next()) {
            return null;
        }
        return new Utilisateur(rs.getInt("id"), rs.getString("nom"), rs.getString("email"), rs.getString("mdp"));
    }
}
