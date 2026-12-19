package ma.ensi.messagerie.dao;

import ma.ensi.messagerie.model.Appel;
import ma.ensi.messagerie.model.Utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Enregistre les appels et leurs participants dans la base.
 */
public class AppelDAO {

    /** Enregistre l'appel et lui donne son id. Les participants de la conversation sont tous 'INVITE'. */
    public void creer(Appel appel) throws SQLException {
        String sqlAppel = "INSERT INTO appel (id_conversation, id_initiateur, type) VALUES (?, ?, ?)";
        String sqlParticipant = "INSERT INTO appel_participant (id_appel, id_utilisateur) VALUES (?, ?)";

        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps1 = con.prepareStatement(sqlAppel, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement ps2 = con.prepareStatement(sqlParticipant)) {

            con.setAutoCommit(false);   // transaction : l'appel et ses participants, ou rien

            ps1.setInt(1, appel.getConversation().getId());
            ps1.setInt(2, appel.getInitiateur().getId());
            ps1.setString(3, appel.getType());
            ps1.executeUpdate();

            ResultSet cles = ps1.getGeneratedKeys();   // l'id choisi par MySQL (AUTO_INCREMENT)
            cles.next();
            appel.setId(cles.getInt(1));

            for (Utilisateur participant : appel.getConversation().getParticipants()) {
                ps2.setInt(1, appel.getId());
                ps2.setInt(2, participant.getId());
                ps2.executeUpdate();
            }

            con.commit();
        }
    }

    /** L'appel commence : il est 'EN_COURS' et tous ses participants sont 'PRESENT'. */
    public void demarrer(Appel appel) throws SQLException {
        executer("UPDATE appel SET statut = 'EN_COURS' WHERE id = ?", appel);
        executer("UPDATE appel_participant SET statut = 'PRESENT', date_entree = NOW() WHERE id_appel = ?", appel);
    }

    /** Le destinataire a refusé. */
    public void refuser(Appel appel) throws SQLException {
        executer("UPDATE appel SET statut = 'REFUSE', date_fin = NOW() WHERE id = ?", appel);
        executer("UPDATE appel_participant p JOIN appel a ON a.id = p.id_appel SET p.statut = 'REFUSE'"
                + " WHERE p.id_appel = ? AND p.id_utilisateur <> a.id_initiateur", appel);
    }

    /** Annulé ou sans réponse. */
    public void manquer(Appel appel) throws SQLException {
        executer("UPDATE appel SET statut = 'MANQUE', date_fin = NOW() WHERE id = ?", appel);
    }

    /** Quelqu'un a raccroché. */
    public void terminer(Appel appel) throws SQLException {
        executer("UPDATE appel SET statut = 'TERMINE', date_fin = NOW() WHERE id = ?", appel);
        executer("UPDATE appel_participant SET statut = 'PARTI', date_sortie = NOW() WHERE id_appel = ?", appel);
    }

    /** Exécute une requête dont le seul « ? » est l'id de l'appel. */
    private void executer(String sql, Appel appel) throws SQLException {
        try (Connection con = ConnexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, appel.getId());
            ps.executeUpdate();
        }
    }
}
