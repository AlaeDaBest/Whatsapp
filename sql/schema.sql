-- Base de données de la messagerie, d'après le diagramme de classes.
-- À importer une seule fois dans phpMyAdmin (serveur MySQL, port 3308).
-- Pour repartir de zéro : supprimer la base "messagerie", puis réimporter ce fichier.

CREATE DATABASE IF NOT EXISTS messagerie CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE messagerie;

CREATE TABLE utilisateur (
    id    INT AUTO_INCREMENT PRIMARY KEY,
    nom   VARCHAR(50)  NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    mdp   VARCHAR(60)  NOT NULL              -- mot de passe haché avec BCrypt (60 caractères)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ConversationPrivee et Groupe héritent de Conversation : une seule table, avec une colonne "type".
CREATE TABLE conversation (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    type          ENUM('PRIVEE', 'GROUPE') NOT NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- colonnes du groupe, NULL pour une conversation privée
    nom           VARCHAR(50),
    description   VARCHAR(255),
    photo         VARCHAR(255),
    id_createur   INT,
    FOREIGN KEY (id_createur) REFERENCES utilisateur(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Qui participe à quelle conversation (Participant et MembreGroupe).
CREATE TABLE participant (
    id_conversation INT NOT NULL,
    id_utilisateur  INT NOT NULL,
    role            ENUM('ADMIN', 'MEMBRE') NOT NULL DEFAULT 'MEMBRE',   -- utile pour un groupe
    date_adhesion   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_depart     DATETIME,                                            -- NULL : toujours membre
    est_archive     BOOLEAN NOT NULL DEFAULT FALSE,
    est_mutee       BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id_conversation, id_utilisateur),
    FOREIGN KEY (id_conversation) REFERENCES conversation(id) ON DELETE CASCADE,
    FOREIGN KEY (id_utilisateur)  REFERENCES utilisateur(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE message (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    id_conversation   INT NOT NULL,
    id_expediteur     INT NOT NULL,
    contenu           TEXT NOT NULL,
    type              ENUM('TEXTE', 'IMAGE', 'FICHIER') NOT NULL DEFAULT 'TEXTE',
    date_envoi        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification DATETIME,
    est_supprime      BOOLEAN NOT NULL DEFAULT FALSE,
    id_reponse        INT,                   -- le message auquel on répond, ou NULL
    FOREIGN KEY (id_conversation) REFERENCES conversation(id) ON DELETE CASCADE,
    FOREIGN KEY (id_expediteur)   REFERENCES utilisateur(id),
    FOREIGN KEY (id_reponse)      REFERENCES message(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE piece_jointe (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    id_message INT NOT NULL,
    nom        VARCHAR(255) NOT NULL,
    chemin     VARCHAR(255) NOT NULL,        -- le fichier est sur le disque du serveur
    type       VARCHAR(100) NOT NULL,        -- ex. image/png
    taille     INT NOT NULL,                 -- en octets
    FOREIGN KEY (id_message) REFERENCES message(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Pour chaque destinataire d'un message : est-il envoyé, reçu ou lu ?
CREATE TABLE accuse_message (
    id_message      INT NOT NULL,
    id_destinataire INT NOT NULL,
    statut          ENUM('ENVOYE', 'RECU', 'LU') NOT NULL DEFAULT 'ENVOYE',
    date_maj        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_message, id_destinataire),
    FOREIGN KEY (id_message)      REFERENCES message(id) ON DELETE CASCADE,
    FOREIGN KEY (id_destinataire) REFERENCES utilisateur(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE appel (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    id_conversation INT NOT NULL,
    id_initiateur   INT NOT NULL,
    type            ENUM('AUDIO', 'VIDEO') NOT NULL,
    statut          ENUM('EN_ATTENTE', 'EN_COURS', 'TERMINE', 'REFUSE', 'MANQUE') NOT NULL DEFAULT 'EN_ATTENTE',
    date_debut      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_fin        DATETIME,
    FOREIGN KEY (id_conversation) REFERENCES conversation(id) ON DELETE CASCADE,
    FOREIGN KEY (id_initiateur)   REFERENCES utilisateur(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE appel_participant (
    id_appel       INT NOT NULL,
    id_utilisateur INT NOT NULL,
    statut         ENUM('INVITE', 'PRESENT', 'REFUSE', 'PARTI') NOT NULL DEFAULT 'INVITE',
    date_entree    DATETIME,
    date_sortie    DATETIME,
    PRIMARY KEY (id_appel, id_utilisateur),
    FOREIGN KEY (id_appel)       REFERENCES appel(id) ON DELETE CASCADE,
    FOREIGN KEY (id_utilisateur) REFERENCES utilisateur(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Utilisateurs de test. Leur mot de passe est 1234, haché avec BCrypt.
INSERT INTO utilisateur (nom, email, mdp) VALUES
    ('Alae',    'alae@mail.com',    '$2a$10$FooJw/hCdwd420Lst57Gju8NV7NDMSYook/LBM//IRvdla7PGt0iu'),
    ('Salma',   'salma@mail.com',   '$2a$10$e0WvoL8y.ZpSyocDHy/OhOPCLSWZ.nbWPWyauvxdq0/sy8lfLedtm'),
    ('Mayssae', 'mayssae@mail.com', '$2a$10$mG9yNDiBqXsAZ92ow12XMOmFIIxgLSP0hHYWDrTBNX5L0JD90xXzy');
