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

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Fenêtre principale : la liste des contacts à gauche, la conversation à droite.
 */
public class ChatView extends BorderPane implements EcouteurClient {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private ClientApp app;
    private ClientReseau reseau;
    private String monNom;
    private Contact contactChoisi;   // null tant qu'on n'a choisi personne

    private ListView<Contact> contacts = new ListView<>();
    private Label titre = new Label("Choisissez un contact pour discuter");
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
        boutonQuitter.setOnAction(e -> app.seDeconnecter());

        VBox panneau = new VBox(nom, contacts, boutonQuitter);
        panneau.getStyleClass().add("panneau-contacts");
        return panneau;
    }

    private BorderPane creerPanneauConversation() {
        titre.getStyleClass().add("titre-conversation");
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
        panneau.setTop(titre);
        panneau.setCenter(zoneMessages);
        panneau.setBottom(new VBox(erreur, saisie));
        panneau.getStyleClass().add("panneau-conversation");
        return panneau;
    }

    /** Affiche la conversation avec ce contact. */
    private void choisir(Contact contact) {
        contactChoisi = contact;
        contact.setNonLus(0);
        if (contact.getIdConversation() == 0) {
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
        if (texte.isBlank() || contactChoisi.getIdConversation() == 0) {
            return;
        }
        reseau.envoyerMessage(contactChoisi.getIdConversation(), texte);
        ajouterMessage(contactChoisi, monNom, texte, LocalDateTime.now());
        champTexte.clear();
        erreur.setText("");
    }

    private void ajouterMessage(Contact contact, String auteur, String texte, LocalDateTime date) {
        Label message = new Label(date.format(HEURE) + "  " + auteur + " : " + texte);
        message.setWrapText(true);
        contact.getMessages().getChildren().add(message);
    }

    /** Redessine la liste et le titre après un changement. */
    private void actualiser() {
        contacts.refresh();
        if (contactChoisi != null) {
            titre.setText(contactChoisi.toString());
        }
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

    @Override
    public void conversationOuverte(int idConversation, int idUtilisateur, String nom) {
        trouverContact(idUtilisateur, nom).setIdConversation(idConversation);
    }

    @Override
    public void messageRecu(int idMessage, int idConversation, int idExpediteur, String nomExpediteur,
                            String texte, LocalDateTime date) {
        Contact contact = trouverContact(idExpediteur, nomExpediteur);
        contact.setIdConversation(idConversation);
        ajouterMessage(contact, nomExpediteur, texte, date);
        if (contact != contactChoisi) {
            contact.setNonLus(contact.getNonLus() + 1);
        }
        actualiser();
    }

    @Override
    public void erreur(String raison) {
        erreur.setText(raison);
    }

    @Override
    public void connexionPerdue() {
        app.afficherConnexion("Connexion perdue avec le serveur");
    }
}
