package ma.ensi.messagerie.client;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Application JavaFX du client.
 * Pour l'instant : une fenêtre de test qui confirme que JavaFX fonctionne.
 * Elle sera remplacée par l'écran de connexion (étape 3 du TODO).
 */
public class ClientApp extends Application {

    @Override
    public void start(Stage stage) {
        Label titre = new Label("Messagerie");
        titre.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");

        Label info = new Label("Projet prêt : JavaFX " + System.getProperty("javafx.version")
                + " / Java " + System.getProperty("java.version"));

        VBox racine = new VBox(12, titre, info);
        racine.setAlignment(Pos.CENTER);

        stage.setTitle("Messagerie");
        stage.setScene(new Scene(racine, 480, 320));
        stage.show();
    }
}
