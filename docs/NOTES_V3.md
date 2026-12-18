# Version 3 : suppression avec confirmation et suppression en cascade

## Demande

« Quand on supprime un examen, un étudiant ou un enseignant, il doit supprimer avec confirmation, en supprimant ses tentatives. »

## Comportement

| Élément supprimé | Par | Supprimé aussi |
|---|---|---|
| Examen | Enseignant (ses examens) | toutes ses tentatives, avec réponses, résultats/notes, corrections, événements de surveillance ; liens examen-questions |
| Étudiant | Administrateur | toutes ses tentatives (et leurs données) |
| Enseignant | Administrateur | tous ses examens, et toutes les tentatives des étudiants sur ces examens |

Les **questions de la banque ne sont jamais supprimées** (elles peuvent servir dans d'autres examens).
On ne peut toujours pas supprimer son propre compte. « Désactiver » reste disponible pour bloquer un compte sans perdre l'historique.

## Confirmation

- Avant d'afficher la fenêtre, l'application demande au serveur ce qui sera supprimé :
  `GET /api/examens/{id}/impact-suppression` (enseignant) et `GET /api/utilisateurs/{id}/impact-suppression` (administrateur).
- La fenêtre liste les pertes (ex. « 6 tentatives de 6 étudiants », « 3 examens créés par ce compte »).
  S'il y a des données liées, le bouton **Supprimer définitivement** reste grisé tant que la case
  « Je comprends que ces données seront supprimées… » n'est pas cochée.
- Double sécurité côté serveur : `POST …/supprimer` renvoie **409** si des tentatives existent et que la requête ne contient pas `cascade=true`.

Captures : `docs/captures/19_confirmation_suppression_examen.png`, `20_confirmation_suppression_enseignant.png`, `21_confirmation_suppression_mobile.png`.

## Base de données

- La suppression est faite par l'application dans **une seule transaction** (`SuppressionDAO`) : tout est supprimé ou rien.
  Elle fonctionne donc même avant d'exécuter la migration.
- `database/migration_v3.sql` passe en plus les clés étrangères en `ON DELETE CASCADE`
  (`examen.enseignant_id`, `examen_question.examen_id`, `tentative.etudiant_id`, `tentative.examen_id`,
  `reponse.tentative_id`, `resultat.tentative_id`, `evenement_surveillance.tentative_id`), avec des noms de contraintes fixes.
  Il retrouve les anciennes contraintes quel que soit leur nom automatique, conserve les données, et peut être relancé.
  ```bash
  mysql -u root -p < database/migration_v3.sql
  ```
  La dernière requête du script affiche les 7 contraintes avec `DELETE_RULE = CASCADE`.
- Nouvelle installation : `schema.sql` (déjà en V3) puis `data.sql`.

## Tests réalisés (MySQL 8.0)

- `mvn test` : 81 tests JUnit, 0 échec.
- Migration sur une base V2 remplie (7 tentatives, 35 réponses) : données conservées, 7 contraintes en CASCADE, relance sans erreur,
  contraintes identiques à une installation neuve avec `schema.sql`.
- API sur une base V2 **non migrée** : examen avec 6 tentatives refusé sans confirmation (409) puis supprimé avec,
  aucune réponse ni résultat orphelin ; étudiant et enseignant supprimés avec leurs tentatives/examens, questions conservées ;
  un étudiant ne peut pas consulter l'impact (403) ; l'administrateur ne peut pas se supprimer (403).
- Navigateur (Chrome headless) : fenêtres de confirmation examen / enseignant / étudiant, bouton grisé puis actif après la case,
  notification « Examen et 6 tentatives supprimés. », affichage mobile, aucune erreur JavaScript ni CSP.

## Correctif cache navigateur (V3.1)

Symptôme : après la mise à jour, la corbeille affichait seulement « Cet examen possède N tentative(s)… confirmez la suppression »
sans la nouvelle fenêtre. Cause : le navigateur gardait en cache l'ancien `enseignant.js` (V2), qui n'envoie pas `cascade=true`.
Correctif : les fichiers statiques sont servis avec `Cache-Control: no-cache` (revalidation, réponse 304 si inchangés)
et `index.html` charge `js/*.js?v=3` et `css/style.css?v=3`. Pour une prochaine version, incrémenter ce numéro.
