package ma.ensi.messagerie.client;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ma.ensi.messagerie.common.Protocol;

import java.time.LocalDateTime;

/**
 * Fenêtre principale : la liste des contacts à gauche, la conversation à droite.
 */
public class ChatView extends BorderPane implements EcouteurClient {

    private static final int TAILLE_HISTORIQUE = 50;   // nombre d'anciens messages à charger

    private ClientApp app;
    private ClientReseau reseau;
    private String monNom;
    private Contact contactChoisi;   // null tant qu'on n'a choisi personne
    private AppelView appelView;     // la fenêtre du dernier appel, ou null

    private ListView<Contact> contacts = new ListView<>();
    private Label titre = new Label("Choisissez un contact pour discuter");
    private Button boutonAudio = new Button("Appel audio");
    private Button boutonVideo = new Button("Appel vidéo");
    private ScrollPane zoneMessages = new ScrollPane();
    private TextField champTexte = new TextField();
    private Button boutonEnvoyer = new Button("Envoyer");
    private Label erreur = new Label();

    public ChatView(ClientApp app, ClientReseau reseau, String monNom) {
        this.app = app;
        this.reseau = reseau;
        this.monNom = monNom;

        setLeft(creerPanneauContacts());
        setCenter(creerPanneauConversation());
        reseau.demanderConversations();   // réponses dans conversationExistante()
    }

