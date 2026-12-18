-- ============================================================
-- Données de démonstration (à exécuter après schema.sql)
-- Comptes de test - CHANGEZ ces mots de passe en dehors d'une démonstration :
--   admin@ose.ma    / Admin@12345   (ADMINISTRATEUR)
--   prof@ose.ma     / Prof@12345    (ENSEIGNANT)
--   etudiant1@ose.ma / Etud@12345   (ETUDIANT)
--   etudiant2@ose.ma / Etud@12345   (ETUDIANT)
--   etudiant3..8@ose.ma / Etud@12345 (ETUDIANT, copies de démonstration déjà corrigées)
-- Les mots de passe sont stockés hachés (PBKDF2), jamais en clair.
-- ============================================================
-- Encodage du client : évite les accents mal enregistrés (ex. « Ã© » au lieu de « é »)
SET NAMES utf8mb4;
USE online_examination;

INSERT INTO utilisateur (id, nom, email, mot_de_passe, role, actif) VALUES
(1, 'Administrateur Plateforme', 'admin@ose.ma',     'pbkdf2$120000$nY+fKmAWmi2eGpsaKnJmwQ==$SdfnaZrbTkUGDPqLsNmqQ2xrYAuVPVTyVLZAN6m7f34=', 'ADMINISTRATEUR', TRUE),
(2, 'Pr. Enseignant Démo',       'prof@ose.ma',      'pbkdf2$120000$5pXKXEd7c+ygwNVIG7hRIg==$FdgSjYD7jdjUH1C6P6Z0Y++AoB8xMyErmdpR82TLBcg=', 'ENSEIGNANT',     TRUE),
(3, 'Étudiant Un',               'etudiant1@ose.ma', 'pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=', 'ETUDIANT',       TRUE),
(4, 'Étudiant Deux',             'etudiant2@ose.ma', 'pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=', 'ETUDIANT',       TRUE),
(5, 'Salma Bennani',             'etudiant3@ose.ma', 'pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=', 'ETUDIANT', TRUE),
(6, 'Youssef El Amrani',         'etudiant4@ose.ma', 'pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=', 'ETUDIANT', TRUE),
(7, 'Nora Tazi',                 'etudiant5@ose.ma', 'pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=', 'ETUDIANT', TRUE),
(8, 'Hamza Idrissi',             'etudiant6@ose.ma', 'pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=', 'ETUDIANT', TRUE),
(9, 'Imane Chraibi',             'etudiant7@ose.ma', 'pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=', 'ETUDIANT', TRUE),
(10, 'Omar Berrada',             'etudiant8@ose.ma', 'pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=', 'ETUDIANT', TRUE);

INSERT INTO question (id, enonce, points, categorie) VALUES
(1, 'Quel mot-clé Java permet de déclarer une constante ?', 2, 'Java'),
(2, 'Quelle interface représente une collection ordonnée avec doublons ?', 2, 'Java'),
(3, 'Quel concept OO permet à une sous-classe de redéfinir une méthode de sa classe mère ?', 2, 'POO'),
(4, 'Quelle classe JDBC permet d''exécuter une requête SQL paramétrée de façon sécurisée ?', 2, 'JDBC'),
(5, 'Quelle instruction SQL permet de lire des données ?', 2, 'SQL');

INSERT INTO choix (texte, est_correct, question_id) VALUES
('const', FALSE, 1), ('final', TRUE, 1), ('static', FALSE, 1), ('volatile', FALSE, 1),
('Set', FALSE, 2), ('Map', FALSE, 2), ('List', TRUE, 2), ('Queue', FALSE, 2),
('Le polymorphisme (redéfinition)', TRUE, 3), ('L''encapsulation', FALSE, 3), ('La surcharge de constructeur', FALSE, 3),
('Statement', FALSE, 4), ('PreparedStatement', TRUE, 4), ('ResultSet', FALSE, 4),
('INSERT', FALSE, 5), ('SELECT', TRUE, 5), ('DELETE', FALSE, 5);

-- Un examen publié (total des points = barème = 10) et un brouillon
INSERT INTO examen (id, titre, duree_minutes, bareme, statut, enseignant_id) VALUES
(1, 'Java avancé - Contrôle 1', 20, 10, 'PUBLIE', 2),
(2, 'Brouillon - Bases de données', 15, 4, 'BROUILLON', 2);

INSERT INTO examen_question (examen_id, question_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5),
(2, 4), (2, 5);

-- ============================================================
-- V2 : questions Vrai/Faux et ouverte, examen mixte programmé et surveillé, copies de démonstration
-- ============================================================
INSERT INTO question (id, enonce, points, categorie, type, reponse_attendue) VALUES
(6, 'En Java, une classe peut hériter de plusieurs classes à la fois.', 1, 'POO', 'VRAI_FAUX', NULL),
(7, 'Une interface Java peut contenir des méthodes « default ».', 1, 'Java', 'VRAI_FAUX', NULL),
(8, 'Expliquez la différence entre la surcharge et la redéfinition d''une méthode, avec un exemple.', 4, 'POO', 'OUVERTE',
    'Surcharge : même nom, liste de paramètres différente, résolue à la compilation. Redéfinition : même signature dans une sous-classe, résolue à l''exécution (polymorphisme).');

