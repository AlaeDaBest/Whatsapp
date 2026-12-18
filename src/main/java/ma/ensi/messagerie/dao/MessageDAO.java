package ma.ensi.messagerie.dao;

import ma.ensi.messagerie.model.Message;

import java.util.ArrayList;
import java.util.List;

/**
 * Enregistre les messages.
 * Provisoire : gardés en mémoire, donc perdus à l'arrêt du serveur. MySQL à l'étape 4.
 * synchronized : les threads de tous les clients partagent le même MessageDAO.
 */
public class MessageDAO {

    private List<Message> messages = new ArrayList<>();

    /** Enregistre le message et lui donne son id. */
    public synchronized void enregistrer(Message message) {
        message.setId(messages.size() + 1);
        messages.add(message);
    }
}
