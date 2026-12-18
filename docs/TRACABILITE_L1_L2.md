# Traçabilité L1 / L2 → code source (L3)

## Besoins fonctionnels (L1 §5)

| Réf. | Fonctionnalité | Implémentation |
|------|----------------|----------------|
| BF01 | Authentification | `AuthServlet`, `AuthentificationService`, `SecurityFilter`, écran de connexion (`app.js`) |
| BF02 | Gestion des utilisateurs | `UtilisateurServlet`, `GestionUtilisateurService`, `UtilisateurDAO`, `admin.js` |
| BF03 | Gestion des examens | `ExamenServlet`, `ExamenService`, `ExamenDAO`, `Examen`, `enseignant.js` (onglet *Mes examens*) |
| BF04 | Gestion des questions | `QuestionServlet`, `QuestionService`, `QuestionDAO`, `Question`, `Choix` |
| BF05 | Banque de questions | Table `question` indépendante des examens ; liaison N-N `examen_question` ; filtres catégorie / mot-clé |
| BF06 | Configuration des examens | Durée, barème, questions : `Examen.modifier()`, `ExamenService.creerExamen/modifierExamen` |
| BF07 | Consultation des examens | `ExamenService.listerExamensDisponibles`, `etudiant.js` |
| BF08 | Passage des examens | `TentativeServlet`, `ExamenService.demarrerTentative`, `passerExamen()` (`etudiant.js`) |
| BF09 | Chronomètre | `Tentative.heureLimite/secondesRestantes` (serveur) + compte à rebours informatif (navigateur) |
| BF10 | Soumission | `ExamenService.soumettreTentative` (manuelle) et `ExpirationListener` (automatique) |
| BF11 | Correction automatique | `CorrectionService.corriger`, `Resultat.calculerScore` |
| BF12 | Calcul des scores | `Resultat.calculerScore` (somme des points des réponses correctes) |
| BF13 | Gestion des résultats | `ResultatServlet`, `ResultatService`, `ResultatDAO` |
| BF14 | Importation de fichiers | `ImportService`, `CsvParser`, `RapportImport`, `QuestionServlet` (aperçu puis confirmation) |
| BF15 | Surveillance (extension) | Interface `SurveillanceService` + `SurveillanceDesactivee` : **non activée en V1** (L1 §8.2) |

## Besoins non fonctionnels (L1 §6)

| Réf. | Critère | Mesure dans le code |
|------|---------|---------------------|
| BNF01/02 | Sécurité, authentification | PBKDF2 (`PasswordUtil`), sessions HttpOnly, jeton CSRF, limiteur d'essais (`LimiteurTentatives`), filtre `SecurityFilter` |
| BNF03 | Performance | Requêtes préparées, chargement des choix en une requête, index PK/UNIQUE du schéma |
| BNF04 | Fiabilité | Sauvegarde de chaque réponse à la volée, transactions JDBC, soumission atomique (`marquerSoumise`), reprise des tentatives non corrigées |
| BNF05 | Ergonomie | Interface unique, onglets par rôle, messages d'erreur explicites |
| BNF06 | Disponibilité | Tâche planifiée indépendante du navigateur ; reprise d'une tentative après rechargement |
| BNF07 | Maintenabilité | Couches `controller / service / dao / model / util`, tests unitaires |
| BNF08 | Portabilité | Java 17, Maven, WAR standard (Jetty, Tomcat 9) |
| BNF09 | Confidentialité | Contrôle du rôle côté serveur dans chaque contrôleur ; filtre SQL sur l'étudiant ; bonnes réponses jamais envoyées aux étudiants |
| BNF10 | Intégrité | Examen publié non modifiable ; question utilisée non modifiable/supprimable ; contrôle choix ↔ question côté Java |
| BNF11 | Vie privée | Aucune donnée de surveillance collectée en V1 ; message d'information prévu (`SurveillanceService`) |

