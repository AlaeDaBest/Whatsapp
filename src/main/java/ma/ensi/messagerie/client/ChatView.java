package ma.ensi.messagerie.client;

import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;

/**
 * Fenêtre principale.
 * Pour l'instant : affiche les événements reçus. Les contacts et le chat arrivent à l'étape 3.3.
 */
public class ChatView extends VBox implements EcouteurClient {

    private ClientApp app;
    private ListView<String> evenements = new ListView<>();

    public ChatView(ClientApp app, String nom) {
        this.app = app;

        Label titre = new Label("Bonjour " + nom);
        titre.getStyleClass().add("titre");

        getStyleClass().add("chat");
        getChildren().addAll(titre, new Label("Événements reçus du serveur :"), evenements);
    }

    private void afficher(String texte) {
        evenements.getItems().add(texte);
    }

    // ---- EcouteurClient ----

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
    public void erreur(String raison) {
        afficher("Erreur : " + raison);
    }

    @Override
    public void connexionPerdue() {
        app.afficherConnexion("Connexion perdue avec le serveur");
    }
}
