package ma.ensi.messagerie.dao;

import ma.ensi.messagerie.model.Utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Donne accès aux utilisateurs de la base.
 */
public class UtilisateurDAO {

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
