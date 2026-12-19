package ma.ensi.messagerie.client;

import javafx.application.Platform;
import ma.ensi.messagerie.common.Packet;
import ma.ensi.messagerie.common.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Relie l'interface au serveur : envoie les commandes et, dans son propre thread, lit les réponses.
 */
public class ClientReseau extends Thread {

    private String hote;
    private int port;
    private Socket socket = new Socket();
    private BufferedReader in;
    private PrintWriter out;

    private int idUtilisateur = 0;          // 0 tant qu'on n'est pas connecté
    private EcouteurClient ecouteur;        // l'écran à prévenir
    private boolean departVoulu = false;    // true si c'est nous qui quittons

    /** Prépare la connexion. C'est start() qui la lance, puis l'écouteur est prévenu du résultat. */
    public ClientReseau(String hote, int port, EcouteurClient ecouteur) {
        this.hote = hote;
        this.port = port;
        this.ecouteur = ecouteur;
        setDaemon(true);   // ce thread n'empêche pas l'application de se fermer
    }

    /** Change l'écran à prévenir (par exemple : de l'écran de connexion à la fenêtre de chat). */
    public void setEcouteur(EcouteurClient ecouteur) {
        this.ecouteur = ecouteur;
    }

    public String getHote() {
        return hote;
    }

    public int getIdUtilisateur() {
        return idUtilisateur;
    }

    // ---- Ce que l'interface demande au serveur ----

    public void connecter(String email, String mdp) {
        envoyer(new Packet(Protocol.LOGIN, email, mdp));
    }

    public void inscrire(String nom, String email, String mdp) {
        envoyer(new Packet(Protocol.REGISTER, nom, email, mdp));
    }

    /** Demande la liste des conversations déjà commencées. */
    public void demanderConversations() {
        envoyer(new Packet(Protocol.CONV_LIST));
    }

    public void ouvrirConversation(int idUtilisateur) {
        envoyer(new Packet(Protocol.CONV_OPEN, String.valueOf(idUtilisateur)));
    }

    public void envoyerMessage(int idConversation, String texte) {
        envoyer(new Packet(Protocol.MSG_SEND, String.valueOf(idConversation), texte));
    }

    public void seDeconnecter() {
        departVoulu = true;
        envoyer(new Packet(Protocol.LOGOUT));
    }

    /** Demande les derniers messages d'une conversation. */
    public void demanderHistorique(int idConversation, int nombreMax) {
        envoyer(new Packet(Protocol.HISTORY, String.valueOf(idConversation), String.valueOf(nombreMax)));
    }

    /** type : Protocol.AUDIO ou Protocol.VIDEO */
    public void appeler(int idUtilisateur, String type) {
        envoyer(new Packet(Protocol.CALL_REQUEST, String.valueOf(idUtilisateur), type));
    }

    public void accepterAppel(int idAppel) {
        envoyer(new Packet(Protocol.CALL_ACCEPT, String.valueOf(idAppel)));
    }

    public void refuserAppel(int idAppel) {
        envoyer(new Packet(Protocol.CALL_REFUSE, String.valueOf(idAppel)));
    }

    public void raccrocher(int idAppel) {
        envoyer(new Packet(Protocol.CALL_END, String.valueOf(idAppel)));
    }

    private void envoyer(Packet packet) {
        out.println(packet.toLigne());
    }

    // ---- Ce que le serveur nous envoie ----

    @Override
    public void run() {
        try {
            ouvrir();
        } catch (IOException e) {
            Platform.runLater(() -> ecouteur.serveurIntrouvable());
            return;
        }
        Platform.runLater(() -> ecouteur.connexionOuverte());
        lire();
    }

    /** Se connecte au serveur. Peut prendre quelques secondes, donc jamais dans le thread JavaFX. */
    private void ouvrir() throws IOException {
        socket.connect(new InetSocketAddress(hote, port), 3000);   // 3 secondes maximum
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    /** Lit les lignes du serveur jusqu'à la fin de la connexion. */
    private void lire() {
        try {
            String ligne = in.readLine();
            while (ligne != null) {
                Packet packet = Packet.parse(ligne);
                // seul le thread JavaFX a le droit de modifier l'interface : on lui confie le travail
                Platform.runLater(() -> traiter(packet));
                ligne = in.readLine();
            }
        } catch (IOException e) {
            System.out.println("Connexion perdue : " + e.getMessage());
        } finally {
            Platform.runLater(() -> fermer());
        }
    }

    /** Prévient l'écran selon la commande reçue. Exécutée par le thread JavaFX. */
    private void traiter(Packet p) {
        switch (p.getCommande()) {
            case Protocol.LOGIN_OK:
                idUtilisateur = p.getInt(0);
                ecouteur.connexionReussie(idUtilisateur, p.get(1));
                break;
            case Protocol.LOGIN_FAIL:
                ecouteur.erreur(p.get(0));
                break;
            case Protocol.REGISTER_OK:
                ecouteur.inscriptionReussie(p.getInt(0));
                break;
            case Protocol.REGISTER_FAIL:
                ecouteur.erreur(p.get(0));
                break;
            case Protocol.USER_ONLINE:
                ecouteur.utilisateurEnLigne(p.getInt(0), p.get(1));
                break;
            case Protocol.USER_OFFLINE:
                ecouteur.utilisateurHorsLigne(p.getInt(0));
                break;
            case Protocol.CONV_ITEM:
                ecouteur.conversationExistante(p.getInt(0), p.getInt(1), p.get(2));
                break;
            case Protocol.CONV_OPENED:
                ecouteur.conversationOuverte(p.getInt(0), p.getInt(1), p.get(2));
                break;
            case Protocol.MSG_SENT:
                ecouteur.messageEnvoye(p.getInt(0), p.getInt(1), lireDate(p.get(2)));
                break;
            case Protocol.MSG_RECEIVE:
                ecouteur.messageRecu(p.getInt(0), p.getInt(1), p.getInt(2), p.get(3), p.get(4), lireDate(p.get(5)));
                break;
            case Protocol.HISTORY_ITEM:
                ecouteur.messageHistorique(p.getInt(0), p.getInt(1), p.getInt(2), p.get(3), p.get(4), lireDate(p.get(5)));
                break;
            case Protocol.HISTORY_END:
                ecouteur.historiqueTermine(p.getInt(0));
                break;
            case Protocol.CALL_RINGING:
                ecouteur.appelSonne(p.getInt(0));
                break;
            case Protocol.CALL_INCOMING:
                ecouteur.appelEntrant(p.getInt(0), p.getInt(1), p.get(2), p.get(3));
                break;
            case Protocol.CALL_START:
                ecouteur.appelDemarre(p.getInt(0), p.getInt(1));
                break;
            case Protocol.CALL_REFUSED:
                ecouteur.appelRefuse(p.getInt(0), p.get(1));
                break;
            case Protocol.CALL_END:
                ecouteur.appelTermine(p.getInt(0));
                break;
            case Protocol.ERROR:
                ecouteur.erreur(p.get(2));   // ERROR|commande|code|message
                break;
            default:
                System.out.println("Commande inconnue du client : " + p.getCommande());
        }
    }

    private LocalDateTime lireDate(String texte) {
        return LocalDateTime.parse(texte, Protocol.FORMAT_DATE);
    }

    private void fermer() {
        try {
            socket.close();
        } catch (IOException e) {
            System.out.println("Erreur de fermeture : " + e.getMessage());
        }
        if (!departVoulu) {
            ecouteur.connexionPerdue();
        }
    }
}
