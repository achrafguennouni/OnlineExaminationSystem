# Version 2 : résumé des modifications, installation et tests

## Ce qui a changé

| Demande | Réalisation |
|---|---|
| Bouton **Résultats** (enseignant) | Cause : `select.append(option, examens.map(...))` insérait le tableau sous forme de texte, donc aucune option. Corrigé (même défaut corrigé sur le filtre de catégories). Le premier examen est sélectionné automatiquement. |
| Questions **ouvertes** | Saisie d'un énoncé + réponse modèle facultative. L'étudiant répond dans une zone de texte (sauvegarde automatique). L'enseignant note chaque réponse (0 à points max) avec un commentaire depuis la copie. Statut `EN_CORRECTION` tant que tout n'est pas noté. |
| Questions **Vrai/Faux** | Type dédié, correction automatique (stocké comme deux choix « Vrai » / « Faux »). |
| **Surveillance** | Option par examen. Avant de commencer, l'étudiant est informé et donne son accord ; l'examen passe en plein écran. Changements d'onglet et sorties du plein écran enregistrés en base (`evenement_surveillance`), compteur d'alertes dans la liste des copies et détail dans la copie. Purge après 90 jours. |
| **Programmation** | Dates/heures d'ouverture et de fermeture à la création, à la modification ou via « Programmer » (même après publication). Statut « À venir / Ouvert / Fermé » côté étudiant, refus serveur hors période, durée d'une tentative limitée à la fermeture, clôture automatique de l'examen. |
| **Statistiques par question** | Taux de réussite de chaque question (barres avec repère 50 %), niveau Difficile (< 50 %), Moyenne (< 75 %), Facile, et liste des questions difficiles. |
| **Graphiques** | Histogramme des notes (infobulle au survol), cartes : copies, moyenne, médiane, écart-type, min/max, taux de réussite, copies à corriger. |
| **Interface** | Nouveau design (barre latérale, cartes, tableaux, modales, notifications, confirmations, états vides, chargement), responsive, même style pour Admin, Enseignant et Étudiant. Aucun script ni style inline (la politique CSP existante est conservée). |

Aucune fonctionnalité existante n'a été supprimée (comptes, banque, import CSV, publication, chronomètre serveur, soumission automatique, sécurité CSRF/sessions).

## Base de données

- **Nouvelle installation** :
  ```bash
  mysql -u root -p < database/schema.sql
  mysql -u root -p < database/data.sql
  ```
- **Base V1 existante** (garde les données) :
  ```bash
  mysql -u root -p online_exam < database/migration_v2.sql
  ```
- Puis `cp src/main/resources/local.properties.example src/main/resources/local.properties`, renseigner le mot de passe MySQL, et `mvn jetty:run` → http://localhost:8080

Comptes de démo : `prof@ose.ma` / `Prof@12345`, `etudiant1@ose.ma` … `etudiant8@ose.ma` / `Etud@12345`, `admin@ose.ma` / `Admin@12345`.

## Tests réalisés

- `mvn test` : **81 tests JUnit, 0 échec** (dont nouveaux tests : types de questions, programmation, statistiques, import CSV complet, validation des dates).
- Tests d'API contre MySQL 8 réel : **47/47** (statistiques et histogramme, création des 3 types, examen programmé et surveillé, dates invalides refusées, examen « à venir » refusé à l'étudiant, bonnes réponses jamais envoyées à l'étudiant, enregistrement des événements, correction manuelle et note finale, accès interdits entre rôles, limitation par la date de fermeture).
- Migration V1 → V2 testée sur une copie de base V1 avec des tentatives existantes.
- Tests navigateur (Chrome, Playwright) : **25/25** parcours (connexion des 3 rôles, création de questions, examen programmé, publication, passage complet avec surveillance, correction, résultats, mobile), sans erreur JavaScript ni violation CSP. Captures dans `docs/captures/`.

## Hypothèses retenues

- Serveur et utilisateurs dans le même fuseau horaire (dates enregistrées en heure locale du serveur).
- Une question est « réussie » si l'étudiant obtient au moins 50 % de ses points ; une réponse vide compte comme un échec ; les réponses ouvertes non notées sont exclues du calcul.
- Taux de réussite de l'examen : note ≥ barème / 2. L'histogramme ne prend que les copies entièrement corrigées.
- La surveillance signale sans bloquer ni annuler l'examen ; la décision reste à l'enseignant.
- Le L1/L2 classait la surveillance en extension future : elle est ajoutée ici sous forme légère, désactivable (`surveillance.enabled=false`).
