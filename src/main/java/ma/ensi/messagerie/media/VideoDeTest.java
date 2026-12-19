package ma.ensi.messagerie.media;

import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.imgproc.Imgproc;

/**
 * Remplace la webcam quand elle est indisponible : une balle qui traverse l'image.
 * Utile pour tester avec deux clients sur le même PC.
 */
public class VideoDeTest implements SourceVideo {

    // OpenCV range les couleurs dans l'ordre bleu, vert, rouge
    private static final Scalar ROSE = new Scalar(91, 24, 194);
    private static final Scalar BLANC = new Scalar(255, 255, 255);

    private Mat image = new Mat(HAUTEUR, LARGEUR, CvType.CV_8UC3);   // 3 octets par pixel
    private int x = 0;   // position de la balle

    @Override
    public Mat lire() {
        x = (x + 8) % LARGEUR;
        image.setTo(ROSE);
        Imgproc.circle(image, new Point(x, HAUTEUR / 2), 25, BLANC, -1);   // -1 : rempli
        Imgproc.putText(image, "Image de test", new Point(60, 200), Imgproc.FONT_HERSHEY_SIMPLEX, 0.9, BLANC, 2);
        return image;
    }

    @Override
    public void fermer() {
        image.release();
    }
}
