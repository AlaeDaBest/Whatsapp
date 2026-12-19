package ma.ensi.messagerie.model;

/**
 * Un appel audio ou vidéo dans une conversation. Ses dates sont écrites directement en base par AppelDAO.
 */
public class Appel {

    // Les statuts possibles, comme dans la table appel
    public static final String EN_ATTENTE = "EN_ATTENTE";   // ça sonne
    public static final String EN_COURS = "EN_COURS";
    public static final String TERMINE = "TERMINE";
    public static final String REFUSE = "REFUSE";
    public static final String MANQUE = "MANQUE";           // annulé ou sans réponse

    private int id;   // donné par AppelDAO au moment de l'enregistrement
    private Conversation conversation;
    private Utilisateur initiateur;
    private String type;   // AUDIO ou VIDEO
    private String statut = EN_ATTENTE;

    public Appel(Conversation conversation, Utilisateur initiateur, String type) {
        this.conversation = conversation;
        this.initiateur = initiateur;
        this.type = type;
    }

    public boolean estInitiateur(Utilisateur utilisateur) {
        return initiateur.getId() == utilisateur.getId();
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

    public Utilisateur getInitiateur() {
        return initiateur;
    }

    public String getType() {
        return type;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}
