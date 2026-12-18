package ma.ensi.messagerie.dao;

import ma.ensi.messagerie.model.Conversation;
import ma.ensi.messagerie.model.Utilisateur;

import java.util.ArrayList;
import java.util.List;

/**
 * Donne accès aux conversations.
 * Provisoire : gardées en mémoire, donc perdues à l'arrêt du serveur. MySQL à l'étape 4.
 * synchronized : les threads de tous les clients partagent le même ConversationDAO.
 */
public class ConversationDAO {

    private List<Conversation> conversations = new ArrayList<>();

    /** Renvoie la conversation privée entre deux utilisateurs. La crée si elle n'existe pas. */
    public synchronized Conversation ouvrirPrivee(Utilisateur u1, Utilisateur u2) {
        for (Conversation c : conversations) {
            if (c.estParticipant(u1) && c.estParticipant(u2)) {
                return c;
            }
        }
        Conversation nouvelle = new Conversation(conversations.size() + 1, List.of(u1, u2));
        conversations.add(nouvelle);
        return nouvelle;
    }

    /** Renvoie la conversation qui a cet id, ou null si elle n'existe pas. */
    public synchronized Conversation trouverParId(int id) {
        for (Conversation c : conversations) {
            if (c.getId() == id) {
                return c;
            }
        }
        return null;
    }
}