    private VBox creerPanneauContacts() {
        Label nom = new Label(monNom);
        nom.getStyleClass().add("titre");

        contacts.setPlaceholder(new Label("Personne d'autre n'est en ligne"));
        contacts.getSelectionModel().selectedItemProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau != null) {
                choisir(nouveau);
            }
        });
        contacts.setOnMouseClicked(e -> champTexte.requestFocus());
        VBox.setVgrow(contacts, Priority.ALWAYS);   // la liste prend toute la hauteur

        Button boutonQuitter = new Button("Se déconnecter");
        boutonQuitter.setOnAction(e -> {
            fermerAppel();
            app.seDeconnecter();
        });

        VBox panneau = new VBox(nom, contacts, boutonQuitter);
        panneau.getStyleClass().add("panneau-contacts");
        return panneau;
    }

    private BorderPane creerPanneauConversation() {
        titre.getStyleClass().add("titre-conversation");
        titre.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(titre, Priority.ALWAYS);   // le titre pousse les boutons à droite
        boutonAudio.setOnAction(e -> appeler(Protocol.AUDIO));
        boutonVideo.setOnAction(e -> appeler(Protocol.VIDEO));
        boutonAudio.setDisable(true);            // activés si le contact choisi est en ligne
        boutonVideo.setDisable(true);
        HBox entete = new HBox(titre, boutonAudio, boutonVideo);
        entete.getStyleClass().add("entete");

        zoneMessages.setFitToWidth(true);
        erreur.getStyleClass().add("erreur");

        boutonEnvoyer.getStyleClass().add("bouton-principal");
        boutonEnvoyer.setOnAction(e -> envoyer());
        champTexte.setPromptText("Écrire un message");
        champTexte.setOnAction(e -> envoyer());   // touche Entrée
        champTexte.setDisable(true);              // activés quand on choisit un contact
        boutonEnvoyer.setDisable(true);
        HBox.setHgrow(champTexte, Priority.ALWAYS);

        HBox saisie = new HBox(champTexte, boutonEnvoyer);
        saisie.getStyleClass().add("saisie");

        BorderPane panneau = new BorderPane();
        panneau.setTop(entete);
        panneau.setCenter(zoneMessages);
        panneau.setBottom(new VBox(erreur, saisie));
        panneau.getStyleClass().add("panneau-conversation");
        return panneau;
    }

    /** Affiche la conversation avec ce contact. */
    private void choisir(Contact contact) {
        contactChoisi = contact;
        contact.setNonLus(0);
        if (!contact.isHistoriqueCharge()) {
            reseau.ouvrirConversation(contact.getId());   // réponse dans conversationOuverte()
        }

        zoneMessages.setContent(contact.getMessages());
        zoneMessages.setVvalue(1);   // tout en bas
        champTexte.setDisable(false);
        boutonEnvoyer.setDisable(false);
        erreur.setText("");
        actualiser();
    }

    private void envoyer() {
        String texte = champTexte.getText();
        if (texte.isBlank() || !contactChoisi.isHistoriqueCharge()) {
            return;
        }
        reseau.envoyerMessage(contactChoisi.getIdConversation(), texte);
        ajouterMessage(contactChoisi, texte, LocalDateTime.now(), true);
        champTexte.clear();
        erreur.setText("");
    }

    private void ajouterMessage(Contact contact, String texte, LocalDateTime date, boolean envoye) {
        contact.getMessages().getChildren().add(new BulleMessage(texte, date, envoye));
    }

    /** Redessine la liste et le titre après un changement. */
    private void actualiser() {
        contacts.refresh();
        if (contactChoisi != null) {
            titre.setText(contactChoisi.toString());
            boutonAudio.setDisable(!contactChoisi.isEnLigne());
            boutonVideo.setDisable(!contactChoisi.isEnLigne());
        }
    }

    // ---- Appels ----

    private void appeler(String type) {
        if (appelEnCours()) {
            return;   // un seul appel à la fois
        }
        ouvrirAppel(0, contactChoisi.getNom(), type, false);   // l'id arrivera dans appelSonne()
        reseau.appeler(contactChoisi.getId(), type);
    }

    private void ouvrirAppel(int idAppel, String nom, String type, boolean entrant) {
        fermerAppel();
        appelView = new AppelView(getScene().getWindow(), reseau, idAppel, nom, type, entrant);
        appelView.show();
    }

    private void fermerAppel() {
        if (appelView != null) {
            appelView.close();
        }
    }

    private boolean appelEnCours() {
        return appelView != null && !appelView.isTermine();
    }

    /** Vrai si la fenêtre ouverte est celle de cet appel. Sinon, l'annonce du serveur ne nous concerne plus. */
    private boolean estAppelActuel(int idAppel) {
        return appelEnCours() && appelView.getIdAppel() == idAppel;
    }

    /** Renvoie le contact qui a cet id. L'ajoute à la liste s'il n'y est pas encore. */
    private Contact trouverContact(int id, String nom) {
        for (Contact c : contacts.getItems()) {
            if (c.getId() == id) {
                return c;
            }
        }
        Contact nouveau = new Contact(id, nom);
        // quand un message s'ajoute, descendre jusqu'en bas
        nouveau.getMessages().heightProperty().addListener(obs -> zoneMessages.setVvalue(1));
        contacts.getItems().add(nouveau);
        return nouveau;
    }

    /** Renvoie le contact avec qui on a cette conversation, ou null. */
    private Contact trouverParConversation(int idConversation) {
        for (Contact c : contacts.getItems()) {
            if (c.getIdConversation() == idConversation) {
                return c;
            }
        }
        return null;
    }

    // ---- EcouteurClient ----

    @Override
    public void utilisateurEnLigne(int id, String nom) {
        trouverContact(id, nom).setEnLigne(true);
        actualiser();
    }

    @Override
    public void utilisateurHorsLigne(int id) {
        // on garde le contact dans la liste, pour ne pas perdre la conversation
        for (Contact c : contacts.getItems()) {
            if (c.getId() == id) {
                c.setEnLigne(false);
            }
        }
        actualiser();
    }

    /** Ajoute à la liste une personne avec qui on a déjà parlé, même si elle est hors ligne. */
    @Override
    public void conversationExistante(int idConversation, int idUtilisateur, String nom) {
        trouverContact(idUtilisateur, nom).setIdConversation(idConversation);
        actualiser();
    }

    @Override
    public void conversationOuverte(int idConversation, int idUtilisateur, String nom) {
        trouverContact(idUtilisateur, nom).setIdConversation(idConversation);
        reseau.demanderHistorique(idConversation, TAILLE_HISTORIQUE);
    }

    @Override
    public void messageHistorique(int idMessage, int idConversation, int idExpediteur, String nomExpediteur,
                                  String texte, LocalDateTime date) {
        Contact contact = trouverParConversation(idConversation);
        if (!contact.isHistoriqueCharge()) {   // ne pas l'afficher deux fois s'il est demandé deux fois
            boolean envoye = idExpediteur != contact.getId();   // pas écrit par le contact, donc par moi
            ajouterMessage(contact, texte, date, envoye);
            contact.setDernierId(idMessage);
        }
    }

    @Override
    public void historiqueTermine(int idConversation) {
        trouverParConversation(idConversation).setHistoriqueCharge(true);
    }

    @Override
    public void messageRecu(int idMessage, int idConversation, int idExpediteur, String nomExpediteur,
                            String texte, LocalDateTime date) {
        Contact contact = trouverContact(idExpediteur, nomExpediteur);
        contact.setIdConversation(idConversation);
        // sinon, il est déjà dans l'historique affiché, ou il y sera quand on ouvrira la conversation
        if (contact.isHistoriqueCharge() && idMessage > contact.getDernierId()) {
            ajouterMessage(contact, texte, date, false);
        }
        if (contact != contactChoisi) {
            contact.setNonLus(contact.getNonLus() + 1);
        }
        actualiser();
    }

    @Override
    public void appelSonne(int idAppel) {
        if (estAppelActuel(0)) {
            appelView.sonner(idAppel);
        }
    }

    @Override
    public void appelEntrant(int idAppel, int idAppelant, String nomAppelant, String type) {
        ouvrirAppel(idAppel, nomAppelant, type, true);
    }

    @Override
    public void appelDemarre(int idAppel, int portUdp) {
        if (estAppelActuel(idAppel)) {
            appelView.demarrer(portUdp);
        }
    }

    @Override
    public void appelRefuse(int idAppel, String raison) {
        if (estAppelActuel(idAppel)) {
            appelView.refuser(raison);
        }
    }

    @Override
    public void appelTermine(int idAppel) {
        if (estAppelActuel(idAppel)) {
            appelView.terminer("Appel terminé");
        }
    }

    @Override
    public void erreur(String raison) {
        if (estAppelActuel(0)) {
            appelView.terminer(raison);   // le serveur n'a pas pu lancer l'appel
        } else {
            erreur.setText(raison);
        }
    }

    @Override
    public void connexionPerdue() {
        fermerAppel();
        app.afficherConnexion("Connexion perdue avec le serveur");
    }
}
