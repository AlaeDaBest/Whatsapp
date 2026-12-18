# Messagerie — mini-projet POO Java (ENSi-Tanger)

Application de messagerie instantanée avec appels audio et vidéo (simulation de WhatsApp) :
client JavaFX, serveur multithread, sockets TCP/UDP, base MySQL.

## Prérequis

- JDK 21
- MySQL (WAMP) sur le port **3308**
- Maven (inclus dans IntelliJ IDEA)

## Configuration

Copier `db.properties.example` en `db.properties` (à la racine du projet) et l'adapter si besoin.
Ce fichier n'est pas envoyé sur GitHub.

Créer la base : dans phpMyAdmin (serveur **MySQL**, port 3308), onglet *Importer*, choisir `sql/schema.sql`.
Le script crée les tables et trois comptes de test (mot de passe `1234`).

## Lancer

| Quoi | Commande |
|---|---|
| Serveur | `mvn compile exec:java` |
| Client | `mvn javafx:run` |
| Construire le jar | `mvn package` → `target/messagerie.jar` |
| Client depuis le jar | `java -jar target/messagerie.jar` |
| Serveur depuis le jar | `java -cp target/messagerie.jar ma.ensi.messagerie.serveur.ServeurMain` |

Dans IntelliJ : ouvrir le dossier `messagerie` (projet Maven), puis lancer `ServeurMain` ou `Launcher`.

## Structure

```
src/main/java/ma/ensi/messagerie/
├── client/    interface JavaFX et connexion au serveur
├── common/    protocole et paquets partagés client / serveur
├── dao/       accès à la base de données (JDBC)
├── media/     audio / vidéo (UDP)
├── model/     classes métier (diagramme de classes)
└── serveur/   serveur multithread
```

## Suivi

Les étapes du projet et leur état sont dans [TODO.md](TODO.md).