INSERT INTO choix (id, texte, est_correct, question_id) VALUES
(18, 'Vrai', FALSE, 6), (19, 'Faux', TRUE, 6),
(20, 'Vrai', TRUE, 7), (21, 'Faux', FALSE, 7);

-- Examen mixte (QCM + Vrai/Faux + question ouverte) : ouvert depuis hier, fermeture dans 30 jours, surveillé
INSERT INTO examen (id, titre, duree_minutes, bareme, statut, enseignant_id, date_ouverture, date_fermeture, surveillance_active) VALUES
(3, 'POO - Examen mixte surveillé', 30, 10, 'PUBLIE', 2,
    DATE_FORMAT(NOW() - INTERVAL 1 DAY, '%Y-%m-%d 08:00:00'), DATE_FORMAT(NOW() + INTERVAL 30 DAY, '%Y-%m-%d 18:00:00'), TRUE),
-- Examen programmé : ouverture dans 7 jours
(4, 'Bases de données - Partiel programmé', 45, 4, 'PUBLIE', 2,
    DATE_FORMAT(NOW() + INTERVAL 7 DAY, '%Y-%m-%d 09:00:00'), DATE_FORMAT(NOW() + INTERVAL 7 DAY, '%Y-%m-%d 11:00:00'), FALSE);

INSERT INTO examen_question (examen_id, question_id) VALUES
(3, 1), (3, 3), (3, 6), (3, 7), (3, 8),
(4, 4), (4, 5);

-- Copies corrigées de l'examen 1 (statistiques, histogramme, question difficile = JDBC)
INSERT INTO tentative (id, debut, fin, statut, etudiant_id, examen_id) VALUES
(1, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY + INTERVAL 14 MINUTE, 'CORRIGEE', 5, 1),
(2, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY + INTERVAL 18 MINUTE, 'CORRIGEE', 6, 1),
(3, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY + INTERVAL 19 MINUTE, 'CORRIGEE', 7, 1),
(4, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY + INTERVAL 20 MINUTE, 'CORRIGEE', 8, 1),
(5, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY + INTERVAL 11 MINUTE, 'CORRIGEE', 9, 1),
(6, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY + INTERVAL 16 MINUTE, 'CORRIGEE', 10, 1),
-- Copie de l'examen mixte en attente de correction manuelle (question ouverte)
(7, NOW() - INTERVAL 1 HOUR, NOW() - INTERVAL 40 MINUTE, 'EN_CORRECTION', 5, 3);

INSERT INTO reponse (tentative_id, question_id, choix_id, reponse_texte, points_obtenus) VALUES
(1, 1, 2, NULL, 2), (1, 2, 7, NULL, 2), (1, 3, 9, NULL, 2), (1, 4, 13, NULL, 2), (1, 5, 16, NULL, 2),
(2, 1, 2, NULL, 2), (2, 2, 7, NULL, 2), (2, 3, 9, NULL, 2), (2, 4, 12, NULL, 0), (2, 5, 16, NULL, 2),
(3, 1, 2, NULL, 2), (3, 2, 5, NULL, 0), (3, 3, 9, NULL, 2), (3, 4, 14, NULL, 0), (3, 5, 16, NULL, 2),
(4, 1, 3, NULL, 0), (4, 2, 7, NULL, 2), (4, 3, 10, NULL, 0), (4, 4, 12, NULL, 0), (4, 5, 16, NULL, 2),
(5, 1, 2, NULL, 2), (5, 2, 7, NULL, 2), (5, 3, 11, NULL, 0), (5, 4, 13, NULL, 2), (5, 5, 16, NULL, 2),
(6, 1, 2, NULL, 2), (6, 2, 6, NULL, 0), (6, 3, 9, NULL, 2), (6, 4, 12, NULL, 0), (6, 5, 15, NULL, 0),
(7, 1, 2, NULL, 2), (7, 3, 9, NULL, 2), (7, 6, 19, NULL, 1), (7, 7, 21, NULL, 0),
(7, 8, NULL, 'La surcharge définit plusieurs méthodes de même nom avec des paramètres différents (ex. print(int) et print(String)). La redéfinition remplace dans une sous-classe une méthode héritée avec la même signature, par exemple toString().', NULL);

INSERT INTO resultat (score, date_calcul, tentative_id) VALUES
(10, NOW() - INTERVAL 3 DAY, 1), (8, NOW() - INTERVAL 3 DAY, 2), (6, NOW() - INTERVAL 3 DAY, 3),
(4, NOW() - INTERVAL 2 DAY, 4), (8, NOW() - INTERVAL 2 DAY, 5), (4, NOW() - INTERVAL 2 DAY, 6),
(5, NOW() - INTERVAL 40 MINUTE, 7);

INSERT INTO evenement_surveillance (tentative_id, type, date_evenement) VALUES
(7, 'CHANGEMENT_ONGLET', NOW() - INTERVAL 55 MINUTE),
(7, 'SORTIE_PLEIN_ECRAN', NOW() - INTERVAL 50 MINUTE);
