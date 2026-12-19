package ma.ensi.messagerie.media;

import ma.ensi.messagerie.common.PaquetMedia;

import javax.sound.sampled.LineUnavailableException;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.function.Consumer;

/**
 * Le son d'un appel, côté client : envoie ce que dit le micro et joue ce que dit l'autre.
 * Ce thread reçoit les paquets UDP. Le micro a son propre thread.
 */
public class FluxMedia extends Thread {

    private String hote;
    private int port;
    private int idAppel;
    private int idUtilisateur;            // nous
    private Consumer<String> probleme;    // à appeler si le micro ou le son ne marche pas

    // volatile : modifiés par un thread et lus par un autre
    private volatile DatagramSocket socket;
    private volatile boolean actif = true;

    private InetAddress adresse;          // celle du serveur
    private int numero = 0;               // numéro du prochain paquet envoyé
    private int dernierAudio = -1;        // numéro du dernier son joué
    private HautParleur hautParleur;      // null s'il est indisponible

    public FluxMedia(String hote, int port, int idAppel, int idUtilisateur, Consumer<String> probleme) {
        this.hote = hote;
        this.port = port;
        this.idAppel = idAppel;
        this.idUtilisateur = idUtilisateur;
        this.probleme = probleme;
        setDaemon(true);   // ce thread n'empêche pas l'application de se fermer
    }

    @Override
    public void run() {
        Micro micro = new Micro(this);
        try (DatagramSocket s = new DatagramSocket()) {   // sans numéro : un port libre au hasard
            socket = s;
            adresse = InetAddress.getByName(hote);
            envoyer(PaquetMedia.HELLO, new byte[0]);      // le serveur apprend où nous joindre
            ouvrirHautParleur();
            micro.start();
            recevoir();
        } catch (IOException e) {
            signaler("Problème de réseau : " + e.getMessage());
        } finally {
            micro.arreter();
            if (hautParleur != null) {
                hautParleur.fermer();
            }
        }
    }

    private void ouvrirHautParleur() {
        try {
            hautParleur = new HautParleur();
        } catch (LineUnavailableException | IllegalArgumentException e) {
            signaler("Haut-parleur indisponible");
        }
    }

    private void recevoir() throws IOException {
        byte[] buffer = new byte[PaquetMedia.TAILLE_MAX];
        while (actif) {
            DatagramPacket recu = new DatagramPacket(buffer, buffer.length);
            socket.receive(recu);   // bloque jusqu'à l'arrivée d'un paquet
            PaquetMedia paquet = PaquetMedia.lire(recu.getData(), recu.getLength());
            if (paquet != null && paquet.getType() == PaquetMedia.AUDIO) {
                jouer(paquet);
            }
        }
    }

    private void jouer(PaquetMedia paquet) {
        if (hautParleur == null || paquet.getNumero() <= dernierAudio) {
            return;   // un paquet en retard : on a déjà joué la suite
        }
        dernierAudio = paquet.getNumero();
        hautParleur.jouer(paquet.getDonnees());
    }

    /** Envoie un paquet au serveur. synchronized : le micro a son propre thread. */
    public synchronized void envoyer(byte type, byte[] donnees) {
        byte[] octets = new PaquetMedia(type, idAppel, idUtilisateur, numero, donnees).toOctets();
        numero++;
        try {
            socket.send(new DatagramPacket(octets, octets.length, adresse, port));
        } catch (IOException e) {
            // un paquet perdu n'est pas grave : le suivant arrive tout de suite après
        }
    }

    /** Prévient la fenêtre d'appel d'un problème. Après arreter(), les erreurs sont normales : on n'affiche rien. */
    public void signaler(String message) {
        if (actif) {
            probleme.accept(message);
        }
    }

    /** Fin de l'appel. Fermer le socket débloque receive(). */
    public void arreter() {
        actif = false;
        if (socket != null) {
            socket.close();
        }
    }
}
