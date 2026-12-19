package ma.ensi.messagerie.media;

import nu.pattern.OpenCV;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.core.MatOfInt;
import org.opencv.imgcodecs.Imgcodecs;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Thread qui lit les images de la webcam, les compresse en JPEG et les envoie.
 */
public class Camera extends Thread {

    private static final int PAUSE = 66;             // en millisecondes, soit 15 images par seconde au maximum
    private static final int QUALITE_JPEG = 50;      // sur 100
    private static final int TAILLE_MAX = 60000;     // en octets : une image doit tenir dans un paquet UDP

    private static boolean openCvCharge = false;

    private FluxMedia flux;
    private volatile boolean actif = true;   // volatile : modifié par un autre thread

    public Camera(FluxMedia flux) {
        this.flux = flux;
        setDaemon(true);
    }

    @Override
    public void run() {
        SourceVideo source = null;
        try {
            chargerOpenCV();
            source = ouvrirSource();
            while (actif) {
                Mat image = source.lire();
                if (image == null) {
                    flux.signaler("La webcam s'est arrêtée");
                    return;
                }
                byte[] jpeg = compresser(image);
                if (jpeg.length <= TAILLE_MAX) {
                    flux.envoyerImage(jpeg);
                }
                Thread.sleep(PAUSE);
            }
        } catch (IOException | InterruptedException | RuntimeException | LinkageError e) {
            // LinkageError : la bibliothèque d'OpenCV n'a pas pu être chargée
            flux.signaler("Vidéo indisponible : " + e.getMessage());
        } finally {
            if (source != null) {
                source.fermer();
            }
        }
    }

    /** OpenCV est écrit en C++ : il faut charger sa bibliothèque, une seule fois par programme. */
    private static synchronized void chargerOpenCV() throws IOException {
        if (openCvCharge) {
            return;
        }
        // loadLocally() efface les fichiers temporaires des autres clients qui chargent OpenCV sur ce PC.
        // lock() : un verrou entre programmes, chacun charge à son tour (synchronized ne suffit pas)
        Path verrou = Path.of(System.getProperty("java.io.tmpdir"), "messagerie-opencv.lock");
        try (FileChannel fichier = FileChannel.open(verrou, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            fichier.lock();   // libéré quand le fichier se ferme
            OpenCV.loadLocally();
            openCvCharge = true;
        }
    }

    /** La webcam si possible, sinon l'image de test. */
    private SourceVideo ouvrirSource() {
        try {
            return new Webcam();
        } catch (IOException e) {
            flux.signaler("Webcam indisponible : image de test envoyée");
            return new VideoDeTest();
        }
    }

    /** Une image de 320 x 240 fait 230 Ko : en JPEG, elle n'en fait plus qu'une dizaine. */
    private byte[] compresser(Mat image) {
        MatOfByte resultat = new MatOfByte();
        MatOfInt options = new MatOfInt(Imgcodecs.IMWRITE_JPEG_QUALITY, QUALITE_JPEG);
        Imgcodecs.imencode(".jpg", image, resultat, options);
        return resultat.toArray();
    }

    /** Le thread s'arrête après l'image en cours, et la webcam est libérée. */
    public void arreter() {
        actif = false;
    }
}
