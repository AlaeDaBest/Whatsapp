package ma.ensi.messagerie.client;

import javafx.scene.layout.VBox;

/**
 * Une personne affichée dans la liste des contacts, avec sa conversation.
 */
public class Contact {

    private int id;
    private String nom;
    private boolean enLigne = false;  // devient true avec USER_ONLINE
    private int idConversation = 0;   // 0 tant que la conversation n'est pas ouverte
    private int nonLus = 0;
    private boolean historiqueCharge = false;   // true quand les anciens messages sont affichés
    private int dernierId = 0;                  // id du dernier message de l'historique
    private VBox messages = new VBox();   // les messages échangés avec cette personne

    public Contact(int id, String nom) {
        this.id = id;
        this.nom = nom;
        messages.getStyleClass().add("messages");
    }

    /** Le texte affiché dans la liste. */
    @Override
    public String toString() {
        String texte = nom;
        if (!enLigne) {
            texte += " (hors ligne)";
        }
        if (nonLus > 0) {
            texte += " - " + nonLus + " non lu(s)";
        }
        return texte;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public boolean isEnLigne() {
        return enLigne;
    }

    public void setEnLigne(boolean enLigne) {
        this.enLigne = enLigne;
    }

    public int getIdConversation() {
        return idConversation;
    }

    public void setIdConversation(int idConversation) {
        this.idConversation = idConversation;
    }

    public int getNonLus() {
        return nonLus;
    }

    public void setNonLus(int nonLus) {
        this.nonLus = nonLus;
    }

    public boolean isHistoriqueCharge() {
        return historiqueCharge;
    }

    public void setHistoriqueCharge(boolean historiqueCharge) {
        this.historiqueCharge = historiqueCharge;
    }

    public int getDernierId() {
        return dernierId;
    }

    public void setDernierId(int dernierId) {
        this.dernierId = dernierId;
    }

    public VBox getMessages() {
        return messages;
    }
}
