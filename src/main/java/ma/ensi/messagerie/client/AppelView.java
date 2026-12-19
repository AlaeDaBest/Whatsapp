package ma.ensi.messagerie.client;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;
import ma.ensi.messagerie.common.Protocol;
import ma.ensi.messagerie.media.EcouteurMedia;
import ma.ensi.messagerie.media.FluxMedia;

import java.io.ByteArrayInputStream;

/**
 * Fenêtre d'un appel. Elle change selon l'état : ça sonne, en cours, terminé.
 */
public class AppelView extends Stage implements EcouteurMedia {

    private ClientReseau reseau;
    private int idAppel;        // 0 tant que le serveur n'a pas répondu à notre demande
    private String nom;         // l'autre personne
    private boolean entrant;    // true si c'est l'autre qui appelle
    private boolean video;      // false pour un appel audio
    private boolean enCours = false;
    private boolean termine = false;
    private FluxMedia flux;     // le son et l'image, null tant que l'appel n'a pas commencé

    private Label etat = new Label();
    private Label probleme = new Label();   // par exemple : micro indisponible
    private ImageView imageAutre = new ImageView();
    private ImageView imageMoi = new ImageView();
    private StackPane zoneVideo = new StackPane(imageAutre, imageMoi);   // la deuxième est par-dessus
    private HBox boutons = new HBox();
    private int secondes = 0;
    private Timeline chrono = new Timeline(new KeyFrame(Duration.seconds(1), e -> avancerChrono()));

    public AppelView(Window proprietaire, ClientReseau reseau, int idAppel, String nom, String type, boolean entrant) {
        this.reseau = reseau;
        this.idAppel = idAppel;
        this.nom = nom;
        this.entrant = entrant;
        this.video = type.equals(Protocol.VIDEO);

        imageAutre.setFitWidth(480);
        imageAutre.setPreserveRatio(true);
        imageMoi.setFitWidth(120);
        imageMoi.setPreserveRatio(true);
        StackPane.setAlignment(imageMoi, Pos.BOTTOM_RIGHT);
        zoneVideo.getStyleClass().add("zone-video");
        montrerVideo(false);

        Label titre = new Label(nom);
        titre.getStyleClass().add("titre");
        boutons.getStyleClass().add("boutons");
        probleme.getStyleClass().add("erreur");
        VBox contenu = new VBox(titre, etat, zoneVideo, probleme, boutons);
        contenu.getStyleClass().add("fenetre-appel");

        String genre = video ? "Appel vidéo" : "Appel audio";
        if (entrant) {
            etat.setText(genre + " entrant");
            afficherChoix();
        } else {
            etat.setText(genre + " : connexion…");
            afficherBouton("Annuler");
            boutons.setDisable(true);   // sans idAppel, on ne peut pas encore annuler
        }

        Scene scene = new Scene(contenu);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        setScene(scene);
        setTitle(genre);
        setResizable(false);
        initOwner(proprietaire);   // se ferme avec la fenêtre principale

        chrono.setCycleCount(Animation.INDEFINITE);
        setOnHidden(e -> arreterFlux());
        setOnCloseRequest(e -> {   // la croix de la fenêtre
            e.consume();
            quitter();
        });
    }

    // ---- Les annonces du serveur, transmises par ChatView ----

    /** Ça sonne chez l'autre. */
    public void sonner(int idAppel) {
        this.idAppel = idAppel;
        etat.setText("Ça sonne…");
        boutons.setDisable(false);
    }

    /** L'appel est accepté : le son et l'image passent par ce port UDP du serveur. */
    public void demarrer(int portUdp) {
        enCours = true;
        etat.setText("00:00");
        chrono.play();
        flux = new FluxMedia(reseau.getHote(), portUdp, idAppel, reseau.getIdUtilisateur(), video, this);
        flux.start();
        boutons.setDisable(false);
        afficherBouton("Raccrocher");
        montrerVideo(video);
        sizeToScene();   // adapte la fenêtre à son nouveau contenu
    }

    /** L'appel n'a pas lieu. */
    public void refuser(String raison) {
        if (raison.equals(Protocol.REFUSE)) {
            terminer("Appel refusé");
        } else if (raison.equals(Protocol.OCCUPE)) {
            terminer(nom + " est déjà en appel");
        } else if (raison.equals(Protocol.HORS_LIGNE)) {
            terminer(nom + " est hors ligne");
        } else {
            terminer("Pas de réponse");
        }
    }

    /** L'appel est fini : la fenêtre reste ouverte pour qu'on lise le message. */
    public void terminer(String message) {
        termine = true;
        arreterFlux();
        probleme.setText("");
        montrerVideo(false);
        etat.setText(message);
        boutons.setDisable(false);
        afficherBouton("Fermer");
        sizeToScene();
    }

    // ---- EcouteurMedia : appelées par d'autres threads, d'où runLater() ----

    @Override
    public void imageRecue(int idUtilisateur, byte[] jpeg) {
        Image image = new Image(new ByteArrayInputStream(jpeg));
        Platform.runLater(() -> imageAutre.setImage(image));
    }

    @Override
    public void imageEnvoyee(byte[] jpeg) {
        Image image = new Image(new ByteArrayInputStream(jpeg));
        Platform.runLater(() -> imageMoi.setImage(image));
    }

    @Override
    public void problemeMedia(String message) {
        Platform.runLater(() -> probleme.setText(message));
    }

    // ---- Les actions de l'utilisateur ----

    private void accepter() {
        boutons.setDisable(true);   // la suite est dans demarrer()
        reseau.accepterAppel(idAppel);
    }

    /** Refuser, annuler, raccrocher ou simplement fermer, selon l'état de l'appel. */
    private void quitter() {
        if (!termine) {
            if (idAppel == 0) {
                return;   // le serveur n'a pas encore répondu
            }
            termine = true;
            if (entrant && !enCours) {
                reseau.refuserAppel(idAppel);
            } else {
                reseau.raccrocher(idAppel);
            }
        }
        close();
    }

    private void afficherChoix() {
        Button accepter = new Button("Accepter");
        accepter.getStyleClass().add("bouton-principal");
        accepter.setOnAction(e -> accepter());
        Button refuser = new Button("Refuser");
        refuser.setOnAction(e -> quitter());
        boutons.getChildren().setAll(accepter, refuser);
    }

    private void afficherBouton(String texte) {
        Button bouton = new Button(texte);
        bouton.setOnAction(e -> quitter());
        boutons.getChildren().setAll(bouton);
    }

    /** managed = false : la zone cachée ne prend pas de place. */
    private void montrerVideo(boolean visible) {
        zoneVideo.setVisible(visible);
        zoneVideo.setManaged(visible);
    }

    private void arreterFlux() {
        chrono.stop();
        if (flux != null) {
            flux.arreter();
        }
    }

    private void avancerChrono() {
        secondes++;
        etat.setText(String.format("%02d:%02d", secondes / 60, secondes % 60));
    }

    public int getIdAppel() {
        return idAppel;
    }

    public boolean isTermine() {
        return termine;
    }
}
