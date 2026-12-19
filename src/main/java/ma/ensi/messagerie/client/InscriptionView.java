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
 * Écran d'inscription : crée un compte, puis connecte directement l'utilisateur.
 */
public class InscriptionView extends StackPane implements EcouteurClient {

    private ClientApp app;
    private ClientReseau reseau;   // null tant qu'on n'est pas relié au serveur

    private TextField champNom = new TextField();
    private TextField champEmail = new TextField();
    private PasswordField champMdp = new PasswordField();
    private PasswordField champConfirmation = new PasswordField();
    private Label erreur = new Label();
    private Button bouton = new Button("Créer mon compte");
    private Hyperlink lien = new Hyperlink("J'ai déjà un compte");
    private VBox formulaire;

    public InscriptionView(ClientApp app, ClientReseau reseau) {
        this.app = app;
        this.reseau = reseau;

        Label titre = new Label("Créer un compte");
        titre.getStyleClass().add("titre");

        erreur.setWrapText(true);
        erreur.getStyleClass().add("erreur");

        bouton.getStyleClass().add("bouton-principal");
        bouton.setDefaultButton(true);   // la touche Entrée clique sur ce bouton
        bouton.setOnAction(e -> sInscrire());
        lien.setOnAction(e -> app.quitterInscription(this.reseau));

        formulaire = new VBox(titre, new Label("Nom"), champNom, new Label("Email"), champEmail,
                new Label("Mot de passe (4 caractères au minimum)"), champMdp,
                new Label("Confirmer le mot de passe"), champConfirmation, erreur, bouton, lien);
        formulaire.getStyleClass().add("formulaire");
        getChildren().add(formulaire);
    }

    private void sInscrire() {
        if (champNom.getText().isBlank() || champEmail.getText().isBlank() || champMdp.getText().isEmpty()) {
            erreur.setText("Remplissez tous les champs");
            return;
        }
        if (!champMdp.getText().equals(champConfirmation.getText())) {
            erreur.setText("Les deux mots de passe sont différents");
            return;
        }

        erreur.setText("");
        formulaire.setDisable(true);   // on ne change rien pendant l'attente

        if (reseau == null) {
            reseau = new ClientReseau("localhost", Protocol.PORT_TCP, this);
            reseau.start();            // la suite est dans connexionOuverte()
        } else {
            envoyerInscription();      // déjà relié au serveur
        }
    }

    private void envoyerInscription() {
        reseau.inscrire(champNom.getText().trim(), champEmail.getText().trim(), champMdp.getText());
    }

    private void afficherErreur(String texte) {
        erreur.setText(texte);
        formulaire.setDisable(false);
    }

    // ---- EcouteurClient ----

    @Override
    public void connexionOuverte() {
        envoyerInscription();
    }

    @Override
    public void serveurIntrouvable() {
        reseau = null;
        afficherErreur("Serveur introuvable. Vérifiez qu'il est démarré, puis réessayez.");
    }

    /** Le compte existe : on se connecte avec, comme depuis l'écran de connexion. */
    @Override
    public void inscriptionReussie(int id) {
        reseau.connecter(champEmail.getText().trim(), champMdp.getText());
    }

    @Override
    public void connexionReussie(int id, String nom) {
        app.afficherChat(reseau, nom);
    }

    @Override
    public void erreur(String raison) {
        if (raison.equals(Protocol.EMAIL_EXISTE)) {
            afficherErreur("Cet email est déjà utilisé");
        } else if (raison.equals(Protocol.CHAMPS_INVALIDES)) {
            afficherErreur("Vérifiez le nom, l'email et la longueur du mot de passe");
        } else {
            afficherErreur(raison);
        }
    }

    @Override
    public void connexionPerdue() {
        reseau = null;
        afficherErreur("Connexion perdue avec le serveur");
    }
}
