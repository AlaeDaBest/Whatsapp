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

    /** Enregistre le message et lui donne son id. Il est noté 'ENVOYE' pour chaque destinataire. */
    public void enregistrer(Message message) throws SQLException {
        String sqlMessage = "INSERT INTO message (id_conversation, id_expediteur, contenu, date_envoi) VALUES (?, ?, ?, ?)";
        String sqlAccuse = "INSERT INTO accuse_message (id_message, id_destinataire) VALUES (?, ?)";   // statut 'ENVOYE' par défaut

        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps1 = con.prepareStatement(sqlMessage, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement ps2 = con.prepareStatement(sqlAccuse)) {

            con.setAutoCommit(false);   // transaction : le message et ses accusés, ou rien

            ps1.setInt(1, message.getConversation().getId());
            ps1.setInt(2, message.getExpediteur().getId());
            ps1.setString(3, message.getContenu());
            ps1.setObject(4, message.getDateEnvoi());
            ps1.executeUpdate();

            ResultSet cles = ps1.getGeneratedKeys();   // l'id choisi par MySQL (AUTO_INCREMENT)
            cles.next();
            message.setId(cles.getInt(1));

            for (Utilisateur participant : message.getConversation().getParticipants()) {
                if (participant.getId() != message.getExpediteur().getId()) {
                    ps2.setInt(1, message.getId());
                    ps2.setInt(2, participant.getId());
                    ps2.executeUpdate();
                }
            }

            con.commit();
        }
    }

    /**
     * Note que ce destinataire a reçu le message : 'ENVOYE' devient 'RECU'.
     * Renvoie false si c'était déjà fait : il ne faut pas lui envoyer le message une deuxième fois.
     */
    public boolean marquerRecu(Message message, Utilisateur destinataire) throws SQLException {
        String sql = "UPDATE accuse_message SET statut = 'RECU', date_maj = NOW()"
                + " WHERE id_message = ? AND id_destinataire = ? AND statut = 'ENVOYE'";
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, message.getId());
            ps.setInt(2, destinataire.getId());
            return ps.executeUpdate() == 1;   // le nombre de lignes modifiées
        }
    }

    /** Renvoie les messages que cet utilisateur n'a pas encore reçus, du plus ancien au plus récent. */
    public List<Message> lireEnAttente(Utilisateur destinataire) throws SQLException {
        String sql = "SELECT m.id, m.id_conversation, m.contenu, m.date_envoi, u.id AS id_expediteur, u.nom, u.email, u.mdp"
                + " FROM accuse_message a"
                + " JOIN message m ON m.id = a.id_message"
                + " JOIN utilisateur u ON u.id = m.id_expediteur"
                + " WHERE a.id_destinataire = ? AND a.statut = 'ENVOYE' AND m.est_supprime = FALSE"
                + " ORDER BY m.id";
        List<Message> messages = new ArrayList<>();
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, destinataire.getId());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                // seul l'id de la conversation sert à la livraison : pas besoin de ses participants
                Conversation conversation = new Conversation(rs.getInt("id_conversation"), List.of());
                messages.add(lireMessage(rs, conversation));
            }
        }
        return messages;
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
                // au début de la liste : on remet dans l'ordre chronologique
                messages.add(0, lireMessage(rs, conversation));
            }
        }
        return messages;
    }

    /** Transforme la ligne actuelle du résultat en Message. */
    private Message lireMessage(ResultSet rs, Conversation conversation) throws SQLException {
        Utilisateur expediteur = new Utilisateur(rs.getInt("id_expediteur"), rs.getString("nom"),
                rs.getString("email"), rs.getString("mdp"));
        return new Message(rs.getInt("id"), conversation, expediteur,
                rs.getString("contenu"), rs.getObject("date_envoi", LocalDateTime.class));
    }
}
