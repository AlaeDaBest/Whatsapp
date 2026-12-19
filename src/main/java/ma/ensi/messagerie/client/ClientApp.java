package ma.ensi.messagerie.client;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Application JavaFX du client : une seule fenêtre, dans laquelle on change d'écran.
 */
public class ClientApp extends Application {

    private Scene scene;
    private ClientReseau reseau;   // null tant que l'utilisateur n'est pas connecté
    private String hote = "localhost";   // l'adresse du serveur ; localhost : sur ce PC

    @Override
    public void start(Stage stage) {
        scene = new Scene(new LoginView(this, null, ""), 900, 600);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());

        stage.setTitle("Messagerie");
        stage.setScene(scene);
        stage.show();
    }

    /** Appelée par JavaFX quand on ferme la fenêtre. */
    @Override
    public void stop() {
        if (reseau != null) {
            reseau.seDeconnecter();
        }
    }

    /** Bouton « Se déconnecter » : quitte le serveur et revient à l'écran de connexion. */
    public void seDeconnecter() {
        reseau.seDeconnecter();
        afficherConnexion("");
    }

    /** Affiche l'écran de connexion, avec un message éventuel. */
    public void afficherConnexion(String message) {
        reseau = null;
        scene.setRoot(new LoginView(this, null, message));
    }

    /** Lien « Créer un compte ». reseau : la connexion déjà ouverte par l'écran précédent, ou null. */
    public void afficherInscription(ClientReseau reseau) {
        InscriptionView inscription = new InscriptionView(this, reseau);
        if (reseau != null) {
            reseau.setEcouteur(inscription);
        }
        scene.setRoot(inscription);
    }

    /** Lien « J'ai déjà un compte » : revient à l'écran de connexion. */
    public void quitterInscription(ClientReseau reseau) {
        LoginView login = new LoginView(this, reseau, "");
        if (reseau != null) {
            reseau.setEcouteur(login);
        }
        scene.setRoot(login);
    }

    public String getHote() {
        return hote;
    }

    /** Retient l'adresse saisie dans l'écran de connexion. Si elle est vide : ce PC. */
    public void setHote(String hote) {
        this.hote = hote.isBlank() ? "localhost" : hote.trim();
    }

    /** Affiche la fenêtre principale, qui devient l'écouteur du réseau. */
    public void afficherChat(ClientReseau reseau, String nom) {
        this.reseau = reseau;
        ChatView chat = new ChatView(this, reseau, nom);
        reseau.setEcouteur(chat);
        scene.setRoot(chat);
    }
}