## Règles de gestion (L1 §9)

| Réf. | Règle | Où |
|------|-------|----|
| RG01 | Un compte pour accéder | `SecurityFilter`, `AuthentificationService` |
| RG02 | Seul l'enseignant gère ses examens | `Enseignant.peutGerer`, `ExamenService.chargerExamenGere` |
| RG03 | Un examen contient au moins une question | `Examen.publier()` |
| RG04 | Durée déterminée (> 0) | `Validation.dureeMinutes`, `CHECK` SQL, `Examen.publier()` |
| RG05 | Examens autorisés uniquement | `Etudiant.peutPasser` (examen publié, compte actif) |
| RG06 | Chronomètre au démarrage | `Tentative.demarrer`, `TentativeDAO.creerTentative` |
| RG07 | Soumission automatique à l'expiration | `ExpirationListener`, `ExamenService.soumettreTentativesExpirees`, contrôles à chaque accès |
| RG08 | Correction des QCM | `CorrectionService` |
| RG09 | Score = réponses correctes × barème | `Resultat.calculerScore` ; cohérence barème = Σ points vérifiée à la publication |
| RG10 | Tentatives et résultats enregistrés | Tables `tentative`, `reponse`, `resultat` |
| RG11 | Étudiant : ses résultats uniquement | `ResultatService.mesResultats` (id issu de la session) |
| RG12 | Enseignant : résultats de ses examens | `ResultatService.resultatsExamen` / `resultatsDeMesExamens` |
| RG13 | Fichier importé validé | `ImportService.verifierFichier` + validation ligne par ligne |
| RG14 | Lignes invalides signalées, données intactes | `RapportImport` ; aucune écriture avant confirmation ; insertion atomique |
| RG15/16 | Surveillance annoncée et protégée | Extension non active en V1 ; point d'extension prévu |

## Conception L2

| Élément L2 | Code |
|-----------|------|
| Arborescence §4 | `controller/ model/ dao/ service/ util/` (+ `filter/`, `listener/`, `exception/`) ; `WebContent` → `src/main/webapp` (convention Maven) |
| Diagramme de classes §6 | `Utilisateur` (abstraite) ← `Administrateur`, `Enseignant`, `Etudiant` ; `Examen`, `Question`, `Choix`, `Tentative`, `Reponse`, `Resultat` |
| Schéma SQL §7 | `database/schema.sql` (identique au L2) |
| Séquences §8.1 à §8.4 | `AuthentificationService.authentifier`, `ExamenService.creerExamen`, `demarrerTentative` / `soumettreTentative`, `CorrectionService.corriger` + `ResultatDAO.enregistrerResultat` |
| Algorithmes §9.1, §9.2 | `Resultat.calculerScore`, `ExamenService.soumettreAutomatiquement` |
| Écrans §10 | `webapp/js/*.js` : connexion, admin, enseignant (examens, questions, import, résultats), étudiant (disponibles, passage, résultats) |
| Sécurité §11 | Voir BNF01/02/09/10 ci-dessus |
| Tests §13.1 | `src/test/java` : mot de passe incorrect, compte désactivé, examen sans question, durée nulle, import invalide, temps écoulé, réponse correcte… |

## Choix d'implémentation (écarts mineurs avec le texte L2)

- `role` et `statut` sont des **énumérations Java** (`Role`, `StatutExamen`, `StatutTentative`) qui correspondent aux `ENUM` SQL (typage plus sûr que `String`).
- QCM à **réponse unique** : le schéma L2 ne prévoit qu'un `choix_id` par `(tentative, question)`.
- La **cohérence barème = somme des points** est vérifiée à la publication, pour que le score `Σ points` ait une signification claire par rapport au barème.
- Points laissés ouverts en L2 (annexe), fixés par défaut et paramétrables dans `application.properties` :
  nombre de tentatives par étudiant (`exam.max.attempts=1`) ; autorisation d'accès = examen publié.
