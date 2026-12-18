package ma.ensi.messagerie.dao;

import ma.ensi.messagerie.model.Message;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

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
}
