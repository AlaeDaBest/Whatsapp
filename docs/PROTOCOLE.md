# Protocole de communication client ↔ serveur

Ce document définit **la langue commune** du client et du serveur : quelles commandes existent,
avec quels paramètres, et ce qu'on répond à chacune.
Dans le code, il correspond à la classe `ma.ensi.messagerie.common.Protocol` (les noms des commandes)
et à la classe `Packet` (lecture / écriture d'une ligne).

> Les diagrammes de séquence (`UML/Diagrammes de sequence/`) utilisent ces commandes,
> parfois avec des paramètres abrégés pour rester lisibles. **En cas de différence, ce document fait foi.**

---

## Sommaire

1. [Règles générales](#1-règles-générales)
2. [Comptes et connexion](#2-comptes-et-connexion--v1)
3. [Utilisateurs connectés](#3-utilisateurs-connectés--v1)
4. [Conversations et messages](#4-conversations-et-messages--v1)
5. [Appels audio / vidéo 1-1](#5-appels-audio--vidéo-1-1--v1)
6. [Flux audio / vidéo (UDP)](#6-flux-audio--vidéo-udp--v1-et-v2)
7. [Groupes](#7-groupes--v2)
8. [Réunions de groupe](#8-réunions-de-groupe--v2)
9. [Erreurs](#9-erreurs)
10. [Exemples de dialogues complets](#10-exemples-de-dialogues-complets)
11. [Implémentation en Java](#11-implémentation-en-java)

---

## 1. Règles générales

### Deux canaux

| Canal | Port | Sert à |
|---|---|---|
| **TCP** | **5000** | Tout sauf le son et l'image : connexion, messages, groupes, signalisation des appels (demander, accepter, refuser, raccrocher). Fiable et ordonné. |
| **UDP** | **5001** | Le son et l'image pendant un appel ou une réunion. Rapide ; un paquet perdu n'est pas renvoyé (une image en retard ne sert à rien). |

Le serveur **relaie** les paquets UDP : un client n'envoie jamais directement à un autre client.
Ainsi, le même mécanisme sert pour un appel à 2 et pour une réunion à N, et plusieurs clients
peuvent tourner sur le même PC pendant les tests.

### Format d'une commande TCP

- **Une commande = une ligne de texte**, terminée par un retour à la ligne `\n`, encodée en **UTF-8**.
- Les champs sont séparés par une barre verticale `|`. Le **premier champ est toujours le nom de la commande**.

```
COMMANDE|param1|param2|...
```

Exemple : `MSG_SEND|12|Salut, ça va ?`

### Caractères spéciaux dans un champ

Un texte de message peut contenir `|`, un retour à la ligne ou `\`. Avant l'envoi, chaque champ
est **échappé**, puis **déséchappé** à la réception (c'est la classe `Packet` qui s'en charge) :

| Caractère dans le texte | Écrit sur le réseau |
|---|---|
| `\` | `\\` |
| `\|` | `\p` |
| retour à la ligne | `\n` |
| retour chariot (fin de ligne Windows) | `\r` |

Exemple : le texte `prix: 10|20` devient le champ `prix: 10\p20`.

### Conventions

| Type | Format | Exemple |
|---|---|---|
| Identifiant | entier | `42` |
| Date | ISO-8601, sans fuseau | `2026-12-17T22:15:03` |
| Liste d'identifiants | entiers séparés par des virgules | `3,7,12` |
| Type d'appel | `AUDIO` ou `VIDEO` | `VIDEO` |
| Booléen | `1` ou `0` | `1` |

### Sens des commandes

Dans les tableaux : **C → S** = envoyée par le client au serveur, **S → C** = envoyée par le serveur au client.

### Avant la connexion

Tant que le client n'a pas reçu `LOGIN_OK`, seules `REGISTER` et `LOGIN` sont acceptées.
Toute autre commande reçoit `ERROR|<commande>|NON_CONNECTE|...`.

---

## 2. Comptes et connexion — V1

| Commande | Sens | Paramètres | Réponse(s) |
|---|---|---|---|
| `REGISTER` | C → S | nom, email, motDePasse | `REGISTER_OK` ou `REGISTER_FAIL` |
| `REGISTER_OK` | S → C | idUtilisateur | — |
| `REGISTER_FAIL` | S → C | raison : `EMAIL_EXISTE`, `CHAMPS_INVALIDES` | — |
| `LOGIN` | C → S | email, motDePasse | `LOGIN_OK` ou `LOGIN_FAIL` |
| `LOGIN_OK` | S → C | idUtilisateur, nom | puis la liste des connectés (`USER_ONLINE`, voir §3), puis les messages en attente (`MSG_RECEIVE`, voir §4) |
| `LOGIN_FAIL` | S → C | raison : `IDENTIFIANTS_INCORRECTS`, `DEJA_CONNECTE` | — |
| `LOGOUT` | C → S | — | le serveur ferme la connexion et prévient les autres (`USER_OFFLINE`) |

**Règles serveur**
- Le mot de passe est **haché avec jBCrypt** avant d'être stocké ; à la connexion on compare avec `BCrypt.checkpw`.
- `REGISTER` est refusé avec `CHAMPS_INVALIDES` si le nom est vide ou dépasse 50 caractères, si l'email n'a pas
  la forme `x@y.z` ou dépasse 100 caractères, ou si le mot de passe a moins de 4 caractères.
- `REGISTER_OK` ne connecte pas l'utilisateur : le client envoie ensuite `LOGIN`.
- Un même compte ne peut être connecté qu'une fois (`DEJA_CONNECTE`).
- Si la connexion TCP se coupe sans `LOGOUT` (fenêtre fermée, plantage), le serveur fait comme un `LOGOUT`.

---

## 3. Utilisateurs connectés — V1

| Commande | Sens | Paramètres | Quand |
|---|---|---|---|
| `USER_ONLINE` | S → C | idUtilisateur, nom | Juste après `LOGIN_OK` : une ligne par utilisateur déjà connecté. Ensuite : envoyée à tous quand quelqu'un se connecte. |
| `USER_OFFLINE` | S → C | idUtilisateur | Envoyée à tous quand quelqu'un se déconnecte. |
| `USER_SEARCH` | C → S | texte (début du nom ou de l'email) | Pour trouver un utilisateur, même hors ligne (ex. ajouter quelqu'un à un groupe). |
| `USER_ITEM` | S → C | idUtilisateur, nom, email, enLigne (`1`/`0`) | Une ligne par résultat. |
| `USER_SEARCH_END` | S → C | nombreDeRésultats | Fin des résultats. |

---

## 4. Conversations et messages — V1

Une **conversation** est soit privée (2 personnes), soit un **groupe** (V2) : c'est l'héritage
`Conversation` → `ConversationPrive` / `Groupe` du diagramme de classes. Les messages sont
**toujours envoyés à une conversation**, jamais directement à une personne. Les mêmes commandes
servent donc pour le chat privé et le chat de groupe.

### Ouvrir une conversation privée

| Commande | Sens | Paramètres | Réponse |
|---|---|---|---|
| `CONV_OPEN` | C → S | idUtilisateur (la personne avec qui parler) | `CONV_OPENED` |
| `CONV_OPENED` | S → C | idConversation, idUtilisateur, nom | — |

Le serveur cherche la conversation privée entre les deux utilisateurs et la **crée si elle n'existe pas**.
Ouvrir une conversation avec soi-même est refusé (`ERROR|CONV_OPEN|FORMAT_INVALIDE`).

### Liste des conversations

| Commande | Sens | Paramètres |
|---|---|---|
| `CONV_LIST` | C → S | — |
| `CONV_ITEM` | S → C | idConversation, idUtilisateur, nom (l'autre personne) |

Le client envoie `CONV_LIST` juste après `LOGIN_OK`. Le serveur répond par une ligne par conversation **privée**
qui a au moins un message, la plus récente d'abord. L'autre personne peut être hors ligne.
Les groupes (V2) seront annoncés avec `GROUP_INFO` (§7).

### Envoyer et recevoir un message

| Commande | Sens | Paramètres | Réponse / effet |
|---|---|---|---|
| `MSG_SEND` | C → S | idConversation, texte | `MSG_SENT` à l'expéditeur, `MSG_RECEIVE` aux autres participants connectés |
| `MSG_SENT` | S → C | idMessage, idConversation, dateEnvoi | Confirme que le message est enregistré en base. |
| `MSG_RECEIVE` | S → C | idMessage, idConversation, idExpediteur, nomExpediteur, texte, dateEnvoi | Nouveau message à afficher. |

**Règles serveur**
1. Vérifier que l'expéditeur est **participant** de la conversation (sinon `ERROR|MSG_SEND|PAS_PARTICIPANT`).
2. **Enregistrer** le message en base (`MessageDAO`), ce qui donne `idMessage` et `dateEnvoi`.
3. Envoyer `MSG_SENT` à l'expéditeur.
4. Envoyer `MSG_RECEIVE` à chaque autre participant **connecté**.
   Les participants hors ligne le recevront à leur prochaine connexion.

**Messages hors ligne**
- À l'enregistrement, le serveur crée une ligne `accuse_message` par destinataire, avec le statut `ENVOYE`.
- Quand il envoie `MSG_RECEIVE` à un destinataire, le statut devient `RECU`.
- Après `LOGIN_OK` et les `USER_ONLINE`, il envoie un `MSG_RECEIVE` pour chaque message encore `ENVOYE`,
  du plus ancien au plus récent. L'expéditeur peut être hors ligne : le client l'ajoute alors à sa liste.
- Un `MSG_RECEIVE` n'est envoyé qu'une fois par destinataire. Un message écrit pendant la connexion
  peut arriver avant un plus ancien : c'est l'historique qui donne l'ordre d'affichage.

### Historique

| Commande | Sens | Paramètres |
|---|---|---|
| `HISTORY` | C → S | idConversation, nombreMax (ex. `50`) |
| `HISTORY_ITEM` | S → C | mêmes champs que `MSG_RECEIVE`, du plus ancien au plus récent |
| `HISTORY_END` | S → C | idConversation, nombreDeMessages |

Le serveur envoie les **derniers** messages, 100 au maximum, sans les messages supprimés.
Aucun `MSG_RECEIVE` n'est envoyé au milieu de l'historique.

---

## 5. Appels audio / vidéo 1-1 — V1

Toute la **signalisation** passe en TCP. Le son et l'image passent ensuite en UDP (§6).
Statuts possibles d'un `Appel` en base : `EN_ATTENTE`, `EN_COURS`, `TERMINE`, `REFUSE`, `MANQUE`.

| Commande | Sens | Paramètres | Signification |
|---|---|---|---|
| `CALL_REQUEST` | C → S | idDestinataire, type | A veut appeler B. |
| `CALL_RINGING` | S → C (A) | idAppel, idDestinataire | B est disponible, ça sonne. A connaît maintenant `idAppel` (utile pour annuler). |
| `CALL_INCOMING` | S → C (B) | idAppel, idAppelant, nomAppelant, type | B reçoit l'appel : afficher Accepter / Refuser. |
| `CALL_ACCEPT` | C (B) → S | idAppel | B décroche. |
| `CALL_REFUSE` | C (B) → S | idAppel | B refuse. |
| `CALL_START` | S → C (A et B) | idAppel, portUDP | L'appel commence : chacun démarre micro / caméra et l'envoi UDP. |
| `CALL_REFUSED` | S → C (A) | idAppel, raison : `REFUSE`, `OCCUPE`, `HORS_LIGNE`, `PAS_DE_REPONSE` | L'appel n'a pas lieu. |
| `CALL_END` | C → S puis S → C | idAppel | Raccrocher (ou annuler avant que B réponde). Le serveur le renvoie à l'autre personne. |

**Règles serveur**
- À `CALL_REQUEST` : si B est hors ligne → `CALL_REFUSED|0|HORS_LIGNE` ; si A ou B est déjà en appel → `CALL_REFUSED|0|OCCUPE`.
  `idAppel` vaut `0` car aucun appel n'a été créé.
  Sinon créer l'`Appel` (statut `EN_ATTENTE`, `dateDebut`) et deux `AppelParticipant`.
- Si B ne répond pas en **30 secondes** : `CALL_REFUSED|…|PAS_DE_REPONSE` à A, `CALL_END` à B, statut `MANQUE`.
- À `CALL_ACCEPT` : statut `EN_COURS`, puis `CALL_START` aux deux.
- À `CALL_END` : statut `TERMINE`, enregistrer `dateFin`, prévenir l'autre, arrêter de relayer l'UDP.
- Un `CALL_END` pendant que ça sonne est une annulation : statut `MANQUE`.
- Si l'un des deux se déconnecte pendant l'appel ou la sonnerie : comme un `CALL_END`.
- Seul B peut envoyer `CALL_ACCEPT` ou `CALL_REFUSE`, et seulement pendant que ça sonne.
- Une réponse à un appel déjà fini est **ignorée**, sans `ERROR` : A a pu annuler juste avant que B accepte.

---

## 6. Flux audio / vidéo (UDP) — V1 et V2

Les paquets UDP sont **binaires** (pas du texte). Chaque paquet commence par un en-tête de 13 octets :

| Octets | Champ | Type | Valeurs |
|---|---|---|---|
| 0 | type | `byte` | `0` = HELLO, `1` = AUDIO, `2` = VIDEO |
| 1–4 | idAppel | `int` | identifiant de l'appel ou de la réunion |
| 5–8 | idUtilisateur | `int` | qui envoie le paquet |
| 9–12 | numéro | `int` | compteur qui augmente à chaque paquet (pour ignorer les paquets en retard) |
| 13… | données | `byte[]` | son ou image |

Avec `DataOutputStream` / `ByteBuffer`, les `int` sont écrits en big-endian (l'ordre par défaut de Java).

**Déroulement**
1. Dès réception de `CALL_START` (ou `MEETING_STARTED`), le client envoie au serveur un paquet **HELLO**
   (type `0`, sans données). Le serveur note ainsi l'adresse IP et le port UDP de ce client.
   Il la met aussi à jour à chaque paquet AUDIO ou VIDEO. Le HELLO n'est pas relayé.
2. Le client envoie ensuite ses paquets AUDIO et VIDEO au serveur (port 5001).
3. Le serveur **relaie chaque paquet tel quel** à tous les autres participants de cet `idAppel`, jamais à l'expéditeur.
4. Le client qui reçoit un paquet sait **qui parle** grâce à `idUtilisateur`, ce qui est indispensable pour une réunion.

**Paquets ignorés**
- Par le serveur : en-tête incomplet, appel qui n'est pas `EN_COURS`, ou `idUtilisateur` qui ne participe pas à l'appel.
- Par le client : un son dont le numéro n'est pas plus grand que celui du dernier son joué (il est en retard).
  Même règle pour les images.

**Contenu**

| Type | Format conseillé | Taille d'un paquet |
|---|---|---|
| AUDIO | PCM 16 000 Hz, 16 bits, mono (`AudioFormat(16000, 16, 1, true, false)`) | 1 024 octets de son ≈ 32 ms |
| VIDEO | Une image JPEG, 320×240, qualité ~50 % | En général 10 à 30 Ko. **Max 60 000 octets** : sinon baisser la qualité ou ne pas envoyer cette image. |

Un paquet UDP ne peut pas dépasser environ 64 Ko : une image doit tenir dans un seul paquet.

---

## 7. Groupes — V2

Un `Groupe` **est** une `Conversation` : `idGroupe` = `idConversation`.
Le chat de groupe utilise donc les commandes du §4 (`MSG_SEND`, `MSG_RECEIVE`, `HISTORY`) sans rien ajouter.

| Commande | Sens | Paramètres | Effet |
|---|---|---|---|
| `GROUP_CREATE` | C → S | nom, description, idMembres (liste `3,7,12`) | Crée le groupe ; le créateur devient `ADMIN`, les autres `MEMBRE`. |
| `GROUP_INFO` | S → C | idGroupe, nom, description | Le groupe apparaît dans la liste. Envoyée au créateur et aux membres connectés à la création, et au membre ajouté. |
| `GROUP_MEMBERS` | C → S | idGroupe | Demander la liste des membres. |
| `GROUP_MEMBER` | S → C | idGroupe, idUtilisateur, nom, role (`ADMIN`/`MEMBRE`), enLigne | Une ligne par membre. |
| `GROUP_MEMBERS_END` | S → C | idGroupe, nombreDeMembres | Fin de la liste. |
| `GROUP_ADD` | C → S | idGroupe, idUtilisateur | **Admin seulement.** Ajoute un membre. |
| `GROUP_MEMBER_ADDED` | S → C | idGroupe, idUtilisateur, nom | Envoyée à tous les membres connectés. |
| `GROUP_REMOVE` | C → S | idGroupe, idUtilisateur | **Admin seulement.** Retire un membre. |
| `GROUP_LEAVE` | C → S | idGroupe | Quitter le groupe soi-même. |
| `GROUP_MEMBER_REMOVED` | S → C | idGroupe, idUtilisateur | Envoyée à tous les membres connectés, **y compris celui qui part** (il retire le groupe de sa liste). |

**Règles serveur**
- Les droits d'admin sont vérifiés **côté serveur** (on ne fait jamais confiance au client) :
  sinon `ERROR|GROUP_ADD|PAS_ADMIN`.
- Retirer un membre ne supprime pas ses anciens messages : on renseigne `dateDepart` dans `Participant`.
- Si le dernier admin quitte le groupe, le membre le plus ancien devient admin.

---

## 8. Réunions de groupe — V2

Une réunion est un `Appel` dont la conversation est un `Groupe`. Elle utilise le même transport UDP (§6).

| Commande | Sens | Paramètres | Signification |
|---|---|---|---|
| `MEETING_START` | C → S | idGroupe, type | Démarrer une réunion pour le groupe. |
| `MEETING_STARTED` | S → C | idAppel, idGroupe, type, portUDP | Envoyée à celui qui démarre ou rejoint : démarrer micro / caméra et l'envoi UDP. |
| `MEETING_INVITE` | S → C | idAppel, idGroupe, nomGroupe, idInitiateur, nomInitiateur, type | Envoyée aux autres membres connectés : afficher Rejoindre / Refuser. |
| `MEETING_JOIN` | C → S | idAppel | Rejoindre la réunion. |
| `MEETING_DECLINE` | C → S | idAppel | Refuser l'invitation. |
| `MEETING_PARTICIPANT` | S → C | idAppel, idUtilisateur, nom | Un participant est présent. Le nouvel arrivant reçoit une ligne par participant déjà là ; les autres reçoivent la ligne du nouvel arrivant. |
| `MEETING_LEAVE` | C → S | idAppel | Quitter la réunion (elle continue pour les autres). |
| `MEETING_PARTICIPANT_LEFT` | S → C | idAppel, idUtilisateur | Un participant est parti : retirer sa vignette vidéo. |
| `MEETING_ENDED` | S → C | idAppel | Plus personne dans la réunion : fermer l'invitation chez ceux qui n'ont pas répondu. |

**Règles serveur**
- Un seul `MEETING_START` actif par groupe : si une réunion est déjà en cours,
  le serveur répond directement `MEETING_INVITE` pour la rejoindre.
- Chaque participant a une ligne `AppelParticipant` (`dateEntree`, `dateSortie`, statut).
- Quand le dernier participant part : statut `TERMINE`, `dateFin`, puis `MEETING_ENDED`.

**Côté client** : une vignette vidéo par `idUtilisateur` dans un `GridPane`. Pour l'audio, soit une
`SourceDataLine` par participant, soit un mixage (addition des échantillons des participants, en
limitant à l'intervalle d'un `short`).

---

## 9. Erreurs

Toute commande refusée reçoit une réponse générique :

```
ERROR|commandeConcernee|code|message lisible
```

Exemple : `ERROR|GROUP_ADD|PAS_ADMIN|Seul un administrateur peut ajouter des membres`

| Code | Signification |
|---|---|
| `COMMANDE_INCONNUE` | Le premier champ n'est pas une commande connue. |
| `FORMAT_INVALIDE` | Mauvais nombre de paramètres, ou identifiant qui n'est pas un nombre. |
| `NON_CONNECTE` | Commande envoyée avant `LOGIN_OK`. |
| `INTROUVABLE` | Utilisateur, conversation, groupe ou appel inexistant. |
| `PAS_PARTICIPANT` | L'utilisateur ne fait pas partie de cette conversation ou réunion. |
| `PAS_ADMIN` | Action réservée à un administrateur du groupe. |
| `ERREUR_SERVEUR` | Problème inattendu côté serveur (ex. base de données). |

Les échecs « normaux » qui ont leur propre réponse (`LOGIN_FAIL`, `REGISTER_FAIL`, `CALL_REFUSED`)
n'utilisent pas `ERROR`.

---

## 10. Exemples de dialogues complets

Les lignes `C(A) →` sont envoyées par le client d'Alae, `C(B) →` par celui de Salma, `S →` par le serveur.
(Noms et identifiants d'exemple.)

### Connexion

```
C(A) → LOGIN|alae@mail.com|motdepasse
S → A  LOGIN_OK|1|Alae
S → A  USER_ONLINE|2|Salma           (Salma était déjà en ligne)
S → B  USER_ONLINE|1|Alae            (Salma apprend qu'Alae arrive)
```

### Premier message

```
C(A) → CONV_OPEN|2
S → A  CONV_OPENED|5|2|Salma
C(A) → MSG_SEND|5|Salut Salma !
S → A  MSG_SENT|31|5|2026-12-17T22:15:03
S → B  MSG_RECEIVE|31|5|1|Alae|Salut Salma !|2026-12-17T22:15:03
```

### Appel vidéo accepté puis terminé

```
C(A) → CALL_REQUEST|2|VIDEO
S → A  CALL_RINGING|8|2
S → B  CALL_INCOMING|8|1|Alae|VIDEO
C(B) → CALL_ACCEPT|8
S → A  CALL_START|8|5001
S → B  CALL_START|8|5001
       ... paquets UDP (HELLO, puis AUDIO / VIDEO) relayés par le serveur ...
C(A) → CALL_END|8
S → B  CALL_END|8
```

### Appel refusé

```
C(A) → CALL_REQUEST|2|AUDIO
S → A  CALL_RINGING|9|2
S → B  CALL_INCOMING|9|1|Alae|AUDIO
C(B) → CALL_REFUSE|9
S → A  CALL_REFUSED|9|REFUSE
```

### Réunion à 3 (V2)

```
C(A) → MEETING_START|20|VIDEO                 (groupe 20 : Alae, Salma, Mayssae)
S → A  MEETING_STARTED|12|20|VIDEO|5001
S → A  MEETING_PARTICIPANT|12|1|Alae
S → B  MEETING_INVITE|12|20|Projet Java|1|Alae|VIDEO
S → C  MEETING_INVITE|12|20|Projet Java|1|Alae|VIDEO
C(B) → MEETING_JOIN|12
S → B  MEETING_STARTED|12|20|VIDEO|5001
S → B  MEETING_PARTICIPANT|12|1|Alae
S → B  MEETING_PARTICIPANT|12|2|Salma
S → A  MEETING_PARTICIPANT|12|2|Salma
C(C) → MEETING_JOIN|12
       ... même chose pour Mayssae ...
C(B) → MEETING_LEAVE|12
S → A  MEETING_PARTICIPANT_LEFT|12|2
S → C  MEETING_PARTICIPANT_LEFT|12|2
```

---

## 11. Implémentation en Java

### Classe `Protocol` (package `common`)

Une constante par commande, utilisée **à la fois** par le client et le serveur :

```java
public class Protocol {
    public static final int PORT_TCP = 5000;
    public static final int PORT_UDP = 5001;

    public static final String LOGIN = "LOGIN";
    public static final String LOGIN_OK = "LOGIN_OK";
    public static final String MSG_SEND = "MSG_SEND";
    // ... une constante par ligne des tableaux ci-dessus
}
```

### Classe `Packet` (package `common`)

Elle transforme une ligne en objet et inversement, et gère l'échappement :

```java
Packet p = Packet.parse("MSG_SEND|5|Salut Salma !");
p.getCommande();   // "MSG_SEND"
p.getInt(0);       // 5
p.get(1);          // "Salut Salma !"

String ligne = new Packet(Protocol.MSG_SEND, "5", "prix: 10|20").toLigne();
// -> "MSG_SEND|5|prix: 10\p20"
```

### Points d'attention

- **Lecture / écriture en UTF-8** des deux côtés, sinon les accents sont abîmés :
  `new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))`
  et `new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)`.
- **Une méthode d'envoi `synchronized`** dans `ClientHandler` : plusieurs threads (le sien, celui d'un
  autre client qui lui transmet un message, le minuteur des appels…) peuvent écrire sur la même socket.
- **Côté client**, un thread dédié lit les lignes en boucle et prévient l'interface via
  `Platform.runLater(...)`. Ne jamais lire la socket dans le thread JavaFX.
- **Ne jamais faire confiance au client** : le serveur revérifie tout (participant ? admin ? identifiants valides ?).
