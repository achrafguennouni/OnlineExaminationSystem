-- MySQL dump 10.13  Distrib 8.0.39, for Win64 (x86_64)
--
-- Host: localhost    Database: online_examination
-- ------------------------------------------------------
-- Server version	8.0.39

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `choix`
--

DROP TABLE IF EXISTS `choix`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `choix` (
  `id` int NOT NULL AUTO_INCREMENT,
  `texte` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `est_correct` tinyint(1) NOT NULL DEFAULT '0',
  `question_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `question_id` (`question_id`),
  CONSTRAINT `choix_ibfk_1` FOREIGN KEY (`question_id`) REFERENCES `question` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `choix`
--

LOCK TABLES `choix` WRITE;
/*!40000 ALTER TABLE `choix` DISABLE KEYS */;
INSERT INTO `choix` VALUES (1,'const',0,1),(2,'final',1,1),(3,'static',0,1),(4,'volatile',0,1),(5,'Set',0,2),(6,'Map',0,2),(7,'List',1,2),(8,'Queue',0,2),(9,'Le polymorphisme (redéfinition)',1,3),(10,'L\'encapsulation',0,3),(11,'La surcharge de constructeur',0,3),(12,'Statement',0,4),(13,'PreparedStatement',1,4),(14,'ResultSet',0,4),(15,'INSERT',0,5),(16,'SELECT',1,5),(17,'DELETE',0,5),(18,'Vrai',0,6),(19,'Faux',1,6),(20,'Vrai',1,7),(21,'Faux',0,7);
/*!40000 ALTER TABLE `choix` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `evenement_surveillance`
--

DROP TABLE IF EXISTS `evenement_surveillance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `evenement_surveillance` (
  `id` int NOT NULL AUTO_INCREMENT,
  `tentative_id` int NOT NULL,
  `type` enum('CHANGEMENT_ONGLET','SORTIE_PLEIN_ECRAN') COLLATE utf8mb4_unicode_ci NOT NULL,
  `date_evenement` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_surveillance_tentative` (`tentative_id`),
  CONSTRAINT `fk_surveillance_tentative` FOREIGN KEY (`tentative_id`) REFERENCES `tentative` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `evenement_surveillance`
--

LOCK TABLES `evenement_surveillance` WRITE;
/*!40000 ALTER TABLE `evenement_surveillance` DISABLE KEYS */;
INSERT INTO `evenement_surveillance` VALUES (1,7,'CHANGEMENT_ONGLET','2026-12-14 19:33:28'),(2,7,'SORTIE_PLEIN_ECRAN','2026-12-14 19:38:28');
/*!40000 ALTER TABLE `evenement_surveillance` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `examen`
--

DROP TABLE IF EXISTS `examen`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `examen` (
  `id` int NOT NULL AUTO_INCREMENT,
  `titre` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `duree_minutes` int NOT NULL,
  `bareme` decimal(7,2) NOT NULL,
  `statut` enum('BROUILLON','PUBLIE','TERMINE') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'BROUILLON',
  `enseignant_id` int NOT NULL,
  `date_ouverture` datetime DEFAULT NULL,
  `date_fermeture` datetime DEFAULT NULL,
  `surveillance_active` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `fk_examen_enseignant` (`enseignant_id`),
  CONSTRAINT `fk_examen_enseignant` FOREIGN KEY (`enseignant_id`) REFERENCES `utilisateur` (`id`) ON DELETE CASCADE,
  CONSTRAINT `examen_chk_1` CHECK ((`duree_minutes` > 0)),
  CONSTRAINT `examen_chk_2` CHECK ((`bareme` >= 0)),
  CONSTRAINT `examen_chk_3` CHECK (((`date_fermeture` is null) or (`date_ouverture` is null) or (`date_fermeture` > `date_ouverture`)))
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `examen`
--

LOCK TABLES `examen` WRITE;
/*!40000 ALTER TABLE `examen` DISABLE KEYS */;
INSERT INTO `examen` VALUES (1,'Java avancé - Contrôle 1',20,10.00,'PUBLIE',2,NULL,NULL,0),(2,'Brouillon - Bases de données',15,4.00,'BROUILLON',2,NULL,NULL,0),(3,'POO - Examen mixte surveillé',30,10.00,'PUBLIE',2,'2026-12-13 08:00:00','2027-01-13 18:00:00',1),(4,'Bases de données - Partiel programmé',45,4.00,'PUBLIE',2,'2026-12-21 09:00:00','2026-12-21 11:00:00',0);
/*!40000 ALTER TABLE `examen` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `examen_question`
--

DROP TABLE IF EXISTS `examen_question`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `examen_question` (
  `examen_id` int NOT NULL,
  `question_id` int NOT NULL,
  PRIMARY KEY (`examen_id`,`question_id`),
  KEY `question_id` (`question_id`),
  CONSTRAINT `examen_question_ibfk_1` FOREIGN KEY (`question_id`) REFERENCES `question` (`id`),
  CONSTRAINT `fk_eq_examen` FOREIGN KEY (`examen_id`) REFERENCES `examen` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `examen_question`
--

LOCK TABLES `examen_question` WRITE;
/*!40000 ALTER TABLE `examen_question` DISABLE KEYS */;
INSERT INTO `examen_question` VALUES (1,1),(3,1),(1,2),(1,3),(3,3),(1,4),(2,4),(4,4),(1,5),(2,5),(4,5),(3,6),(3,7),(3,8);
/*!40000 ALTER TABLE `examen_question` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `question`
--

DROP TABLE IF EXISTS `question`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `question` (
  `id` int NOT NULL AUTO_INCREMENT,
  `enonce` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `points` decimal(7,2) NOT NULL,
  `categorie` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `type` enum('QCM','VRAI_FAUX','OUVERTE') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'QCM',
  `reponse_attendue` text COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`id`),
  CONSTRAINT `question_chk_1` CHECK ((`points` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `question`
--

LOCK TABLES `question` WRITE;
/*!40000 ALTER TABLE `question` DISABLE KEYS */;
INSERT INTO `question` VALUES (1,'Quel mot-clé Java permet de déclarer une constante ?',2.00,'Java','QCM',NULL),(2,'Quelle interface représente une collection ordonnée avec doublons ?',2.00,'Java','QCM',NULL),(3,'Quel concept OO permet à une sous-classe de redéfinir une méthode de sa classe mère ?',2.00,'POO','QCM',NULL),(4,'Quelle classe JDBC permet d\'exécuter une requête SQL paramétrée de façon sécurisée ?',2.00,'JDBC','QCM',NULL),(5,'Quelle instruction SQL permet de lire des données ?',2.00,'SQL','QCM',NULL),(6,'En Java, une classe peut hériter de plusieurs classes à la fois.',1.00,'POO','VRAI_FAUX',NULL),(7,'Une interface Java peut contenir des méthodes « default ».',1.00,'Java','VRAI_FAUX',NULL),(8,'Expliquez la différence entre la surcharge et la redéfinition d\'une méthode, avec un exemple.',4.00,'POO','OUVERTE','Surcharge : même nom, liste de paramètres différente, résolue à la compilation. Redéfinition : même signature dans une sous-classe, résolue à l\'exécution (polymorphisme).');
/*!40000 ALTER TABLE `question` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reponse`
--

DROP TABLE IF EXISTS `reponse`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reponse` (
  `id` int NOT NULL AUTO_INCREMENT,
  `tentative_id` int NOT NULL,
  `question_id` int NOT NULL,
  `choix_id` int DEFAULT NULL,
  `reponse_texte` text COLLATE utf8mb4_unicode_ci,
  `points_obtenus` decimal(7,2) DEFAULT NULL,
  `commentaire` text COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`id`),
  UNIQUE KEY `tentative_id` (`tentative_id`,`question_id`),
  KEY `question_id` (`question_id`),
  KEY `choix_id` (`choix_id`),
  CONSTRAINT `fk_reponse_tentative` FOREIGN KEY (`tentative_id`) REFERENCES `tentative` (`id`) ON DELETE CASCADE,
  CONSTRAINT `reponse_ibfk_1` FOREIGN KEY (`question_id`) REFERENCES `question` (`id`),
  CONSTRAINT `reponse_ibfk_2` FOREIGN KEY (`choix_id`) REFERENCES `choix` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=36 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reponse`
--

LOCK TABLES `reponse` WRITE;
/*!40000 ALTER TABLE `reponse` DISABLE KEYS */;
INSERT INTO `reponse` VALUES (1,1,1,2,NULL,2.00,NULL),(2,1,2,7,NULL,2.00,NULL),(3,1,3,9,NULL,2.00,NULL),(4,1,4,13,NULL,2.00,NULL),(5,1,5,16,NULL,2.00,NULL),(6,2,1,2,NULL,2.00,NULL),(7,2,2,7,NULL,2.00,NULL),(8,2,3,9,NULL,2.00,NULL),(9,2,4,12,NULL,0.00,NULL),(10,2,5,16,NULL,2.00,NULL),(11,3,1,2,NULL,2.00,NULL),(12,3,2,5,NULL,0.00,NULL),(13,3,3,9,NULL,2.00,NULL),(14,3,4,14,NULL,0.00,NULL),(15,3,5,16,NULL,2.00,NULL),(16,4,1,3,NULL,0.00,NULL),(17,4,2,7,NULL,2.00,NULL),(18,4,3,10,NULL,0.00,NULL),(19,4,4,12,NULL,0.00,NULL),(20,4,5,16,NULL,2.00,NULL),(21,5,1,2,NULL,2.00,NULL),(22,5,2,7,NULL,2.00,NULL),(23,5,3,11,NULL,0.00,NULL),(24,5,4,13,NULL,2.00,NULL),(25,5,5,16,NULL,2.00,NULL),(26,6,1,2,NULL,2.00,NULL),(27,6,2,6,NULL,0.00,NULL),(28,6,3,9,NULL,2.00,NULL),(29,6,4,12,NULL,0.00,NULL),(30,6,5,15,NULL,0.00,NULL),(31,7,1,2,NULL,2.00,NULL),(32,7,3,9,NULL,2.00,NULL),(33,7,6,19,NULL,1.00,NULL),(34,7,7,21,NULL,0.00,NULL),(35,7,8,NULL,'La surcharge définit plusieurs méthodes de même nom avec des paramètres différents (ex. print(int) et print(String)). La redéfinition remplace dans une sous-classe une méthode héritée avec la même signature, par exemple toString().',NULL,NULL);
/*!40000 ALTER TABLE `reponse` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `resultat`
--

DROP TABLE IF EXISTS `resultat`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `resultat` (
  `id` int NOT NULL AUTO_INCREMENT,
  `score` decimal(7,2) NOT NULL,
  `date_calcul` datetime NOT NULL,
  `tentative_id` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `tentative_id` (`tentative_id`),
  CONSTRAINT `fk_resultat_tentative` FOREIGN KEY (`tentative_id`) REFERENCES `tentative` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `resultat`
--

LOCK TABLES `resultat` WRITE;
/*!40000 ALTER TABLE `resultat` DISABLE KEYS */;
INSERT INTO `resultat` VALUES (1,10.00,'2026-12-11 20:28:28',1),(2,8.00,'2026-12-11 20:28:28',2),(3,6.00,'2026-12-11 20:28:28',3),(4,4.00,'2026-12-12 20:28:28',4),(5,8.00,'2026-12-12 20:28:28',5),(6,4.00,'2026-12-12 20:28:28',6),(7,5.00,'2026-12-14 19:48:28',7);
/*!40000 ALTER TABLE `resultat` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tentative`
--

DROP TABLE IF EXISTS `tentative`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tentative` (
  `id` int NOT NULL AUTO_INCREMENT,
  `debut` datetime NOT NULL,
  `fin` datetime DEFAULT NULL,
  `statut` enum('EN_COURS','SOUMISE','EN_CORRECTION','CORRIGEE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `etudiant_id` int NOT NULL,
  `examen_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_tentative_etudiant` (`etudiant_id`),
  KEY `fk_tentative_examen` (`examen_id`),
  CONSTRAINT `fk_tentative_etudiant` FOREIGN KEY (`etudiant_id`) REFERENCES `utilisateur` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_tentative_examen` FOREIGN KEY (`examen_id`) REFERENCES `examen` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tentative`
--

LOCK TABLES `tentative` WRITE;
/*!40000 ALTER TABLE `tentative` DISABLE KEYS */;
INSERT INTO `tentative` VALUES (1,'2026-12-11 20:28:28','2026-12-11 20:42:28','CORRIGEE',5,1),(2,'2026-12-11 20:28:28','2026-12-11 20:46:28','CORRIGEE',6,1),(3,'2026-12-11 20:28:28','2026-12-11 20:47:28','CORRIGEE',7,1),(4,'2026-12-12 20:28:28','2026-12-12 20:48:28','CORRIGEE',8,1),(5,'2026-12-12 20:28:28','2026-12-12 20:39:28','CORRIGEE',9,1),(6,'2026-12-12 20:28:28','2026-12-12 20:44:28','CORRIGEE',10,1),(7,'2026-12-14 19:28:28','2026-12-14 19:48:28','EN_CORRECTION',5,3);
/*!40000 ALTER TABLE `tentative` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `utilisateur`
--

DROP TABLE IF EXISTS `utilisateur`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `utilisateur` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nom` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `mot_de_passe` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `role` enum('ADMINISTRATEUR','ENSEIGNANT','ETUDIANT') COLLATE utf8mb4_unicode_ci NOT NULL,
  `actif` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `utilisateur`
--

LOCK TABLES `utilisateur` WRITE;
/*!40000 ALTER TABLE `utilisateur` DISABLE KEYS */;
INSERT INTO `utilisateur` VALUES (1,'Administrateur Plateforme','admin@ose.ma','pbkdf2$120000$nY+fKmAWmi2eGpsaKnJmwQ==$SdfnaZrbTkUGDPqLsNmqQ2xrYAuVPVTyVLZAN6m7f34=','ADMINISTRATEUR',1),(2,'Pr. Enseignant Démo','prof@ose.ma','pbkdf2$120000$5pXKXEd7c+ygwNVIG7hRIg==$FdgSjYD7jdjUH1C6P6Z0Y++AoB8xMyErmdpR82TLBcg=','ENSEIGNANT',1),(3,'Étudiant Un','etudiant1@ose.ma','pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=','ETUDIANT',1),(4,'Étudiant Deux','etudiant2@ose.ma','pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=','ETUDIANT',1),(5,'Salma Bennani','etudiant3@ose.ma','pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=','ETUDIANT',1),(6,'Youssef El Amrani','etudiant4@ose.ma','pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=','ETUDIANT',1),(7,'Nora Tazi','etudiant5@ose.ma','pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=','ETUDIANT',1),(8,'Hamza Idrissi','etudiant6@ose.ma','pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=','ETUDIANT',1),(9,'Imane Chraibi','etudiant7@ose.ma','pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=','ETUDIANT',1),(10,'Omar Berrada','etudiant8@ose.ma','pbkdf2$120000$MYz502gwARwxFVrO2sALxQ==$MJOfDVDscyEZYouSUQ8eVpxF1BZyPG1B555TAluUI/0=','ETUDIANT',1);
/*!40000 ALTER TABLE `utilisateur` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-14 20:28:43
