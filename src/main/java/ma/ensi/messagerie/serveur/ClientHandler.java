package ma.ensi.messagerie.serveur;

import ma.ensi.messagerie.common.Packet;
import ma.ensi.messagerie.common.Protocol;
import ma.ensi.messagerie.dao.UtilisateurDAO;
import ma.ensi.messagerie.model.Utilisateur;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Thread qui s'occupe d'un seul client : il lit ses messages et lui répond.
 */
public class ClientHandler extends Thread {

    private Socket socket;
    private Serveur serveur;
    private BufferedReader in;   // pour lire ce que le client envoie
    private PrintWriter out;     // pour écrire au client

    private UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private Utilisateur utilisateur;   // null tant que le client n'a pas réussi son LOGIN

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

            // readLine() renvoie null quand le client ferme la connexion
            String ligne = in.readLine();
            while (ligne != null) {
                traiter(ligne);
                ligne = in.readLine();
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

        // on n'affiche que le nom de la commande : LOGIN contient un mot de passe
        System.out.println("Reçu de " + socket.getRemoteSocketAddress() + " : " + packet.getCommande());

        if (packet.getCommande().equals(Protocol.LOGIN)) {
            login(packet);
        } else if (utilisateur == null) {
            envoyerErreur(packet, Protocol.NON_CONNECTE, "Connectez-vous d'abord");
        } else {
            envoyerErreur(packet, Protocol.COMMANDE_INCONNUE, "Commande inconnue");
        }
    }

    /** LOGIN|email|motDePasse  ->  LOGIN_OK|id|nom  ou  LOGIN_FAIL|raison */
    private void login(Packet packet) {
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

        if (u == null || !u.getMdp().equals(mdp)) {
            envoyer(new Packet(Protocol.LOGIN_FAIL, Protocol.IDENTIFIANTS_INCORRECTS));
        } else if (!serveur.connecter(u, this)) {
            envoyer(new Packet(Protocol.LOGIN_FAIL, Protocol.DEJA_CONNECTE));
        } else {
            // connecter() a déjà envoyé LOGIN_OK et prévenu les autres
            System.out.println(u.getNom() + " est en ligne");
        }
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
