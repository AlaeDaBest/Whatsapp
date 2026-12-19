package ma.ensi.messagerie.media;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/**
 * Joue le son reçu pendant un appel.
 */
public class HautParleur {

    private static final int TAILLE_ATTENTE = 8192;   // en octets, soit 256 ms de son au maximum

    private SourceDataLine ligne;

    public HautParleur() throws LineUnavailableException {
        ligne = AudioSystem.getSourceDataLine(Micro.FORMAT);
        ligne.open(Micro.FORMAT, TAILLE_ATTENTE);
        ligne.start();
    }

    /** Ajoute ce morceau à la suite du son en attente. */
    public void jouer(byte[] son) {
        // plus de place : on jette ce morceau, sinon la voix aurait de plus en plus de retard
        if (ligne.available() >= son.length) {
            ligne.write(son, 0, son.length);
        }
    }

    public void fermer() {
        ligne.close();
    }
}
