package ma.ensetm.onlineexam.service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.ensetm.onlineexam.dao.ExamenDAO;
import ma.ensetm.onlineexam.dao.QuestionDAO;
import ma.ensetm.onlineexam.dao.ResultatDAO;
import ma.ensetm.onlineexam.dao.SurveillanceDAO;
import ma.ensetm.onlineexam.dao.TentativeDAO;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Choix;
import ma.ensetm.onlineexam.model.Enseignant;
import ma.ensetm.onlineexam.model.Etudiant;
import ma.ensetm.onlineexam.model.Examen;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.Reponse;
import ma.ensetm.onlineexam.model.StatutTentative;
import ma.ensetm.onlineexam.model.Tentative;
import ma.ensetm.onlineexam.model.TypeQuestion;

/**
 * BF13 : consultation des résultats selon le rôle (RG11, RG12, BNF09), statistiques (résumé, histogramme
 * des notes, réussite par question) et détail d'une copie (correction manuelle, événements de surveillance).
 */
public class ResultatService {

    private final ResultatDAO resultatDAO;
    private final ExamenDAO examenDAO;
    private final TentativeDAO tentativeDAO;
    private final QuestionDAO questionDAO;
    private final SurveillanceDAO surveillanceDAO;

    public ResultatService() {
        this(new ResultatDAO(), new ExamenDAO());
    }

    public ResultatService(ResultatDAO resultatDAO, ExamenDAO examenDAO) {
        this(resultatDAO, examenDAO, new TentativeDAO(), new QuestionDAO(), new SurveillanceDAO());
    }

    public ResultatService(ResultatDAO resultatDAO, ExamenDAO examenDAO, TentativeDAO tentativeDAO,
                           QuestionDAO questionDAO, SurveillanceDAO surveillanceDAO) {
        this.resultatDAO = resultatDAO;
        this.examenDAO = examenDAO;
        this.tentativeDAO = tentativeDAO;
        this.questionDAO = questionDAO;
        this.surveillanceDAO = surveillanceDAO;
    }

    /**
     * RG11 : un étudiant ne voit que ses propres résultats (identifiant issu de la session).
     * La note d'une copie en attente de correction manuelle n'est pas encore communiquée ; les alertes de
     * surveillance ne sont pas exposées dans cette vue.
     */
    public List<Map<String, Object>> mesResultats(Etudiant etudiant) throws SQLException {
        List<Map<String, Object>> lignes = resultatDAO.listerParEtudiant(etudiant.getId());
        for (Map<String, Object> l : lignes) {
            if (StatutTentative.EN_CORRECTION.name().equals(l.get("statut"))) {
                l.put("score", null);
            }
            l.remove("nbAlertes");
            l.remove("etudiantEmail");
        }
        return lignes;
    }

    /** RG12 : tous les résultats des examens gérés par l'enseignant. */
    public List<Map<String, Object>> resultatsDeMesExamens(Enseignant enseignant) throws SQLException {
        return resultatDAO.listerParEnseignant(enseignant.getId());
    }

