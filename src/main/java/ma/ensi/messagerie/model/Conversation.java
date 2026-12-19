package ma.ensi.messagerie.model;

import java.util.List;

/**
 * Une conversation entre plusieurs utilisateurs (2 pour une conversation privée).
 */
public class Conversation {

    private int id;
    private List<Utilisateur> participants;

    public Conversation(int id, List<Utilisateur> participants) {
        this.id = id;
        this.participants = participants;
    }

    public boolean estParticipant(Utilisateur utilisateur) {
        for (Utilisateur u : participants) {
            if (u.getId() == utilisateur.getId()) {
                return true;
            }
        }
        return false;
    }

    /** Pour une conversation privée : la personne avec qui cet utilisateur parle. */
    public Utilisateur getAutre(Utilisateur utilisateur) {
        for (Utilisateur u : participants) {
            if (u.getId() != utilisateur.getId()) {
                return u;
            }
        }
        return null;
    }

    public int getId() {
        return id;
    }

    public List<Utilisateur> getParticipants() {
        return participants;
    }
}
