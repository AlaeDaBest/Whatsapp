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

    /** Le compte est créé, mais on n'est pas encore connecté. */
    default void inscriptionReussie(int id) {}

    /** Un LOGIN ou un REGISTER refusé (la raison), ou une commande refusée (le message du serveur). */
    default void erreur(String raison) {}

    default void utilisateurEnLigne(int id, String nom) {}

    default void utilisateurHorsLigne(int id) {}

    /** Une conversation qui existe déjà. Appelée une fois par conversation, après demanderConversations(). */
    default void conversationExistante(int idConversation, int idUtilisateur, String nom) {}

    default void conversationOuverte(int idConversation, int idUtilisateur, String nom) {}

    default void messageEnvoye(int idMessage, int idConversation, LocalDateTime date) {}

    default void messageRecu(int idMessage, int idConversation, int idExpediteur, String nomExpediteur,
                             String texte, LocalDateTime date) {}

    /** Un ancien message de la conversation. Appelée une fois par message, du plus ancien au plus récent. */
    default void messageHistorique(int idMessage, int idConversation, int idExpediteur, String nomExpediteur,
                                   String texte, LocalDateTime date) {}

    /** Tous les anciens messages ont été reçus. */
    default void historiqueTermine(int idConversation) {}

    /** Notre demande d'appel est acceptée par le serveur : ça sonne chez l'autre. */
    default void appelSonne(int idAppel) {}

    /** Quelqu'un nous appelle. */
    default void appelEntrant(int idAppel, int idAppelant, String nomAppelant, String type) {}

    /** L'autre a décroché (ou nous) : l'appel commence. */
    default void appelDemarre(int idAppel, int portUdp) {}

    /** Notre appel n'a pas lieu. idAppel vaut 0 s'il n'a même pas sonné. */
    default void appelRefuse(int idAppel, String raison) {}

    /** L'autre a raccroché, annulé, ou s'est déconnecté. */
    default void appelTermine(int idAppel) {}

    /** Le serveur s'est arrêté ou le réseau est coupé. */
    default void connexionPerdue() {}
}
