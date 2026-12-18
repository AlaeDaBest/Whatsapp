package ma.ensi.messagerie.model;

/**
 * Un utilisateur de la messagerie.
 */
public class Utilisateur {

    private int id;
    private String nom;
    private String email;
    private String mdp;

    public Utilisateur(int id, String nom, String email, String mdp) {
        this.id = id;
        this.nom = nom;
        this.email = email;
        this.mdp = mdp;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getEmail() {
        return email;
    }

    public String getMdp() {
        return mdp;
    }
}
