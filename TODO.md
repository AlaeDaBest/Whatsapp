# TODO — Projet Messagerie (simulation de WhatsApp)

**États :** `TODO` (à faire) · `IN PROGRESS` (en cours) · `DONE` (fini)

> Pour mettre à jour : change le mot dans la colonne **État**, puis fais un commit
> (`git commit -am "maj TODO"`).

## Avancement

| Phase | État |
|---|---|
| 0. Mise en place | DONE |
| 1. Conception (UML + protocole) | IN PROGRESS |
| 2. Socle réseau (console) | DONE |
| 3. Interface JavaFX | DONE |
| 4. Base de données | DONE |
| 5. Appels audio / vidéo 1-1 → **Livrable V1** | IN PROGRESS |
| 6. Groupes | TODO |
| 7. Réunions de groupe → **Livrable V2** | TODO |
| 8. Bonus | TODO |
| 9. Livrables finaux | TODO |

---

## 0. Mise en place

| # | Tâche | État |
|---|---|---|
| 0.1 | Lire l'énoncé et le rapport d'exemple | DONE |
| 0.2 | Installer Git + configurer nom et email | DONE |
| 0.3 | Créer le dépôt GitHub et le cloner | DONE |
| 0.4 | Installer un JDK 21 (ex. Temurin) et vérifier `java -version` | DONE |
| 0.5 | Installer IntelliJ IDEA (Maven est inclus) | DONE |
| 0.6 | Installer WAMP et vérifier que MySQL démarre (phpMyAdmin) — MySQL : port **3308**, Apache : port **8080** (80 et 3306 sont pris par WSL) | DONE |
| 0.7 | Créer le projet Maven (JavaFX + mysql-connector-j + jbcrypt) | DONE |
| 0.8 | Ajouter un `.gitignore` (target/, .idea/, db.properties) | DONE |
| 0.9 | Créer les packages : `common`, `serveur`, `client`, `media`, `dao`, `model` | DONE |

## 1. Conception

| # | Tâche | État |
|---|---|---|
| 1.1 | Diagramme de classes (StarUML) | DONE |
| 1.2 | Ajouter l'attribut `type` (AUDIO / VIDEO) à `Appel` | DONE |
| 1.3 | Nettoyer les éléments orphelins du modèle StarUML (2ᵉ `Appel`, 2ᵉ `Conversation`, `ConversationMembre`, `Attribute1`) | TODO |
| 1.4 | Diagramme de cas d'utilisation | IN PROGRESS |
| 1.5 | Diagrammes de séquence : connexion, message, appel 1-1 | IN PROGRESS |
| 1.6 | Document du protocole (liste des commandes client ↔ serveur) → [docs/PROTOCOLE.md](docs/PROTOCOLE.md) | DONE |
| 1.7 | Script [`sql/schema.sql`](sql/schema.sql) (tables à partir du diagramme de classes) | DONE |
| 1.8 | Diagramme de Gantt (planning) | TODO |

## 2. Socle réseau (sans interface)

| # | Tâche | État |
|---|---|---|
| 2.1 | `Serveur` : `ServerSocket` + un thread `ClientHandler` par client | DONE |
| 2.2 | Classe `Protocol` / `Packet` (format des commandes) | DONE |
| 2.3 | Connexion d'un utilisateur (`LOGIN`) | DONE |
| 2.4 | Liste des utilisateurs connectés + mise à jour quand quelqu'un arrive / part | DONE |
| 2.5 | Envoi / réception d'un message texte en temps réel | DONE |
| 2.6 | Gestion de la déconnexion (propre et brutale) | DONE |
| 2.7 | Test avec 2 clients en console | DONE |

## 3. Interface JavaFX

