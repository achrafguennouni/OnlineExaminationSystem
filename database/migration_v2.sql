-- ============================================================
-- Online Examination System - Migration V1 -> V2
-- À exécuter UNE FOIS sur une base créée avec l'ancien schema.sql (les données sont conservées) :
--   mysql -u root -p < database/migration_v2.sql
-- Une nouvelle installation utilise directement schema.sql (déjà en V2).
-- ============================================================
-- Encodage du client : évite les accents mal enregistrés (ex. « Ã© » au lieu de « é »)
SET NAMES utf8mb4;
USE online_examination;

-- 1. Types de questions : QCM (existant), Vrai/Faux, question ouverte
ALTER TABLE question
    ADD COLUMN type ENUM('QCM','VRAI_FAUX','OUVERTE') NOT NULL DEFAULT 'QCM',
    ADD COLUMN reponse_attendue TEXT NULL;

-- 2. Programmation des examens (ouverture / fermeture) et surveillance
ALTER TABLE examen
    ADD COLUMN date_ouverture DATETIME NULL,
    ADD COLUMN date_fermeture DATETIME NULL,
    ADD COLUMN surveillance_active BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT chk_examen_periode
        CHECK (date_fermeture IS NULL OR date_ouverture IS NULL OR date_fermeture > date_ouverture);

-- 3. Statut « en attente de correction manuelle »
ALTER TABLE tentative
    MODIFY COLUMN statut ENUM('EN_COURS','SOUMISE','EN_CORRECTION','CORRIGEE') NOT NULL;

-- 4. Points par question (statistiques) et correction manuelle
ALTER TABLE reponse
    ADD COLUMN points_obtenus DECIMAL(7,2) NULL,
    ADD COLUMN commentaire TEXT NULL;

-- Reprise des copies déjà corrigées : points obtenus recalculés depuis les bonnes réponses
UPDATE reponse r
    JOIN tentative t ON t.id = r.tentative_id
    JOIN question q ON q.id = r.question_id
    LEFT JOIN choix c ON c.id = r.choix_id
SET r.points_obtenus = CASE WHEN c.est_correct THEN q.points ELSE 0 END
WHERE t.statut = 'CORRIGEE' AND r.points_obtenus IS NULL;

-- 5. Événements de surveillance (BF15)
CREATE TABLE IF NOT EXISTS evenement_surveillance (
    id INT AUTO_INCREMENT PRIMARY KEY,
    tentative_id INT NOT NULL,
    type ENUM('CHANGEMENT_ONGLET','SORTIE_PLEIN_ECRAN') NOT NULL,
    date_evenement DATETIME NOT NULL,
    FOREIGN KEY (tentative_id) REFERENCES tentative(id)
        ON DELETE CASCADE,
    INDEX idx_surveillance_tentative (tentative_id)
);
