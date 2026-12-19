package ma.ensi.messagerie.serveur;

import ma.ensi.messagerie.common.PaquetMedia;
import ma.ensi.messagerie.model.Appel;
import ma.ensi.messagerie.model.Utilisateur;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketAddress;
import java.util.HashMap;
import java.util.Map;

/**
 * Transmet le son et l'image des appels : chaque paquet reçu est renvoyé aux autres participants.
 * Un seul thread suffit pour tous les appels, car UDP n'a pas de connexion.
 */
public class RelaisUDP extends Thread {

    private int port;

    // les appels en cours : id de l'appel -> (id de chaque participant -> son adresse UDP)
    // l'adresse est null tant que le participant n'a rien envoyé
    private Map<Integer, Map<Integer, SocketAddress>> appels = new HashMap<>();

    public RelaisUDP(int port) {
        this.port = port;
        setDaemon(true);   // ce thread n'empêche pas le serveur de s'arrêter
    }

    /** Un appel commence : on accepte les paquets de ses participants. */
    public synchronized void ouvrir(Appel appel) {
        Map<Integer, SocketAddress> adresses = new HashMap<>();
        for (Utilisateur participant : appel.getConversation().getParticipants()) {
            adresses.put(participant.getId(), null);
        }
        appels.put(appel.getId(), adresses);
    }

    /** L'appel est fini : ses paquets seront ignorés. */
    public synchronized void fermer(Appel appel) {
        appels.remove(appel.getId());
    }

    @Override
    public void run() {
        try (DatagramSocket socket = new DatagramSocket(port)) {
            System.out.println("Relais UDP démarré sur le port " + port);
            byte[] buffer = new byte[PaquetMedia.TAILLE_MAX];

            while (true) {
                DatagramPacket recu = new DatagramPacket(buffer, buffer.length);
                socket.receive(recu);   // bloque jusqu'à l'arrivée d'un paquet
                relayer(socket, recu);
            }
        } catch (IOException e) {
            System.out.println("Erreur du relais UDP : " + e.getMessage());
        }
    }

    /** Envoie le paquet tel quel aux autres participants de l'appel. */
    private synchronized void relayer(DatagramSocket socket, DatagramPacket recu) {
        PaquetMedia paquet = PaquetMedia.lire(recu.getData(), recu.getLength());
        if (paquet == null) {
            return;
        }
        Map<Integer, SocketAddress> adresses = appels.get(paquet.getIdAppel());
        if (adresses == null || !adresses.containsKey(paquet.getIdUtilisateur())) {
            return;   // pas d'appel en cours, ou il n'en fait pas partie
        }

        adresses.put(paquet.getIdUtilisateur(), recu.getSocketAddress());   // c'est là qu'il faut lui répondre
        if (paquet.getType() == PaquetMedia.HELLO) {
            return;   // il servait seulement à donner l'adresse
        }

        for (int idParticipant : adresses.keySet()) {
            SocketAddress adresse = adresses.get(idParticipant);
            if (idParticipant != paquet.getIdUtilisateur() && adresse != null) {
                envoyer(socket, recu, adresse);
            }
        }
    }

    private void envoyer(DatagramSocket socket, DatagramPacket recu, SocketAddress adresse) {
        try {
            socket.send(new DatagramPacket(recu.getData(), recu.getLength(), adresse));
        } catch (IOException e) {
            // un paquet perdu n'est pas grave : le suivant arrive tout de suite après
            System.out.println("Paquet UDP non transmis : " + e.getMessage());
        }
    }
}
