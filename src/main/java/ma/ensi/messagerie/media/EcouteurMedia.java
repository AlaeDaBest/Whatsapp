package ma.ensi.messagerie.media;

/**
 * Ce que FluxMedia annonce à la fenêtre d'appel (patron Observer, comme EcouteurClient).
 * Attention : ces méthodes ne sont PAS appelées par le thread JavaFX.
 */
public interface EcouteurMedia {

    /** Une image de cet utilisateur vient d'arriver. */
    void imageRecue(int idUtilisateur, byte[] jpeg);

    /** Notre propre image, pour se voir pendant l'appel. */
    void imageEnvoyee(byte[] jpeg);

    /** Le micro, le haut-parleur, la webcam ou le réseau ne marche pas. */
    void problemeMedia(String message);
}
