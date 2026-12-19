package ma.ensi.messagerie.dao;

import ma.ensi.messagerie.model.Conversation;
import ma.ensi.messagerie.model.Utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Donne accès aux conversations de la base.
 */
public class ConversationDAO {

    /**
     * Renvoie la conversation privée entre deux utilisateurs. La crée si elle n'existe pas.
     * synchronized : si les deux l'ouvrent en même temps, il ne faut pas la créer deux fois.
     */
    public synchronized Conversation ouvrirPrivee(Utilisateur u1, Utilisateur u2) throws SQLException {
        int id = chercherPrivee(u1, u2);
        if (id == 0) {
            id = creerPrivee(u1, u2);
        }
        return new Conversation(id, List.of(u1, u2));
    }

    /** Renvoie la conversation qui a cet id, ou null si elle n'existe pas. */
    public Conversation trouverParId(int id) throws SQLException {
        String sql = "SELECT u.id, u.nom, u.email, u.mdp"
                + " FROM participant p JOIN utilisateur u ON u.id = p.id_utilisateur"
                + " WHERE p.id_conversation = ? AND p.date_depart IS NULL";
        List<Utilisateur> participants = new ArrayList<>();
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                participants.add(new Utilisateur(rs.getInt("id"), rs.getString("nom"),
                        rs.getString("email"), rs.getString("mdp")));
            }
        }
        if (participants.isEmpty()) {
            return null;
        }
        return new Conversation(id, participants);
    }

    /** Renvoie les conversations privées d'un utilisateur qui ont au moins un message, la plus récente d'abord. */
    public List<Conversation> listerPrivees(Utilisateur utilisateur) throws SQLException {
        // p1 : l'utilisateur ; p2 et u : l'autre personne ; MAX(m.id) : le dernier message
        String sql = "SELECT c.id AS id_conversation, u.id, u.nom, u.email, u.mdp FROM conversation c"
                + " JOIN participant p1 ON p1.id_conversation = c.id"
                + " JOIN participant p2 ON p2.id_conversation = c.id"
                + " JOIN utilisateur u ON u.id = p2.id_utilisateur"
                + " JOIN message m ON m.id_conversation = c.id"
                + " WHERE c.type = 'PRIVEE' AND p1.id_utilisateur = ? AND p2.id_utilisateur <> ?"
                + " GROUP BY c.id, u.id ORDER BY MAX(m.id) DESC";
        List<Conversation> conversations = new ArrayList<>();
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, utilisateur.getId());
            ps.setInt(2, utilisateur.getId());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Utilisateur autre = new Utilisateur(rs.getInt("id"), rs.getString("nom"),
                        rs.getString("email"), rs.getString("mdp"));
                conversations.add(new Conversation(rs.getInt("id_conversation"), List.of(utilisateur, autre)));
            }
        }
        return conversations;
    }

    /** Renvoie l'id de la conversation privée entre deux utilisateurs, ou 0 si elle n'existe pas. */
    private int chercherPrivee(Utilisateur u1, Utilisateur u2) throws SQLException {
        // une conversation privée dont u1 ET u2 sont participants
        String sql = "SELECT c.id FROM conversation c"
                + " JOIN participant p1 ON p1.id_conversation = c.id"
                + " JOIN participant p2 ON p2.id_conversation = c.id"
                + " WHERE c.type = 'PRIVEE' AND p1.id_utilisateur = ? AND p2.id_utilisateur = ?";
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, u1.getId());
            ps.setInt(2, u2.getId());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt("id");
            }
            return 0;
        }
    }

    /** Crée la conversation et ses deux participants. Renvoie l'id de la conversation. */
    private int creerPrivee(Utilisateur u1, Utilisateur u2) throws SQLException {
        String sqlConversation = "INSERT INTO conversation (type) VALUES ('PRIVEE')";
        String sqlParticipants = "INSERT INTO participant (id_conversation, id_utilisateur) VALUES (?, ?), (?, ?)";

        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps1 = con.prepareStatement(sqlConversation, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement ps2 = con.prepareStatement(sqlParticipants)) {

            // transaction : les deux INSERT sont enregistrés ensemble par commit(), ou aucun des deux
            con.setAutoCommit(false);

            ps1.executeUpdate();
            ResultSet cles = ps1.getGeneratedKeys();   // l'id choisi par MySQL (AUTO_INCREMENT)
            cles.next();
            int id = cles.getInt(1);

            ps2.setInt(1, id);
            ps2.setInt(2, u1.getId());
            ps2.setInt(3, id);
            ps2.setInt(4, u2.getId());
            ps2.executeUpdate();

            con.commit();
            return id;
        }
    }
}
