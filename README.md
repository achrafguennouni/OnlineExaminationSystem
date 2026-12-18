# Online Examination System — Livrable L3 (code source Java)

Plateforme web de gestion des examens en ligne : l'administrateur gère les comptes, l'enseignant prépare
examens et questions (saisie manuelle ou import CSV), l'étudiant passe l'examen avec chronomètre, la
correction des QCM et le calcul des scores sont automatiques.

> Projet Java Avancé 2026–2027 — GUENNOUNI Achraf, IBNBRAHIM Mariem  
> ENSET Mohammedia, Université Hassan II de Casablanca  
> Code conforme au **cahier des charges L1** et au **dossier de conception L2** (voir `docs/TRACABILITE_L1_L2.md`).

## Nouveautés de la version 2

Détails, tests réalisés et hypothèses : `docs/NOTES_V2.md` (captures dans `docs/captures/`).

- **Résultats (enseignant)** : la liste déroulante des examens fonctionne de nouveau (bug : `append` recevait un
  tableau au lieu des options) ; le premier examen est sélectionné automatiquement.
- **Types de questions** : QCM (existant), **Vrai/Faux** (correction automatique) et **question ouverte**
  (texte libre, réponse modèle facultative, **correction manuelle** depuis la copie de l'étudiant).
  Une tentative contenant des réponses ouvertes passe au statut `EN_CORRECTION` ; la note n'est visible
  par l'étudiant qu'après correction.
- **Programmation** : date/heure d'ouverture et de fermeture par examen. Hors période, l'examen est affiché
  « À venir » ou « Fermé » et ne peut pas être démarré ; le temps d'une tentative est limité par la fermeture ;
  l'examen est clôturé automatiquement après la fermeture.
- **Surveillance légère** (option par examen) : détection des changements d'onglet et des sorties du plein
  écran, avec consentement de l'étudiant avant le démarrage, compteur d'alertes visible par l'enseignant
  et purge automatique après `surveillance.retention.days` jours (RG15, RG16). Pas de webcam.
- **Statistiques** : moyenne, médiane, écart-type, min/max, taux de réussite, **histogramme des notes**,
  **taux de réussite par question** et liste des **questions difficiles** (< 50 %).
- **Interface** entièrement modernisée (barre latérale, cartes statistiques, tableaux, fenêtres modales,
  notifications, responsive mobile), identique pour les trois rôles.

### Mettre à jour une base existante (V1 → V2)

```bash
mysql -u root -p online_exam < database/migration_v2.sql
```

Le script ajoute les colonnes (`question.type`, `question.reponse_attendue`, `examen.date_ouverture`,
`examen.date_fermeture`, `examen.surveillance_active`, `reponse.points_obtenus`, `reponse.commentaire`…),
la table `evenement_surveillance`, et recalcule les points des réponses déjà corrigées. Pour une nouvelle
installation, `schema.sql` + `data.sql` suffisent (voir ci-dessous).

### Version 3 : suppression avec confirmation et en cascade

- Supprimer un **examen**, un **étudiant** ou un **enseignant** supprime aussi ses tentatives (réponses,
  notes, corrections, événements de surveillance) ; un enseignant supprimé emporte ses examens.
  Les questions de la banque sont conservées.
- Une fenêtre de confirmation indique ce qui sera supprimé (ex. « 6 tentatives de 6 étudiants ») et il faut
  cocher « Je comprends… » pour activer « Supprimer définitivement ». Côté serveur, la suppression d'un élément
  qui a des tentatives est refusée sans le paramètre `cascade=true`.
- Base existante (V2, ou V1 déjà passée en V2) : `mysql -u root -p < database/migration_v3.sql`
  (clés étrangères en `ON DELETE CASCADE`, données conservées). Détails : `docs/NOTES_V3.md`.

## Technologies (imposées par le L1)

| Élément | Choix |
|---|---|
| Langage | Java 17 (POO : héritage, polymorphisme, interfaces, encapsulation, exceptions, collections) |
| Web | Servlets (`javax.servlet` 4.0) côté serveur, HTML/CSS/JavaScript côté navigateur (sans framework) |
| Base de données | MySQL 8 |
| Accès aux données | JDBC pur, requêtes préparées (`PreparedStatement`) |
| Build / exécution | Maven, plugin Jetty (`mvn jetty:run`) ; WAR déployable sur Tomcat 9 |
| Tests | JUnit 5 |
| Versionnement | Git / GitHub (+ CI GitHub Actions) |

## Prérequis

- JDK 17 ou plus récent, Maven 3.8+
- MySQL 8.0.16+ (les contraintes `CHECK` du schéma sont appliquées à partir de cette version)

## Installation et lancement

```bash
# 1. Créer la base et charger les données de démonstration
mysql -u root -p < database/schema.sql
mysql -u root -p < database/data.sql

# 2. Configurer l'accès MySQL (fichier ignoré par Git)
cp src/main/resources/local.properties.example src/main/resources/local.properties
#    puis éditer db.user / db.password
#    (ou utiliser les variables d'environnement DB_URL, DB_USER, DB_PASSWORD)

# 3. Lancer l'application
mvn jetty:run
#    -> http://localhost:8080
```

Pour Tomcat 9 : `mvn package` puis copier `target/online-examination-system.war` dans `webapps/`.

### Comptes de démonstration (`database/data.sql`)

| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | admin@ose.ma | `Admin@12345` |
| Enseignant | prof@ose.ma | `Prof@12345` |
| Étudiant | etudiant1@ose.ma … etudiant8@ose.ma | `Etud@12345` |

Les données de démo contiennent un examen corrigé avec 6 copies (statistiques et histogramme),
un examen mixte surveillé ouvert (QCM + Vrai/Faux + question ouverte, une copie à corriger) et un examen programmé « à venir ».

**Changez ces mots de passe** hors démonstration. Pour générer le hash d'un nouveau mot de passe :
`java -cp target/classes ma.ensetm.onlineexam.util.PasswordUtil MonMotDePasse`

## Structure du projet

```
OnlineExaminationSystem/
├── database/                 schema.sql (L2 §7.1) et data.sql (démo)
├── docs/TRACABILITE_L1_L2.md exigences L1/L2 -> classes
├── src/main/java/ma/ensetm/onlineexam/
│   ├── controller/   AuthServlet, UtilisateurServlet, ExamenServlet, QuestionServlet,
│   │                 TentativeServlet, ResultatServlet (+ BaseServlet)
│   ├── model/        Utilisateur (abstraite) > Administrateur | Enseignant | Etudiant,
│   │                 Examen, Question, Choix, Tentative, Reponse, Resultat
│   ├── dao/          ConnexionDB, UtilisateurDAO, ExamenDAO, QuestionDAO, TentativeDAO, ResultatDAO
│   ├── service/      AuthentificationService, GestionUtilisateurService, ExamenService,
│   │                 QuestionService, ImportService, CorrectionService, ResultatService,
│   │                 SurveillanceService (extension BF15)
│   ├── filter/       SecurityFilter (session, compte actif, CSRF, en-têtes HTTP)
│   ├── listener/     ExpirationListener (soumission automatique à expiration)
│   ├── exception/    AppException
│   └── util/         Validation, PasswordUtil, Json, CsvParser, Config, LimiteurTentatives
├── src/main/webapp/  index.html, css/, js/ (interface par rôle), WEB-INF/web.xml
└── src/test/java/    tests unitaires JUnit 5
```

## Fonctionnement en bref

- **Chronomètre** : début, fin et expiration sont calculés **côté serveur** ; le compte à rebours du navigateur
  n'est qu'informatif. Chaque réponse est sauvegardée immédiatement. À expiration, une tâche planifiée soumet et
  corrige la tentative même si le navigateur est fermé (RG07).
- **Correction** : les bonnes réponses sont lues en base, jamais envoyées au navigateur étudiant. Les points d'une
  question sont attribués si le choix est la bonne réponse ; score = somme des points.
- **Publication d'un examen** : au moins une question, durée > 0 et total des points = barème. Un examen publié
  n'est plus modifiable ; une question utilisée dans un examen publié non plus.
- **Importation CSV** (BF14) : analyse et validation sans écriture en base → aperçu des lignes valides/invalides →
  confirmation de l'enseignant → insertion atomique.

### Format du fichier CSV

UTF-8, séparateur `;` ou `,`, en-tête obligatoire (modèle téléchargeable dans l'application) :

```
enonce;categorie;points;choix1;choix2;choix3;choix4;choix5;choix6;bonne_reponse
"Quel mot-clé Java déclare une constante ?";Java;2;const;final;static;volatile;;;2
```

`bonne_reponse` = numéro (1 à 6) du choix correct. Limites : 1 Mo, 500 lignes.

Format complet (V2, modèle `GET /api/questions/import/modele?format=complet`) : colonnes facultatives
`type` (`QCM`, `VRAI_FAUX`, `OUVERTE`) et `reponse_attendue`. Pour `VRAI_FAUX`, `bonne_reponse` vaut
`vrai` ou `faux` ; pour `OUVERTE`, les choix restent vides. L'ancien format reste accepté (type QCM).

## API REST (JSON)

Toutes les modifications sont des `POST` (formulaire `x-www-form-urlencoded`) avec l'en-tête `X-CSRF-Token`
renvoyé à la connexion. Les rôles sont vérifiés côté serveur.

| Méthode et chemin | Rôle | Rôle de la route |
|---|---|---|
| `POST /api/auth/login` · `POST /api/auth/logout` · `GET /api/auth/me` | tous | session |
| `GET/POST /api/utilisateurs`, `GET /{id}`, `POST /{id}/modifier\|actif\|supprimer` | Admin | comptes (BF02) |
| `GET/POST /api/examens`, `GET /{id}`, `POST /{id}/modifier\|publier\|cloturer\|supprimer` | Enseignant | examens (BF03, BF06) |
| `GET /api/examens` | Étudiant | examens disponibles (BF07) |
| `GET/POST /api/questions`, `GET /{id}`, `/categories`, `POST /{id}/modifier\|supprimer` | Enseignant | banque (BF04, BF05) |
| `POST /api/questions/import/apercu` · `/import/confirmer` · `GET /import/modele` | Enseignant | import CSV (BF14) |
| `POST /api/tentatives/demarrer`, `GET /{id}`, `POST /{id}/repondre\|soumettre` | Étudiant | passage (BF08–BF10) |
| `GET /api/resultats` · `GET /api/resultats/examen/{id}` | Étudiant / Enseignant | résultats (BF13) + statistiques, histogramme, stats par question |
| `POST /api/examens/{id}/planifier` | Enseignant | dates d'ouverture/fermeture (V2) |
| `POST /api/tentatives/{id}/evenement` | Étudiant | événement de surveillance (V2) |
| `GET /api/resultats/tentative/{id}` | Enseignant / Étudiant | copie détaillée (V2) |
| `POST /api/resultats/tentative/{id}/noter` | Enseignant | correction manuelle des questions ouvertes (V2) |

## Paramètres (`src/main/resources/application.properties`)

`exam.max.attempts` (tentatives par étudiant, défaut 1), `exam.grace.seconds` (tolérance réseau, défaut 5),
`auth.max.failures` / `auth.lockout.minutes`, `import.max.lines` / `import.max.bytes`, `db.*`,
`surveillance.enabled` (défaut true) et `surveillance.retention.days` (défaut 90).

Les dates d'ouverture/fermeture sont interprétées dans le fuseau horaire du serveur.

## Tests

```bash
mvn test
```

Les tests couvrent notamment : hachage des mots de passe, compte désactivé, mot de passe incorrect, examen sans
question, durée nulle, barème incohérent, expiration du temps, calcul du score, import CSV invalide, format de
fichier refusé, blocage après essais répétés, et en V2 : types Vrai/Faux et ouvertes, programmation des
dates, statistiques (médiane, histogramme, réussite par question), import CSV complet. Ils n'ont pas besoin de MySQL.

## Limites et extensions

La V2 implémente une surveillance **légère** via le point d'extension `SurveillanceService`
(`SurveillanceNavigateur`) : changements d'onglet et sorties du plein écran uniquement, signalés à
l'enseignant sans bloquer l'étudiant. Webcam, reconnaissance faciale et visioconférence (L1 §8.2) ne sont
toujours pas incluses.
Pour un déploiement en HTTPS, activer le drapeau `secure` du cookie de session dans `web.xml`.

## Publication sur GitHub

Voir `docs/PUBLIER_SUR_GITHUB.md`.
