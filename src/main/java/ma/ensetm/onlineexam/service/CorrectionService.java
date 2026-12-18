package ma.ensetm.onlineexam.service;

import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import ma.ensetm.onlineexam.dao.ConnexionDB;
import ma.ensetm.onlineexam.dao.QuestionDAO;
import ma.ensetm.onlineexam.dao.ResultatDAO;
import ma.ensetm.onlineexam.dao.TentativeDAO;
import ma.ensetm.onlineexam.dao.ExamenDAO;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Enseignant;
import ma.ensetm.onlineexam.model.Examen;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.Reponse;
import ma.ensetm.onlineexam.model.Resultat;
import ma.ensetm.onlineexam.model.StatutTentative;
import ma.ensetm.onlineexam.model.Tentative;
import ma.ensetm.onlineexam.model.TypeQuestion;
import ma.ensetm.onlineexam.util.Validation;

/**
 * BF11 / BF12 : correction automatique des QCM et des questions Vrai/Faux, calcul du score (L2 §8.4 et §9.1),
 * et correction manuelle des questions ouvertes par l'enseignant.
 * Les bonnes réponses sont toujours lues en base de données, jamais fournies par le navigateur.
 */
public class CorrectionService {

    private static final Object VERROU = new Object();

    private final TentativeDAO tentativeDAO;
    private final QuestionDAO questionDAO;
    private final ResultatDAO resultatDAO;
    private final ExamenDAO examenDAO;

    public CorrectionService() {
        this(new TentativeDAO(), new QuestionDAO(), new ResultatDAO(), new ExamenDAO());
    }

    public CorrectionService(TentativeDAO tentativeDAO, QuestionDAO questionDAO, ResultatDAO resultatDAO) {
        this(tentativeDAO, questionDAO, resultatDAO, new ExamenDAO());
    }

    public CorrectionService(TentativeDAO tentativeDAO, QuestionDAO questionDAO, ResultatDAO resultatDAO,
                             ExamenDAO examenDAO) {
        this.tentativeDAO = tentativeDAO;
        this.questionDAO = questionDAO;
        this.resultatDAO = resultatDAO;
        this.examenDAO = examenDAO;
    }

    /** Calcul pur (sans base de données) : testable unitairement. */
    public double calculerScore(Collection<Question> questions, Collection<Reponse> reponses) {
        return new Resultat(0).calculerScore(questions, reponses);
    }

    /** Corrige une tentative soumise et enregistre le résultat. Idempotent. */
    public Resultat corriger(int tentativeId) throws SQLException {
        synchronized (VERROU) {
            Tentative t = tentativeDAO.trouverParId(tentativeId);
            if (t == null) {
                throw AppException.introuvable("Tentative introuvable.");
            }
            Resultat existant = resultatDAO.trouverParTentative(tentativeId);
            if (existant != null) {
                return existant;
            }
            if (t.getStatut() == StatutTentative.EN_COURS) {
                throw AppException.conflit("La tentative n'est pas encore soumise.");
            }
            List<Question> questions = questionDAO.listerParExamen(t.getExamenId());
            List<Reponse> reponses = tentativeDAO.reponsesDe(tentativeId);
            Resultat resultat = new Resultat(tentativeId);
            resultat.calculerScoreComplet(questions, reponses);
            Map<Integer, Double> pointsAuto = Resultat.pointsAutomatiques(questions, reponses);
            StatutTentative statut = Resultat.correctionManuelleEnAttente(questions, reponses)
                    ? StatutTentative.EN_CORRECTION : StatutTentative.CORRIGEE;
            try {
                resultatDAO.enregistrerResultat(resultat, statut, pointsAuto);
            } catch (SQLException e) {
                if (ConnexionDB.estViolationContrainte(e)) { // corrigée entre-temps par un autre processus
                    Resultat deja = resultatDAO.trouverParTentative(tentativeId);
                    if (deja != null) {
                        return deja;
                    }
                }
                throw e;
            }
            return resultat;
        }
    }

    /**
     * Correction manuelle des questions ouvertes d'une tentative (enseignant responsable de l'examen).
     * Les points doivent être compris entre 0 et les points de la question. Lorsque toutes les réponses
     * écrites sont notées, la tentative passe à CORRIGEE et le score définitif est recalculé.
     *
     * @return le nouveau score et le statut de la tentative
     */
    public Map<String, Object> noter(Enseignant enseignant, int tentativeId, Map<Integer, Double> points,
                                     Map<Integer, String> commentaires) throws SQLException {
        synchronized (VERROU) {
            Tentative t = tentativeDAO.trouverParId(tentativeId);
            if (t == null) {
                throw AppException.introuvable("Tentative introuvable.");
            }
            Examen examen = examenDAO.trouverParId(t.getExamenId());
            if (!enseignant.peutGerer(examen)) { // RG12
                throw AppException.interdit("Vous ne pouvez corriger que les copies de vos examens.");
            }
            if (t.getStatut() != StatutTentative.EN_CORRECTION && t.getStatut() != StatutTentative.CORRIGEE) {
                throw AppException.conflit("Cette tentative n'est pas encore soumise.");
            }
            if (resultatDAO.trouverParTentative(tentativeId) == null) {
                corriger(tentativeId);
            }
            List<Question> questions = questionDAO.listerParExamen(t.getExamenId());
            Map<Integer, Question> parId = new HashMap<>();
            for (Question q : questions) {
                parId.put(q.getId(), q);
            }
            Map<Integer, String> coms = new HashMap<>();
            for (Map.Entry<Integer, Double> e : points.entrySet()) {
                Question q = parId.get(e.getKey());
                if (q == null || q.getType() != TypeQuestion.OUVERTE) {
                    throw AppException.requeteInvalide("Seules les questions ouvertes de l'examen se corrigent manuellement.");
                }
                Double p = e.getValue();
                if (p != null && (p < 0 || p > q.getPoints() + 1e-9)) {
                    throw AppException.requeteInvalide("Les points attribués doivent être compris entre 0 et "
                            + q.getPoints() + " pour la question « " + abreger(q.getEnonce()) + " ».");
                }
                coms.put(e.getKey(), Validation.texteOptionnel(commentaires.get(e.getKey()), "Le commentaire", 2000));
            }
            if (!points.isEmpty()) {
                tentativeDAO.noterReponses(tentativeId, points, coms);
            }
            List<Reponse> reponses = tentativeDAO.reponsesDe(tentativeId);
            Resultat r = new Resultat(tentativeId);
            double score = r.calculerScoreComplet(questions, reponses);
            StatutTentative statut = Resultat.correctionManuelleEnAttente(questions, reponses)
                    ? StatutTentative.EN_CORRECTION : StatutTentative.CORRIGEE;
            resultatDAO.mettreAJourScore(tentativeId, score, statut);
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("tentativeId", tentativeId);
            m.put("score", score);
            m.put("bareme", examen.getBareme());
            m.put("statut", statut);
            return m;
        }
    }

    private static String abreger(String texte) {
        return texte.length() > 60 ? texte.substring(0, 57) + "…" : texte;
    }
}
