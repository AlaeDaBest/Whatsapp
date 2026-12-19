package ma.ensi.messagerie.media;

import org.opencv.core.Mat;

/**
 * Ce qui fournit des images : la vraie webcam, ou une image de test si elle est indisponible.
 */
public interface SourceVideo {

    int LARGEUR = 320;
    int HAUTEUR = 240;

    /** Renvoie l'image suivante, ou null s'il n'y en a plus. Mat : une image dans OpenCV. */
    Mat lire();

    void fermer();
}
