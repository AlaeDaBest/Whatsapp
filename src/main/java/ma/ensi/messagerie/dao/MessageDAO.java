package ma.ensi.messagerie.dao;

import ma.ensi.messagerie.model.Conversation;
import ma.ensi.messagerie.model.Message;
import ma.ensi.messagerie.model.Utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Donne accès aux messages de la base.
 */
public class MessageDAO {

    /** Enregistre le message et lui donne son id. */
    public void enregistrer(Message message) throws SQLException {
        String sql = "INSERT INTO message (id_conversation, id_expediteur, contenu, date_envoi) VALUES (?, ?, ?, ?)";
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, message.getConversation().getId());
            ps.setInt(2, message.getExpediteur().getId());
            ps.setString(3, message.getContenu());
            ps.setObject(4, message.getDateEnvoi());
            ps.executeUpdate();

            ResultSet cles = ps.getGeneratedKeys();   // l'id choisi par MySQL (AUTO_INCREMENT)
            cles.next();
            message.setId(cles.getInt(1));
        }
    }

    /** Renvoie les derniers messages d'une conversation, du plus ancien au plus récent. */
    public List<Message> lireHistorique(Conversation conversation, int nombreMax) throws SQLException {
        // DESC + LIMIT : les plus récents d'abord, pour garder les derniers messages et pas les premiers
        String sql = "SELECT m.id, m.contenu, m.date_envoi, u.id AS id_expediteur, u.nom, u.email, u.mdp"
                + " FROM message m JOIN utilisateur u ON u.id = m.id_expediteur"
                + " WHERE m.id_conversation = ? AND m.est_supprime = FALSE"
                + " ORDER BY m.id DESC LIMIT ?";
        List<Message> messages = new ArrayList<>();
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, conversation.getId());
            ps.setInt(2, nombreMax);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Utilisateur expediteur = new Utilisateur(rs.getInt("id_expediteur"), rs.getString("nom"),
                        rs.getString("email"), rs.getString("mdp"));
                Message message = new Message(rs.getInt("id"), conversation, expediteur,
                        rs.getString("contenu"), rs.getObject("date_envoi", LocalDateTime.class));
                messages.add(0, message);   // au début de la liste : on remet dans l'ordre chronologique
            }
        }
        return messages;
    }
}
