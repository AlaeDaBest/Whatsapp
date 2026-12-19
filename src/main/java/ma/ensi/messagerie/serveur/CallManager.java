package ma.ensi.messagerie.serveur;

import ma.ensi.messagerie.common.Packet;
import ma.ensi.messagerie.common.Protocol;
import ma.ensi.messagerie.dao.AppelDAO;
import ma.ensi.messagerie.model.Appel;
import ma.ensi.messagerie.model.Conversation;
import ma.ensi.messagerie.model.Utilisateur;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Gère les appels : qui appelle qui, et ce qu'il faut annoncer à chacun.
 * Les méthodes sont synchronized : les threads des deux clients et le minuteur les appellent.
 * Une réponse à un appel déjà fini est ignorée : l'autre a pu raccrocher juste avant.
 */
public class CallManager {

    private static final int DUREE_SONNERIE = 30000;   // en millisecondes

    private Serveur serveur;
    private AppelDAO appelDAO = new AppelDAO();

    // les appels qui sonnent ou qui sont en cours : id de l'appel -> appel
    private Map<Integer, Appel> appels = new HashMap<>();
    private Timer minuteur = new Timer(true);   // true : il n'empêche pas le serveur de s'arrêter

    public CallManager(Serveur serveur) {
        this.serveur = serveur;
    }

    /** CALL_REQUEST : fait sonner le destinataire, s'il est connecté et libre. */
    public synchronized void demander(Utilisateur appelant, Utilisateur destinataire, String type) throws SQLException {
        if (serveur.trouverClient(destinataire.getId()) == null) {
            envoyer(appelant, new Packet(Protocol.CALL_REFUSED, "0", Protocol.HORS_LIGNE));
            return;
        }
        if (chercherAppel(appelant) != null || chercherAppel(destinataire) != null) {
            envoyer(appelant, new Packet(Protocol.CALL_REFUSED, "0", Protocol.OCCUPE));
            return;
        }

        Conversation conversation = serveur.getConversationDAO().ouvrirPrivee(appelant, destinataire);
        Appel appel = new Appel(conversation, appelant, type);
        appelDAO.creer(appel);
        appels.put(appel.getId(), appel);

        String idAppel = String.valueOf(appel.getId());
        envoyer(appelant, new Packet(Protocol.CALL_RINGING, idAppel, String.valueOf(destinataire.getId())));
        envoyer(destinataire, new Packet(Protocol.CALL_INCOMING, idAppel,
                String.valueOf(appelant.getId()), appelant.getNom(), type));

        // dans 30 secondes, le thread du minuteur exécutera expirer()
        minuteur.schedule(new TimerTask() {
            @Override
            public void run() {
                expirer(appel);
            }
        }, DUREE_SONNERIE);
    }

    /** CALL_ACCEPT : l'appel commence pour les deux. */
    public synchronized void accepter(Utilisateur utilisateur, int idAppel) throws SQLException {
        Appel appel = appels.get(idAppel);
        if (!peutRepondre(utilisateur, appel)) {
            return;
        }
        appelDAO.demarrer(appel);
        appel.setStatut(Appel.EN_COURS);
        serveur.getRelais().ouvrir(appel);   // avant CALL_START : les paquets UDP arrivent juste après

        Packet debut = new Packet(Protocol.CALL_START, String.valueOf(idAppel), String.valueOf(Protocol.PORT_UDP));
        envoyer(appel.getInitiateur(), debut);
        envoyer(utilisateur, debut);
    }

    /** CALL_REFUSE : prévient celui qui appelle. */
    public synchronized void refuser(Utilisateur utilisateur, int idAppel) throws SQLException {
        Appel appel = appels.get(idAppel);
        if (!peutRepondre(utilisateur, appel)) {
            return;
        }
        retirer(appel, Appel.REFUSE);
        envoyer(appel.getInitiateur(), new Packet(Protocol.CALL_REFUSED, String.valueOf(idAppel), Protocol.REFUSE));
        appelDAO.refuser(appel);
    }

    /** CALL_END : l'un des deux raccroche, ou annule pendant que ça sonne. Prévient l'autre. */
    public synchronized void raccrocher(Utilisateur utilisateur, int idAppel) throws SQLException {
        Appel appel = appels.get(idAppel);
        if (appel == null || !appel.getConversation().estParticipant(utilisateur)) {
            return;
        }
        boolean enCours = appel.getStatut().equals(Appel.EN_COURS);
        retirer(appel, enCours ? Appel.TERMINE : Appel.MANQUE);

        Utilisateur autre = appel.getConversation().getAutre(utilisateur);
        envoyer(autre, new Packet(Protocol.CALL_END, String.valueOf(idAppel)));

        if (enCours) {
            appelDAO.terminer(appel);
        } else {
            appelDAO.manquer(appel);
        }
    }

    /** Un utilisateur est parti : s'il était en appel, c'est comme s'il raccrochait. */
    public synchronized void deconnecter(Utilisateur utilisateur) {
        Appel appel = chercherAppel(utilisateur);
        if (appel == null) {
            return;
        }
        try {
            raccrocher(utilisateur, appel.getId());
        } catch (SQLException e) {
            System.out.println("Erreur MySQL : " + e.getMessage());
        }
    }

    /** Appelée par le minuteur. Si ça sonne encore, l'appel est manqué. */
    private synchronized void expirer(Appel appel) {
        if (!appel.getStatut().equals(Appel.EN_ATTENTE)) {
            return;   // accepté, refusé ou annulé entre-temps
        }
        retirer(appel, Appel.MANQUE);

        String idAppel = String.valueOf(appel.getId());
        Utilisateur destinataire = appel.getConversation().getAutre(appel.getInitiateur());
        envoyer(appel.getInitiateur(), new Packet(Protocol.CALL_REFUSED, idAppel, Protocol.PAS_DE_REPONSE));
        envoyer(destinataire, new Packet(Protocol.CALL_END, idAppel));
        try {
            appelDAO.manquer(appel);
        } catch (SQLException e) {
            System.out.println("Erreur MySQL : " + e.getMessage());
        }
    }

    /** Seul le destinataire peut accepter ou refuser, et seulement pendant que ça sonne. */
    private boolean peutRepondre(Utilisateur utilisateur, Appel appel) {
        return appel != null
                && appel.getStatut().equals(Appel.EN_ATTENTE)
                && appel.getConversation().estParticipant(utilisateur)
                && !appel.estInitiateur(utilisateur);
    }

    /** L'appel est fini : ses participants sont de nouveau libres. */
    private void retirer(Appel appel, String statut) {
        appel.setStatut(statut);
        appels.remove(appel.getId());
        serveur.getRelais().fermer(appel);
    }

    /** Renvoie l'appel de cet utilisateur (qui sonne ou en cours), ou null s'il est libre. */
    private Appel chercherAppel(Utilisateur utilisateur) {
        for (Appel appel : appels.values()) {
            if (appel.getConversation().estParticipant(utilisateur)) {
                return appel;
            }
        }
        return null;
    }

    private void envoyer(Utilisateur utilisateur, Packet packet) {
        ClientHandler client = serveur.trouverClient(utilisateur.getId());
        if (client != null) {
            client.envoyer(packet);
        }
    }
}
