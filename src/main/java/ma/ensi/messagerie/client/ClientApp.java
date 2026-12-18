package ma.ensi.messagerie.client;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import ma.ensi.messagerie.common.Protocol;

import java.io.IOException;
import java.time.LocalDateTime;

/**
 * Application JavaFX du client.
 * Pour l'instant : une fenêtre de test qui se connecte en tant qu'Alae et affiche ce que le serveur envoie.
 * Elle sera remplacée par l'écran de connexion (étape 3.2 du TODO).
 */
public class ClientApp extends Application implements EcouteurClient {

    private ClientReseau reseau;
    private ListView<String> evenements = new ListView<>();

    @Override
    public void start(Stage stage) {
        VBox racine = new VBox(12, new Label("Événements reçus du serveur :"), evenements);
        racine.setStyle("-fx-padding: 16px; -fx-font-size: 14px;");

        stage.setTitle("Messagerie");
        stage.setScene(new Scene(racine, 560, 360));
        stage.show();

        try {
            reseau = new ClientReseau("localhost", Protocol.PORT_TCP, this);
            reseau.start();
            reseau.connecter("alae@mail.com", "1234");
        } catch (IOException e) {
            afficher("Serveur introuvable : lancez d'abord ServeurMain");
        }
    }

    /** Appelée par JavaFX quand on ferme la fenêtre. */
    @Override
    public void stop() {
        if (reseau != null) {
            reseau.seDeconnecter();
        }
    }

    private void afficher(String texte) {
        evenements.getItems().add(texte);
    }

    // ---- EcouteurClient ----

    @Override
    public void connexionReussie(int id, String nom) {
        afficher("Connexion réussie : " + nom);
    }

    @Override
    public void erreur(String raison) {
        afficher("Erreur : " + raison);
    }

    @Override
    public void utilisateurEnLigne(int id, String nom) {
        afficher(nom + " est en ligne");
    }

    @Override
    public void utilisateurHorsLigne(int id) {
        afficher("L'utilisateur " + id + " est hors ligne");
    }

    @Override
    public void messageRecu(int idMessage, int idConversation, int idExpediteur, String nomExpediteur,
                            String texte, LocalDateTime date) {
        afficher(nomExpediteur + " : " + texte);
    }

    @Override
    public void connexionPerdue() {
        afficher("Connexion perdue avec le serveur");
    }
}
