package ma.ensi.messagerie.client;

import java.time.LocalDateTime;

/**
 * Ce que ClientReseau annonce aux écrans quand une réponse du serveur arrive (patron Observer).
 * default : chaque écran ne redéfinit que les méthodes qui l'intéressent.
 */
public interface EcouteurClient {

    /** Le serveur a répondu : on peut envoyer des commandes. */
    default void connexionOuverte() {}

    default void serveurIntrouvable() {}

    default void connexionReussie(int id, String nom) {}

    /** Un LOGIN refusé (la raison) ou une commande refusée (le message du serveur). */
    default void erreur(String raison) {}

    default void utilisateurEnLigne(int id, String nom) {}

    default void utilisateurHorsLigne(int id) {}

    default void conversationOuverte(int idConversation, int idUtilisateur, String nom) {}

    default void messageEnvoye(int idMessage, int idConversation, LocalDateTime date) {}

    default void messageRecu(int idMessage, int idConversation, int idExpediteur, String nomExpediteur,
                             String texte, LocalDateTime date) {}

    /** Le serveur s'est arrêté ou le réseau est coupé. */
    default void connexionPerdue() {}
}
