package ma.ensi.messagerie.media;

import ma.ensi.messagerie.common.PaquetMedia;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.util.Arrays;

/**
 * Thread qui enregistre le micro et envoie le son par petits morceaux.
 */
public class Micro extends Thread {

    // 16 000 mesures par seconde, 16 bits par mesure, mono : suffisant pour la voix
    public static final AudioFormat FORMAT = new AudioFormat(16000, 16, 1, true, false);
    private static final int TAILLE_MORCEAU = 1024;   // en octets, soit 32 ms de son

    private FluxMedia flux;
    private volatile boolean actif = true;   // volatile : modifié par un autre thread

    public Micro(FluxMedia flux) {
        this.flux = flux;
        setDaemon(true);
    }

    @Override
    public void run() {
        try (TargetDataLine ligne = AudioSystem.getTargetDataLine(FORMAT)) {
            ligne.open(FORMAT);
            ligne.start();

            byte[] morceau = new byte[TAILLE_MORCEAU];
            while (actif) {
                int nbLus = ligne.read(morceau, 0, morceau.length);   // bloque pendant 32 ms
                if (nbLus <= 0) {
                    flux.signaler("Le micro s'est arrêté");
                    return;
                }
                flux.envoyer(PaquetMedia.AUDIO, Arrays.copyOf(morceau, nbLus));
            }
        } catch (LineUnavailableException | IllegalArgumentException e) {
            flux.signaler("Micro indisponible : l'autre ne vous entend pas");
        }
    }

    /** Le thread s'arrête après le morceau en cours, et le micro est libéré. */
    public void arreter() {
        actif = false;
    }
}
