package ma.ensi.messagerie.serveur;

import ma.ensi.messagerie.common.Packet;
import ma.ensi.messagerie.common.Protocol;
import ma.ensi.messagerie.dao.UtilisateurDAO;
import ma.ensi.messagerie.model.Conversation;
import ma.ensi.messagerie.model.Message;
import ma.ensi.messagerie.model.Utilisateur;
import org.mindrot.jbcrypt.BCrypt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;

/**
 * Thread qui s'occupe d'un seul client : il lit ses messages et lui répond.
 */
public class ClientHandler extends Thread {

    private static final int MAX_HISTORIQUE = 100;   // au maximum, quoi que demande le client
    private static final int MIN_MDP = 4;            // longueur minimale d'un mot de passe

    private Socket socket;
    private Serveur serveur;
    private BufferedReader in;   // pour lire ce que le client envoie
    private PrintWriter out;     // pour écrire au client

    private UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private Utilisateur utilisateur;   // null tant que le client n'a pas réussi son LOGIN
    private boolean actif = true;      // devient false quand le client s'en va

    public ClientHandler(Socket socket, Serveur serveur) {
        this.socket = socket;
        this.serveur = serveur;
    }

    @Override
    public void run() {
        System.out.println("Client connecté : " + socket.getRemoteSocketAddress());

        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            while (actif) {
                String ligne = in.readLine();
                if (ligne == null) {
                    actif = false;   // le client a fermé la connexion sans LOGOUT
                } else {
                    traiter(ligne);
                }
            }
        } catch (IOException e) {
            System.out.println("Connexion perdue : " + e.getMessage());
        } finally {
            fermer();
        }
    }

    /** Traite une ligne reçue : choisit la bonne méthode selon la commande. */
    private void traiter(String ligne) {
        Packet packet = Packet.parse(ligne);

        // on n'affiche que le nom de la commande : LOGIN et REGISTER contiennent un mot de passe
        System.out.println("Reçu de " + socket.getRemoteSocketAddress() + " : " + packet.getCommande());

        try {
            if (packet.getCommande().equals(Protocol.LOGIN)) {
                login(packet);
            } else if (packet.getCommande().equals(Protocol.REGISTER)) {
                inscrire(packet);
            } else if (utilisateur == null) {
                envoyerErreur(packet, Protocol.NON_CONNECTE, "Connectez-vous d'abord");
            } else if (packet.getCommande().equals(Protocol.CONV_LIST)) {
                listerConversations();
            } else if (packet.getCommande().equals(Protocol.CONV_OPEN)) {
                ouvrirConversation(packet);
            } else if (packet.getCommande().equals(Protocol.MSG_SEND)) {
                envoyerMessage(packet);
            } else if (packet.getCommande().equals(Protocol.HISTORY)) {
                envoyerHistorique(packet);
            } else if (packet.getCommande().equals(Protocol.CALL_REQUEST)) {
                demanderAppel(packet);
            } else if (packet.getCommande().equals(Protocol.CALL_ACCEPT)
                    || packet.getCommande().equals(Protocol.CALL_REFUSE)
                    || packet.getCommande().equals(Protocol.CALL_END)) {
                repondreAppel(packet);
            } else if (packet.getCommande().equals(Protocol.LOGOUT)) {
                actif = false;   // la boucle de run() s'arrête, puis fermer() prévient les autres
            } else {
                envoyerErreur(packet, Protocol.COMMANDE_INCONNUE, "Commande inconnue");
            }
        } catch (NumberFormatException e) {
            // levée par packet.getInt()
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, "L'identifiant doit être un nombre");
        } catch (SQLException e) {
            // levée par les DAO : le détail reste dans la console du serveur
            System.out.println("Erreur MySQL : " + e.getMessage());
            envoyerErreur(packet, Protocol.ERREUR_SERVEUR, "Problème avec la base de données");
        }
    }

    /** REGISTER|nom|email|motDePasse  ->  REGISTER_OK|id  ou  REGISTER_FAIL|raison */
    private void inscrire(Packet packet) throws SQLException {
        if (packet.getNbParams() != 3) {
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, "REGISTER attend un nom, un email et un mot de passe");
            return;
        }

        String nom = packet.get(0).trim();
        String email = packet.get(1).trim();
        String mdp = packet.get(2);
        if (!champsValides(nom, email, mdp)) {
            envoyer(new Packet(Protocol.REGISTER_FAIL, Protocol.CHAMPS_INVALIDES));
            return;
        }

        // on n'enregistre jamais le vrai mot de passe, seulement son hachage
        int id = utilisateurDAO.creer(nom, email, BCrypt.hashpw(mdp, BCrypt.gensalt()));
        if (id == 0) {
            envoyer(new Packet(Protocol.REGISTER_FAIL, Protocol.EMAIL_EXISTE));
        } else {
            envoyer(new Packet(Protocol.REGISTER_OK, String.valueOf(id)));
        }
    }

    /** Les longueurs maximales sont celles des colonnes de la table utilisateur. */
    private boolean champsValides(String nom, String email, String mdp) {
        return !nom.isEmpty() && nom.length() <= 50
                && email.length() <= 100
                && email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")   // quelquechose@domaine.com, sans espace
                && mdp.length() >= MIN_MDP;
    }

    /** LOGIN|email|motDePasse  ->  LOGIN_OK|id|nom  ou  LOGIN_FAIL|raison */
    private void login(Packet packet) throws SQLException {
        if (packet.getNbParams() != 2) {
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, "LOGIN attend un email et un mot de passe");
            return;
        }
        if (utilisateur != null) {
            envoyer(new Packet(Protocol.LOGIN_FAIL, Protocol.DEJA_CONNECTE));
            return;
        }

        String email = packet.get(0);
        String mdp = packet.get(1);
        Utilisateur u = utilisateurDAO.trouverParEmail(email);

        // u.getMdp() est haché : checkpw() vérifie si mdp correspond à ce hachage
        if (u == null || !BCrypt.checkpw(mdp, u.getMdp())) {
            envoyer(new Packet(Protocol.LOGIN_FAIL, Protocol.IDENTIFIANTS_INCORRECTS));
        } else if (!serveur.connecter(u, this)) {
            envoyer(new Packet(Protocol.LOGIN_FAIL, Protocol.DEJA_CONNECTE));
        } else {
            // connecter() a déjà envoyé LOGIN_OK et prévenu les autres
            System.out.println(u.getNom() + " est en ligne");
            livrerMessagesEnAttente();
        }
    }

    /** Après le LOGIN : envoie au client les messages arrivés pendant qu'il était hors ligne. */
    private void livrerMessagesEnAttente() throws SQLException {
        for (Message message : serveur.getMessageDAO().lireEnAttente(utilisateur)) {
            livrer(message);
        }
    }

    /**
     * Envoie un message à ce client, une seule fois.
     * Au moment du LOGIN, deux threads peuvent vouloir livrer le même message (celui de l'expéditeur
     * et le nôtre) : marquerRecu() ne renvoie true qu'au premier.
     */
    private void livrer(Message message) throws SQLException {
        if (serveur.getMessageDAO().marquerRecu(message, utilisateur)) {
            envoyer(packetMessage(Protocol.MSG_RECEIVE, message));
        }
    }

    /** CONV_LIST  ->  un CONV_ITEM|idConversation|idUtilisateur|nom par conversation privée */
    private void listerConversations() throws SQLException {
        for (Conversation conversation : serveur.getConversationDAO().listerPrivees(utilisateur)) {
            Utilisateur autre = conversation.getAutre(utilisateur);
            envoyer(new Packet(Protocol.CONV_ITEM, String.valueOf(conversation.getId()),
                    String.valueOf(autre.getId()), autre.getNom()));
        }
    }

    /** CONV_OPEN|idUtilisateur  ->  CONV_OPENED|idConversation|idUtilisateur|nom */
    private void ouvrirConversation(Packet packet) throws SQLException {
        if (packet.getNbParams() != 1) {
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, "CONV_OPEN attend un identifiant d'utilisateur");
            return;
        }

        Utilisateur autre = utilisateurDAO.trouverParId(packet.getInt(0));
        if (autre == null) {
            envoyerErreur(packet, Protocol.INTROUVABLE, "Utilisateur introuvable");
            return;
        }
        if (autre.getId() == utilisateur.getId()) {
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, "Impossible d'ouvrir une conversation avec soi-même");
            return;
        }

        Conversation conversation = serveur.getConversationDAO().ouvrirPrivee(utilisateur, autre);
        envoyer(new Packet(Protocol.CONV_OPENED, String.valueOf(conversation.getId()),
                String.valueOf(autre.getId()), autre.getNom()));
    }

    /** MSG_SEND|idConversation|texte  ->  MSG_SENT à l'expéditeur, MSG_RECEIVE aux autres participants */
    private void envoyerMessage(Packet packet) throws SQLException {
        if (packet.getNbParams() != 2) {
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, "MSG_SEND attend une conversation et un texte");
            return;
        }

        // 1. vérifier la conversation
        Conversation conversation = verifierConversation(packet);
        if (conversation == null) {
            return;
        }

        // 2. enregistrer le message
        Message message = new Message(conversation, utilisateur, packet.get(1));
        serveur.getMessageDAO().enregistrer(message);

        String idMessage = String.valueOf(message.getId());
        String idConversation = String.valueOf(conversation.getId());
        String date = message.getDateEnvoi().format(Protocol.FORMAT_DATE);

        // 3. confirmer à l'expéditeur
        envoyer(new Packet(Protocol.MSG_SENT, idMessage, idConversation, date));

        // 4. transmettre aux autres participants connectés ; les autres le recevront à leur prochain LOGIN
        for (Utilisateur participant : conversation.getParticipants()) {
            ClientHandler client = serveur.trouverClient(participant.getId());
            if (client != null && participant.getId() != utilisateur.getId()) {
                client.livrer(message);
            }
        }
    }

    /**
     * HISTORY|idConversation|nombreMax  ->  un HISTORY_ITEM par message, puis HISTORY_END
     * synchronized, comme envoyer() : un nouveau message ne peut pas arriver au milieu de l'historique.
     */
    private synchronized void envoyerHistorique(Packet packet) throws SQLException {
        if (packet.getNbParams() != 2 || packet.getInt(1) < 1) {
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, "HISTORY attend une conversation et un nombre de messages");
            return;
        }
        Conversation conversation = verifierConversation(packet);
        if (conversation == null) {
            return;
        }

        int nombreMax = Math.min(packet.getInt(1), MAX_HISTORIQUE);
        List<Message> messages = serveur.getMessageDAO().lireHistorique(conversation, nombreMax);
        for (Message message : messages) {
            envoyer(packetMessage(Protocol.HISTORY_ITEM, message));
        }
        envoyer(new Packet(Protocol.HISTORY_END, String.valueOf(conversation.getId()), String.valueOf(messages.size())));
    }

    /** CALL_REQUEST|idDestinataire|type : la suite est dans CallManager */
    private void demanderAppel(Packet packet) throws SQLException {
        if (packet.getNbParams() != 2
                || !(packet.get(1).equals(Protocol.AUDIO) || packet.get(1).equals(Protocol.VIDEO))) {
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, "CALL_REQUEST attend un utilisateur et AUDIO ou VIDEO");
            return;
        }

        Utilisateur destinataire = utilisateurDAO.trouverParId(packet.getInt(0));
        if (destinataire == null) {
            envoyerErreur(packet, Protocol.INTROUVABLE, "Utilisateur introuvable");
        } else if (destinataire.getId() == utilisateur.getId()) {
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, "Impossible de s'appeler soi-même");
        } else {
            serveur.getCallManager().demander(utilisateur, destinataire, packet.get(1));
        }
    }

    /** CALL_ACCEPT|idAppel, CALL_REFUSE|idAppel ou CALL_END|idAppel */
    private void repondreAppel(Packet packet) throws SQLException {
        if (packet.getNbParams() != 1) {
            envoyerErreur(packet, Protocol.FORMAT_INVALIDE, packet.getCommande() + " attend un identifiant d'appel");
            return;
        }

        int idAppel = packet.getInt(0);
        if (packet.getCommande().equals(Protocol.CALL_ACCEPT)) {
            serveur.getCallManager().accepter(utilisateur, idAppel);
        } else if (packet.getCommande().equals(Protocol.CALL_REFUSE)) {
            serveur.getCallManager().refuser(utilisateur, idAppel);
        } else {
            serveur.getCallManager().raccrocher(utilisateur, idAppel);
        }
    }

    /**
     * Renvoie la conversation dont l'id est le premier paramètre du packet.
     * Si elle n'existe pas ou si le client n'en fait pas partie : lui envoie une erreur et renvoie null.
     */
    private Conversation verifierConversation(Packet packet) throws SQLException {
        Conversation conversation = serveur.getConversationDAO().trouverParId(packet.getInt(0));
        if (conversation == null) {
            envoyerErreur(packet, Protocol.INTROUVABLE, "Conversation introuvable");
            return null;
        }
        if (!conversation.estParticipant(utilisateur)) {
            envoyerErreur(packet, Protocol.PAS_PARTICIPANT, "Vous ne faites pas partie de cette conversation");
            return null;
        }
        return conversation;
    }

    /** MSG_RECEIVE et HISTORY_ITEM ont les mêmes paramètres : idMessage|idConversation|idExpediteur|nom|texte|date */
    private Packet packetMessage(String commande, Message message) {
        Utilisateur expediteur = message.getExpediteur();
        return new Packet(commande, String.valueOf(message.getId()), String.valueOf(message.getConversation().getId()),
                String.valueOf(expediteur.getId()), expediteur.getNom(), message.getContenu(),
                message.getDateEnvoi().format(Protocol.FORMAT_DATE));
    }

    private void envoyerErreur(Packet packet, String code, String message) {
        envoyer(new Packet(Protocol.ERROR, packet.getCommande(), code, message));
    }

    /** Envoie un Packet au client. synchronized : les threads des autres clients l'appellent aussi. */
    public synchronized void envoyer(Packet packet) {
        out.println(packet.toLigne());
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    private void fermer() {
        if (utilisateur != null) {
            serveur.deconnecter(utilisateur);
            serveur.getCallManager().deconnecter(utilisateur);   // s'il était en appel
            System.out.println(utilisateur.getNom() + " est hors ligne");
        }
        try {
            socket.close();
        } catch (IOException e) {
            System.out.println("Erreur de fermeture : " + e.getMessage());
        }
        System.out.println("Client déconnecté : " + socket.getRemoteSocketAddress());
    }
}
