package ma.ensi.messagerie.media;

import org.opencv.core.Mat;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

import java.io.IOException;

/**
 * Les images de la webcam du PC.
 */
public class Webcam implements SourceVideo {

    private VideoCapture capture;
    private Mat image = new Mat();

    /** Lève IOException si la webcam est absente ou déjà utilisée par un autre programme. */
    public Webcam() throws IOException {
        // 0 : la première webcam ; CAP_DSHOW : DirectShow, qui s'ouvre plus vite sous Windows
        capture = new VideoCapture(0, Videoio.CAP_DSHOW);
        capture.set(Videoio.CAP_PROP_FRAME_WIDTH, LARGEUR);
        capture.set(Videoio.CAP_PROP_FRAME_HEIGHT, HAUTEUR);

        // une webcam déjà utilisée peut s'ouvrir, mais sans donner d'image : on essaie d'en lire une
        if (!capture.isOpened() || lire() == null) {
            fermer();
            throw new IOException("Webcam absente ou déjà utilisée");
        }
    }

    @Override
    public Mat lire() {
        if (!capture.read(image)) {
            return null;
        }
        // certaines webcams ignorent la taille demandée
        Imgproc.resize(image, image, new Size(LARGEUR, HAUTEUR));
        return image;
    }

    @Override
    public void fermer() {
        capture.release();   // la webcam est libre pour un autre programme
    }
}
