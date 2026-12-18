-- ============================================================
-- Online Examination System - Schéma MySQL (L2 §7.1) - version 3
-- Exécution : mysql -u root -p < database/schema.sql
-- (base existante en version 1 : migration_v2.sql puis migration_v3.sql ; en version 2 : migration_v3.sql)
-- ============================================================
-- Encodage du client : évite les accents mal enregistrés (ex. « Ã© » au lieu de « é »)
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS online_examination
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE online_examination;

CREATE TABLE utilisateur (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    mot_de_passe VARCHAR(255) NOT NULL,
    role ENUM('ADMINISTRATEUR','ENSEIGNANT','ETUDIANT') NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE examen (
    id INT AUTO_INCREMENT PRIMARY KEY,
    titre VARCHAR(150) NOT NULL,
    duree_minutes INT NOT NULL,
    bareme DECIMAL(7,2) NOT NULL,
    statut ENUM('BROUILLON','PUBLIE','TERMINE') NOT NULL DEFAULT 'BROUILLON',
    enseignant_id INT NOT NULL,
    -- V2 : programmation (facultative) et surveillance
    date_ouverture DATETIME NULL,
    date_fermeture DATETIME NULL,
    surveillance_active BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_examen_enseignant FOREIGN KEY (enseignant_id) REFERENCES utilisateur(id)
        ON DELETE CASCADE,
    CHECK (duree_minutes > 0),
    CHECK (bareme >= 0),
    CHECK (date_fermeture IS NULL OR date_ouverture IS NULL OR date_fermeture > date_ouverture)
);

CREATE TABLE question (
    id INT AUTO_INCREMENT PRIMARY KEY,
    enonce TEXT NOT NULL,
    points DECIMAL(7,2) NOT NULL,
    categorie VARCHAR(100),
    -- V2 : type de question et éléments de réponse attendus (question ouverte)
    type ENUM('QCM','VRAI_FAUX','OUVERTE') NOT NULL DEFAULT 'QCM',
    reponse_attendue TEXT NULL,
    CHECK (points >= 0)
);

CREATE TABLE choix (
    id INT AUTO_INCREMENT PRIMARY KEY,
    texte TEXT NOT NULL,
    est_correct BOOLEAN NOT NULL DEFAULT FALSE,
    question_id INT NOT NULL,
    FOREIGN KEY (question_id) REFERENCES question(id)
        ON DELETE CASCADE
);

CREATE TABLE examen_question (
    examen_id INT NOT NULL,
    question_id INT NOT NULL,
    PRIMARY KEY (examen_id, question_id),
    CONSTRAINT fk_eq_examen FOREIGN KEY (examen_id) REFERENCES examen(id)
        ON DELETE CASCADE,
    FOREIGN KEY (question_id) REFERENCES question(id)
);

CREATE TABLE tentative (
    id INT AUTO_INCREMENT PRIMARY KEY,
    debut DATETIME NOT NULL,
    fin DATETIME,
    -- V2 : EN_CORRECTION = questions ouvertes en attente de correction manuelle
    statut ENUM('EN_COURS','SOUMISE','EN_CORRECTION','CORRIGEE') NOT NULL,
    etudiant_id INT NOT NULL,
    examen_id INT NOT NULL,
    -- V3 : supprimer un étudiant ou un examen supprime ses tentatives
    CONSTRAINT fk_tentative_etudiant FOREIGN KEY (etudiant_id) REFERENCES utilisateur(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_tentative_examen FOREIGN KEY (examen_id) REFERENCES examen(id)
        ON DELETE CASCADE
);

CREATE TABLE reponse (
    id INT AUTO_INCREMENT PRIMARY KEY,
    tentative_id INT NOT NULL,
    question_id INT NOT NULL,
    choix_id INT,
    reponse_texte TEXT,
    -- V2 : points obtenus (correction automatique ou manuelle) et commentaire de l'enseignant
    points_obtenus DECIMAL(7,2) NULL,
    commentaire TEXT NULL,
    CONSTRAINT fk_reponse_tentative FOREIGN KEY (tentative_id) REFERENCES tentative(id)
        ON DELETE CASCADE,
    FOREIGN KEY (question_id) REFERENCES question(id),
    FOREIGN KEY (choix_id) REFERENCES choix(id),
    UNIQUE (tentative_id, question_id)
);

CREATE TABLE resultat (
    id INT AUTO_INCREMENT PRIMARY KEY,
    score DECIMAL(7,2) NOT NULL,
    date_calcul DATETIME NOT NULL,
    tentative_id INT NOT NULL UNIQUE,
    CONSTRAINT fk_resultat_tentative FOREIGN KEY (tentative_id) REFERENCES tentative(id)
        ON DELETE CASCADE
);

-- V2 : extension de surveillance (BF15) - type d'événement et heure uniquement (BNF11)
CREATE TABLE evenement_surveillance (
    id INT AUTO_INCREMENT PRIMARY KEY,
    tentative_id INT NOT NULL,
    type ENUM('CHANGEMENT_ONGLET','SORTIE_PLEIN_ECRAN') NOT NULL,
    date_evenement DATETIME NOT NULL,
    CONSTRAINT fk_surveillance_tentative FOREIGN KEY (tentative_id) REFERENCES tentative(id)
        ON DELETE CASCADE,
    INDEX idx_surveillance_tentative (tentative_id)
);
