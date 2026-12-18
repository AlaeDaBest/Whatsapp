package ma.ensi.messagerie.serveur;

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

    public Serveur(int port) {
        this.port = port;
    }

    public void demarrer() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Serveur démarré sur le port " + port);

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
     * Ajoute un utilisateur aux connectés. Renvoie false s'il est déjà connecté.
     * synchronized : plusieurs ClientHandler peuvent appeler cette méthode en même temps.
     */
    public synchronized boolean connecter(Utilisateur utilisateur, ClientHandler client) {
        if (connectes.containsKey(utilisateur.getId())) {
            return false;
        }
        connectes.put(utilisateur.getId(), client);
        return true;
    }

    /** Retire un utilisateur des connectés. */
    public synchronized void deconnecter(Utilisateur utilisateur) {
        connectes.remove(utilisateur.getId());
    }
}
