package ma.ensi.messagerie.client;

import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import ma.ensi.messagerie.common.Protocol;

/**
 * Écran de connexion : email, mot de passe, adresse du serveur et bouton.
 */
public class LoginView extends StackPane implements EcouteurClient {

    private ClientApp app;
    private ClientReseau reseau;   // null tant qu'on n'est pas relié au serveur

    private TextField champEmail = new TextField();
    private PasswordField champMdp = new PasswordField();
    private TextField champServeur = new TextField();
    private Label erreur = new Label();
    private Button bouton = new Button("Se connecter");
    private Hyperlink lien = new Hyperlink("Créer un compte");

    public LoginView(ClientApp app, ClientReseau reseau, String message) {
        this.app = app;
        this.reseau = reseau;

        Label titre = new Label("Messagerie");
        titre.getStyleClass().add("titre");

        erreur.setText(message);
        erreur.setWrapText(true);
        erreur.getStyleClass().add("erreur");

        bouton.getStyleClass().add("bouton-principal");
        bouton.setDefaultButton(true);   // la touche Entrée clique sur ce bouton
        bouton.setOnAction(e -> seConnecter());
        lien.setOnAction(e -> {
            app.setHote(champServeur.getText());
            app.afficherInscription(this.reseau);
        });

        champServeur.setText(app.getHote());
        champServeur.setDisable(reseau != null);   // déjà relié : on ne change plus de serveur

        VBox formulaire = new VBox(titre, new Label("Email"), champEmail,
                new Label("Mot de passe"), champMdp, new Label("Serveur"), champServeur, erreur, bouton, lien);
        formulaire.getStyleClass().add("formulaire");
        getChildren().add(formulaire);
    }

    private void seConnecter() {
        if (champEmail.getText().isBlank() || champMdp.getText().isEmpty()) {
            erreur.setText("Saisissez votre email et votre mot de passe");
            return;
        }

        erreur.setText("");
        bouton.setDisable(true);   // pas de double clic pendant l'attente
        lien.setDisable(true);

        if (reseau == null) {
            app.setHote(champServeur.getText());
            champServeur.setDisable(true);
            reseau = new ClientReseau(app.getHote(), Protocol.PORT_TCP, this);
            reseau.start();        // la suite est dans connexionOuverte()
        } else {
            envoyerIdentifiants(); // déjà relié au serveur : deuxième essai
        }
    }

    private void envoyerIdentifiants() {
        reseau.connecter(champEmail.getText().trim(), champMdp.getText());
    }

    private void afficherErreur(String texte) {
        erreur.setText(texte);
        bouton.setDisable(false);
        lien.setDisable(false);
    }

    // ---- EcouteurClient ----

    @Override
    public void connexionOuverte() {
        envoyerIdentifiants();
    }

    @Override
    public void serveurIntrouvable() {
        reseau = null;
        champServeur.setDisable(false);
        afficherErreur("Serveur introuvable à l'adresse " + app.getHote());
    }

    @Override
    public void connexionReussie(int id, String nom) {
        app.afficherChat(reseau, nom);
    }

    @Override
    public void erreur(String raison) {
        if (raison.equals(Protocol.IDENTIFIANTS_INCORRECTS)) {
            afficherErreur("Email ou mot de passe incorrect");
        } else if (raison.equals(Protocol.DEJA_CONNECTE)) {
            afficherErreur("Ce compte est déjà connecté ailleurs");
        } else {
            afficherErreur(raison);
        }
    }

    @Override
    public void connexionPerdue() {
        reseau = null;
        champServeur.setDisable(false);
        afficherErreur("Connexion perdue avec le serveur");
    }
}
