package ma.ensi.messagerie.dao;

import ma.ensi.messagerie.model.Utilisateur;

import java.util.ArrayList;
import java.util.List;

/**
 * Donne accès aux utilisateurs.
 * Provisoire : des utilisateurs de test écrits dans le code. À l'étape 4, ils viendront de MySQL
 * et les mots de passe seront hachés.
 */
public class UtilisateurDAO {

    private List<Utilisateur> utilisateurs = new ArrayList<>();

    public UtilisateurDAO() {
        utilisateurs.add(new Utilisateur(1, "Alae", "alae@mail.com", "1234"));
        utilisateurs.add(new Utilisateur(2, "Badr", "badr@mail.com", "1234"));
        utilisateurs.add(new Utilisateur(3, "Chaima", "chaima@mail.com", "1234"));
    }

    /** Renvoie l'utilisateur qui a cet email, ou null s'il n'existe pas. */
    public Utilisateur trouverParEmail(String email) {
        for (Utilisateur u : utilisateurs) {
            if (u.getEmail().equalsIgnoreCase(email)) {
                return u;
            }
        }
        return null;
    }
}
