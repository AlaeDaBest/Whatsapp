package ma.ensi.messagerie.serveur;

import ma.ensi.messagerie.common.Packet;
import ma.ensi.messagerie.common.Protocol;
import ma.ensi.messagerie.dao.ConversationDAO;
import ma.ensi.messagerie.dao.MessageDAO;
import ma.ensi.messagerie.model.Utilisateur;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

/**
 * Le serveur : il attend les clients et crée un thread ClientHandler pour chacun.
 */
public class Serveur {

    private int port;

    // les utilisateurs connectés : id de l'utilisateur -> son ClientHandler
    private Map<Integer, ClientHandler> connectes = new HashMap<>();

    // partagés par tous les ClientHandler
    private ConversationDAO conversationDAO = new ConversationDAO();
    private MessageDAO messageDAO = new MessageDAO();
    private CallManager callManager = new CallManager(this);
    private RelaisUDP relais = new RelaisUDP(Protocol.PORT_UDP);

    public Serveur(int port) {
        this.port = port;
    }

    public void demarrer() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Serveur démarré sur le port " + port);
            relais.start();   // le son et l'image des appels, dans un autre thread

            while (true) {
                // accept() bloque jusqu'à l'arrivée d'un nouveau client
                Socket socket = serverSocket.accept();

                // un thread par client : le serveur peut tout de suite attendre le suivant
                ClientHandler client = new ClientHandler(socket, this);
                client.start();
            }
        } catch (IOException e) {
            System.out.println("Erreur du serveur : " + e.getMessage());
        }
    }

    /**
     * Ajoute un utilisateur aux connectés et prévient tout le monde.
     * Renvoie false s'il est déjà connecté.
     * synchronized : plusieurs ClientHandler peuvent appeler cette méthode en même temps.
     */
    public synchronized boolean connecter(Utilisateur utilisateur, ClientHandler client) {
        if (connectes.containsKey(utilisateur.getId())) {
            return false;
        }
        client.setUtilisateur(utilisateur);
        client.envoyer(new Packet(Protocol.LOGIN_OK, String.valueOf(utilisateur.getId()), utilisateur.getNom()));

        for (ClientHandler autre : connectes.values()) {
            client.envoyer(userOnline(autre.getUtilisateur()));   // le nouveau apprend qui est déjà là
            autre.envoyer(userOnline(utilisateur));               // les autres apprennent qu'il arrive
        }

        connectes.put(utilisateur.getId(), client);
        return true;
    }

    /** Retire un utilisateur des connectés et prévient ceux qui restent. */
    public synchronized void deconnecter(Utilisateur utilisateur) {
        connectes.remove(utilisateur.getId());

        for (ClientHandler autre : connectes.values()) {
            autre.envoyer(new Packet(Protocol.USER_OFFLINE, String.valueOf(utilisateur.getId())));
        }
    }

    /** Renvoie le ClientHandler d'un utilisateur, ou null s'il est hors ligne. */
    public synchronized ClientHandler trouverClient(int idUtilisateur) {
        return connectes.get(idUtilisateur);
    }

    public ConversationDAO getConversationDAO() {
        return conversationDAO;
    }

    public MessageDAO getMessageDAO() {
        return messageDAO;
    }

    public CallManager getCallManager() {
        return callManager;
    }

    public RelaisUDP getRelais() {
        return relais;
    }

    /** USER_ONLINE|id|nom */
    private Packet userOnline(Utilisateur u) {
        return new Packet(Protocol.USER_ONLINE, String.valueOf(u.getId()), u.getNom());
    }
}
