-- ============================================================
-- Online Examination System - Migration V2 -> V3
-- Suppression en cascade : supprimer un examen, un étudiant ou un enseignant supprime aussi
-- ses tentatives (réponses, résultats, événements de surveillance) et, pour un enseignant, ses examens.
-- À exécuter UNE FOIS sur une base V2 (ou V1 déjà migrée avec migration_v2.sql) :
--   mysql -u root -p < database/migration_v3.sql
-- Les données existantes sont conservées. Le script peut être relancé sans erreur.
-- Remarque : l'application supprime déjà ces données elle-même dans une transaction ;
-- ce script aligne la base pour que la cascade soit aussi garantie au niveau MySQL.
-- ============================================================
SET NAMES utf8mb4;
USE online_examination;

DROP PROCEDURE IF EXISTS ose_fk_cascade;

DELIMITER //
-- Remplace la clé étrangère (table.colonne -> cible(id)) par une clé nommée avec ON DELETE CASCADE,
-- quel que soit le nom généré automatiquement par MySQL pour l'ancienne contrainte.
CREATE PROCEDURE ose_fk_cascade(IN p_table VARCHAR(64), IN p_colonne VARCHAR(64),
                                IN p_cible VARCHAR(64), IN p_nom VARCHAR(64))
BEGIN
    DECLARE v_nom VARCHAR(64);
    DECLARE fini INT DEFAULT 0;
    DECLARE c CURSOR FOR
        SELECT k.CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE k
        WHERE k.TABLE_SCHEMA = DATABASE() AND k.TABLE_NAME = p_table
          AND k.COLUMN_NAME = p_colonne AND k.REFERENCED_TABLE_NAME = p_cible;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET fini = 1;
    OPEN c;
    boucle: LOOP
        FETCH c INTO v_nom;
        IF fini = 1 THEN LEAVE boucle; END IF;
        SET @sql = CONCAT('ALTER TABLE `', p_table, '` DROP FOREIGN KEY `', v_nom, '`');
        PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;
    END LOOP;
    CLOSE c;
    SET @sql = CONCAT('ALTER TABLE `', p_table, '` ADD CONSTRAINT `', p_nom, '` FOREIGN KEY (`', p_colonne,
                      '`) REFERENCES `', p_cible, '`(id) ON DELETE CASCADE');
    PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;
END //
DELIMITER ;

-- Enseignant supprimé -> ses examens
CALL ose_fk_cascade('examen', 'enseignant_id', 'utilisateur', 'fk_examen_enseignant');
-- Examen supprimé -> liens avec les questions (les questions restent dans la banque)
CALL ose_fk_cascade('examen_question', 'examen_id', 'examen', 'fk_eq_examen');
-- Étudiant ou examen supprimé -> tentatives
CALL ose_fk_cascade('tentative', 'etudiant_id', 'utilisateur', 'fk_tentative_etudiant');
CALL ose_fk_cascade('tentative', 'examen_id', 'examen', 'fk_tentative_examen');
-- Tentative supprimée -> réponses, résultat, événements de surveillance
CALL ose_fk_cascade('reponse', 'tentative_id', 'tentative', 'fk_reponse_tentative');
CALL ose_fk_cascade('resultat', 'tentative_id', 'tentative', 'fk_resultat_tentative');
CALL ose_fk_cascade('evenement_surveillance', 'tentative_id', 'tentative', 'fk_surveillance_tentative');

DROP PROCEDURE ose_fk_cascade;

-- Vérification : toutes les lignes doivent afficher CASCADE
SELECT TABLE_NAME, CONSTRAINT_NAME, REFERENCED_TABLE_NAME, DELETE_RULE
FROM information_schema.REFERENTIAL_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME IN
    ('fk_examen_enseignant', 'fk_eq_examen', 'fk_tentative_etudiant', 'fk_tentative_examen',
     'fk_reponse_tentative', 'fk_resultat_tentative', 'fk_surveillance_tentative');
