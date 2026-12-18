package ma.ensi.messagerie.client;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Un message dans la conversation : à droite si on l'a envoyé, à gauche si on l'a reçu.
 */
public class BulleMessage extends HBox {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter JOUR_ET_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public BulleMessage(String texte, LocalDateTime date, boolean envoye) {
        Label labelTexte = new Label(texte);
        labelTexte.setWrapText(true);
        labelTexte.setMinHeight(Region.USE_PREF_SIZE);   // ne pas couper les longs messages
        labelTexte.getStyleClass().add("texte-message");

        Label labelHeure = new Label(formater(date));
        labelHeure.getStyleClass().add("heure");

        VBox bulle = new VBox(labelTexte, labelHeure);
        bulle.maxWidthProperty().bind(widthProperty().multiply(0.7));   // 70 % de la largeur au maximum

        if (envoye) {
            setAlignment(Pos.CENTER_RIGHT);
            bulle.getStyleClass().addAll("bulle", "bulle-envoyee");
        } else {
            setAlignment(Pos.CENTER_LEFT);
            bulle.getStyleClass().addAll("bulle", "bulle-recue");
        }
        getChildren().add(bulle);
    }

    /** L'heure seule pour un message d'aujourd'hui, sinon la date et l'heure. */
    private String formater(LocalDateTime date) {
        if (date.toLocalDate().equals(LocalDate.now())) {
            return date.format(HEURE);
        }
        return date.format(JOUR_ET_HEURE);
    }
}