    /**
     * Résultats d'un examen précis (si l'enseignant en est responsable) avec statistiques :
     * résumé des notes, histogramme, réussite par question et questions difficiles.
     * Les statistiques de notes portent sur les copies entièrement corrigées.
     */
    public Map<String, Object> resultatsExamen(Enseignant enseignant, int examenId) throws SQLException {
        Examen examen = examenGere(enseignant, examenId);
        List<Map<String, Object>> lignes = resultatDAO.listerParExamen(examenId);
        List<Double> scores = new ArrayList<>();
        int aCorriger = 0;
        int enCours = 0;
        int alertes = 0;
        for (Map<String, Object> l : lignes) {
            String statut = (String) l.get("statut");
            if (StatutTentative.CORRIGEE.name().equals(statut) && l.get("score") != null) {
                scores.add(((Number) l.get("score")).doubleValue());
            } else if (StatutTentative.EN_CORRECTION.name().equals(statut)) {
                aCorriger++;
            } else if (StatutTentative.EN_COURS.name().equals(statut)) {
                enCours++;
            }
            alertes += ((Number) l.get("nbAlertes")).intValue();
        }
        Map<String, Object> resume = StatistiquesCalcul.resume(scores, examen.getBareme());

        Map<String, Object> statistiques = new LinkedHashMap<>();
        statistiques.put("nbTentatives", lignes.size());
        statistiques.put("nbCorrigees", scores.size());
        statistiques.put("nbACorriger", aCorriger);
        statistiques.put("nbEnCours", enCours);
        statistiques.put("nbAlertes", alertes);
        statistiques.put("moyenne", resume.get("moyenne"));
        statistiques.put("mediane", resume.get("mediane"));
        statistiques.put("ecartType", resume.get("ecartType"));
        statistiques.put("min", resume.get("min"));
        statistiques.put("max", resume.get("max"));
        statistiques.put("tauxReussite", resume.get("tauxReussite"));
        statistiques.put("nbAdmis", resume.get("nbAdmis"));

        List<Question> questions = questionDAO.listerParExamen(examenId);
        List<Map<String, Object>> parQuestion = StatistiquesCalcul.parQuestion(questions,
                tentativeDAO.reponsesParTentativeDeLExamen(examenId));
        List<Map<String, Object>> difficiles = new ArrayList<>();
        for (Map<String, Object> q : StatistiquesCalcul.plusDifficiles(parQuestion)) {
            if (Boolean.TRUE.equals(q.get("difficile"))) {
                difficiles.add(q);
            }
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("examen", examen.toMap());
        m.put("statistiques", statistiques);
        m.put("distribution", StatistiquesCalcul.histogramme(scores, examen.getBareme(), nbClasses(examen.getBareme())));
        m.put("statistiquesQuestions", parQuestion);
        m.put("questionsDifficiles", difficiles);
        m.put("seuilDifficile", StatistiquesCalcul.SEUIL_DIFFICILE);
        m.put("resultats", lignes);
        return m;
    }

    /** 10 classes pour un barème sur 10 ou plus (ex. pas de 2 points sur 20), sinon une classe par point. */
    static int nbClasses(double bareme) {
        if (bareme >= 10) {
            return 10;
        }
        return Math.max(1, (int) Math.ceil(bareme));
    }

    /**
     * Détail d'une copie pour l'enseignant responsable : questions (avec bonnes réponses), réponses de
     * l'étudiant, points obtenus, commentaires et événements de surveillance (RG16).
     */
    public Map<String, Object> copiePourEnseignant(Enseignant enseignant, int tentativeId) throws SQLException {
        Tentative t = tentative(tentativeId);
        Examen examen = examenGere(enseignant, t.getExamenId());
        Map<String, Object> m = construireCopie(t, examen, true);
        m.put("evenements", surveillanceDAO.listerParTentative(tentativeId));
        return m;
    }

    /**
     * Détail d'une copie pour son auteur (RG11), une fois la correction terminée : points obtenus et
     * commentaires, sans révéler les bonnes réponses.
     */
    public Map<String, Object> copiePourEtudiant(Etudiant etudiant, int tentativeId) throws SQLException {
        Tentative t = tentative(tentativeId);
        if (t.getEtudiantId() != etudiant.getId()) {
            throw AppException.interdit("Cette copie ne vous appartient pas.");
        }
        if (t.getStatut() != StatutTentative.CORRIGEE) {
            throw AppException.conflit("Votre copie n'est pas encore entièrement corrigée.");
        }
        return construireCopie(t, examenDAO.trouverParId(t.getExamenId()), false);
    }

    private Map<String, Object> construireCopie(Tentative t, Examen examen, boolean vueEnseignant)
            throws SQLException {
        List<Question> questions = questionDAO.listerParExamen(t.getExamenId());
        Map<Integer, Reponse> parQuestion = new HashMap<>();
        for (Reponse r : tentativeDAO.reponsesDe(t.getId())) {
            parQuestion.put(r.getQuestionId(), r);
        }
        List<Map<String, Object>> items = new ArrayList<>();
        int aNoter = 0;
        for (Question q : questions) {
            Reponse r = parQuestion.get(q.getId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("question", vueEnseignant ? q.toMap() : q.toMapPourEtudiant());
            Integer choixId = r == null ? null : r.getChoixId();
            String texte = r == null ? null : r.getReponseTexte();
            item.put("choixId", choixId);
            if (choixId != null) {
                for (Choix c : q.getChoix()) {
                    if (c.getId() == choixId) {
                        item.put("choixTexte", c.getTexte());
                    }
                }
            }
            item.put("reponseTexte", texte);
            Double points;
            if (q.getType() == TypeQuestion.OUVERTE) {
                points = r == null ? null : r.getPointsObtenus();
                boolean ecrit = r != null && r.aUnTexte();
                if (!ecrit && points == null) {
                    points = 0.0; // aucune réponse écrite : 0 point
                }
                boolean enAttente = ecrit && r.getPointsObtenus() == null;
                if (enAttente) {
                    aNoter++;
                }
                item.put("aNoter", enAttente);
            } else {
                boolean correcte = r != null && r.estCorrecte(q);
                points = correcte ? q.getPoints() : 0.0;
                if (vueEnseignant) {
                    item.put("correcte", correcte);
                }
                item.put("aNoter", false);
            }
            item.put("pointsObtenus", points);
            item.put("commentaire", r == null ? null : r.getCommentaire());
            items.add(item);
        }
        Map<String, Object> ligne = resultatDAO.ligneTentative(t.getId());
        if (!vueEnseignant && ligne != null) {
            ligne.remove("nbAlertes");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tentative", ligne);
        m.put("examen", examen.toMap());
        m.put("nbANoter", aNoter);
        m.put("items", items);
        return m;
    }

    private Tentative tentative(int tentativeId) throws SQLException {
        Tentative t = tentativeDAO.trouverParId(tentativeId);
        if (t == null) {
            throw AppException.introuvable("Tentative introuvable.");
        }
        return t;
    }

    private Examen examenGere(Enseignant enseignant, int examenId) throws SQLException {
        Examen examen = examenDAO.trouverParId(examenId);
        if (examen == null) {
            throw AppException.introuvable("Examen introuvable.");
        }
        if (!enseignant.peutGerer(examen)) {
            throw AppException.interdit("Vous ne pouvez consulter que les résultats de vos examens.");
        }
        return examen;
    }
}
