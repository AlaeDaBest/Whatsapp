package ma.ensi.messagerie.client;

import javafx.application.Application;

/**
 * Point d'entrée du jar exécutable (java -jar messagerie.jar).
 * <p>
 * Cette classe ne doit PAS hériter de {@link Application} : sinon un jar
 * contenant JavaFX refuse de démarrer ("JavaFX runtime components are missing").
 */
public class Launcher {

    public static void main(String[] args) {
        Application.launch(ClientApp.class, args);
    }
}
