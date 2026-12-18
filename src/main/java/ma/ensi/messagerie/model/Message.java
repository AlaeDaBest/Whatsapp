package ma.ensi.messagerie.model;

import java.time.LocalDateTime;

/**
 * Un message envoyé par un utilisateur dans une conversation.
 */
public class Message {

    private int id;   // donné par MessageDAO au moment de l'enregistrement
    private Conversation conversation;
    private Utilisateur expediteur;
    private String contenu;
    private LocalDateTime dateEnvoi;

    public Message(Conversation conversation, Utilisateur expediteur, String contenu) {
        this.conversation = conversation;
        this.expediteur = expediteur;
        this.contenu = contenu;
        this.dateEnvoi = LocalDateTime.now().withNano(0);   // à la seconde près, comme dans la base
    }

    /** Un message lu dans la base : il a déjà un id et une date. */
    public Message(int id, Conversation conversation, Utilisateur expediteur, String contenu, LocalDateTime dateEnvoi) {
        this.id = id;
        this.conversation = conversation;
        this.expediteur = expediteur;
        this.contenu = contenu;
        this.dateEnvoi = dateEnvoi;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public Utilisateur getExpediteur() {
        return expediteur;
    }

    public String getContenu() {
        return contenu;
    }

    public LocalDateTime getDateEnvoi() {
        return dateEnvoi;
    }
}