| # | Tâche | État |
|---|---|---|
| 3.1 | `ClientReseau` + thread d'écoute + interface `EcouteurClient` (Observer) | DONE |
| 3.2 | Écran de connexion (l'inscription est en 4.7) | DONE |
| 3.3 | Fenêtre principale : liste des connectés + zone de chat | DONE |
| 3.4 | Bulles de messages (envoyé à droite, reçu à gauche) | DONE |
| 3.5 | Toutes les mises à jour de l'UI via `Platform.runLater()` | DONE |

## 4. Base de données

| # | Tâche | État |
|---|---|---|
| 4.1 | Créer la base dans phpMyAdmin avec `schema.sql` | DONE |
| 4.2 | Fichier `db.properties` (url, utilisateur, mot de passe) | DONE |
| 4.3 | DAO : `UtilisateurDAO`, `ConversationDAO`, `MessageDAO` | DONE |
| 4.4 | Mots de passe hachés (jBCrypt) | DONE |
| 4.5 | Historique des conversations chargé à l'ouverture | DONE |
| 4.6 | Messages hors ligne livrés à la reconnexion | DONE |
| 4.7 | Inscription : `REGISTER` côté serveur + écran d'inscription | DONE |
| 4.8 | Liste des conversations à la connexion (`CONV_LIST`), même si l'autre est hors ligne | DONE |

## 5. Appels audio / vidéo 1-1 → Livrable V1

| # | Tâche | État |
|---|---|---|
| 5.1 | Signalisation : `CALL_REQUEST`, `CALL_ACCEPT`, `CALL_REFUSE`, `CALL_END` | DONE |
| 5.2 | Fenêtre d'appel entrant (Accepter / Refuser) et fenêtre d'appel en cours | DONE |
| 5.3 | Audio : capture micro (`TargetDataLine`) + lecture (`SourceDataLine`) | DONE |
| 5.4 | Vidéo : capture webcam avec OpenCV + compression JPEG | DONE |
| 5.5 | Transport UDP relayé par le serveur | DONE |
| 5.6 | Source vidéo de remplacement si la webcam est déjà utilisée (tests sur 1 PC) | DONE |
| 5.7 | Enregistrer l'appel en base (type, statut, dateDebut, dateFin) | DONE |
| 5.8 | Démo : appel audio/vidéo fonctionnel entre 2 clients | TODO |
| 5.9 | Captures d'écran V1 pour le rapport | TODO |
| 5.10 | Choisir l'adresse du serveur dans l'écran de connexion (démo sur plusieurs PC) | DONE |

## 6. Groupes

| # | Tâche | État |
|---|---|---|
| 6.1 | Créer un groupe (le créateur devient admin) | TODO |
| 6.2 | Ajouter / retirer des membres (vérification admin côté serveur) | TODO |
| 6.3 | Chat de groupe en temps réel (diffusion aux membres) | TODO |
| 6.4 | Historique des messages de groupe | TODO |
| 6.5 | Interface : liste des groupes, création, liste des membres | TODO |

## 7. Réunions audio / vidéo de groupe → Livrable V2

| # | Tâche | État |
|---|---|---|
| 7.1 | Démarrer une réunion pour un groupe + notifier les membres | TODO |
| 7.2 | Rejoindre / quitter la réunion | TODO |
| 7.3 | Le serveur relaie chaque flux vers tous les autres participants | TODO |
| 7.4 | En-tête des paquets UDP (`idAppel`, `idUtilisateur`) pour savoir qui parle | TODO |
| 7.5 | Affichage vidéo en grille (`GridPane`) + liste des participants | TODO |
| 7.6 | Audio multi-participants (mixage ou une ligne par participant) | TODO |
| 7.7 | Démo : réunion avec au moins 3 participants (3 PC sur le même réseau) | TODO |
| 7.8 | Captures d'écran V2 pour le rapport | TODO |

## 8. Bonus (seulement s'il reste du temps)

| # | Tâche | État |
|---|---|---|
| 8.1 | Partage de fichiers et de photos | TODO |
| 8.2 | Accusés de lecture (envoyé / reçu / lu) | TODO |
| 8.3 | Répondre à un message | TODO |

## 9. Livrables finaux

| # | Tâche | État |
|---|---|---|
| 9.1 | Code source propre et commenté sur GitHub | TODO |
| 9.2 | Exécutable `.jar` (serveur + client) testé sur un autre PC | TODO |
| 9.3 | Diagramme de déploiement | TODO |
| 9.4 | Rapport : intro, Gantt, rôle (projet réalisé seule), UML, captures commentées, difficultés, conclusion | TODO |
| 9.5 | Présentation PPT | TODO |
| 9.6 | Répétition de la démo | TODO |

---

## Pièges à garder en tête

- Ne jamais modifier l'interface JavaFX depuis un thread réseau → `Platform.runLater()`.
- Plusieurs threads écrivent sur la même socket → méthode d'envoi `synchronized`.
- Une webcam ne peut être ouverte que par un seul programme à la fois.
- Pare-feu Windows : autoriser `java.exe` sur le PC serveur.
- Paquet UDP : 64 Ko maximum → image 320×240 compressée en JPEG.
- Tester l'audio avec des écouteurs (sinon larsen).
- `.jar` JavaFX : la classe `main` ne doit pas hériter de `Application` (utiliser une classe `Launcher`).
