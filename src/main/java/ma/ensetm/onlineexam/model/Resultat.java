package ma.ensetm.onlineexam.model;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Score calculé après la soumission d'une tentative (BF12). */
public class Resultat implements Exportable {

    private int id;
    private double score;
    private LocalDateTime dateCalcul;
    private int tentativeId;

    public Resultat(int id, double score, LocalDateTime dateCalcul, int tentativeId) {
        this.id = id;
        this.score = score;
        this.dateCalcul = dateCalcul;
        this.tentativeId = tentativeId;
    }

    public Resultat(int tentativeId) {
        this(0, 0, null, tentativeId);
    }

    /**
     * L2 §9.1 : algorithme de correction QCM (RG08, RG09).
     * Les points d'une question sont attribués si la réponse est entièrement correcte ;
     * pas de points partiels ni de pénalités en V1.
     */
    public double calculerScore(Collection<Question> questions, Collection<Reponse> reponses) {
        Map<Integer, Question> parId = new HashMap<>();
        for (Question q : questions) {
            parId.put(q.getId(), q);
        }
        double total = 0;
        for (Reponse r : reponses) {
            Question q = parId.get(r.getQuestionId());
            if (q != null && r.estCorrecte(q)) {
                total += q.getPoints();
            }
        }
        this.score = Math.round(total * 100.0) / 100.0;
        this.dateCalcul = LocalDateTime.now();
        return this.score;
    }

    /**
     * Correction automatique question par question : points obtenus pour chaque réponse à une question
     * QCM ou Vrai/Faux (la totalité des points si la réponse est correcte, 0 sinon).
     * Les questions ouvertes ne sont pas concernées (correction manuelle).
     */
    public static Map<Integer, Double> pointsAutomatiques(Collection<Question> questions, Collection<Reponse> reponses) {
        Map<Integer, Question> parId = new HashMap<>();
        for (Question q : questions) {
            parId.put(q.getId(), q);
        }
        Map<Integer, Double> points = new HashMap<>();
        for (Reponse r : reponses) {
            Question q = parId.get(r.getQuestionId());
            if (q != null && q.estCorrigeeAutomatiquement()) {
                points.put(q.getId(), r.estCorrecte(q) ? q.getPoints() : 0.0);
            }
        }
        return points;
    }

    /** Vrai si au moins une réponse écrite à une question ouverte n'a pas encore été notée par l'enseignant. */
    public static boolean correctionManuelleEnAttente(Collection<Question> questions, Collection<Reponse> reponses) {
        Map<Integer, Question> parId = new HashMap<>();
        for (Question q : questions) {
            parId.put(q.getId(), q);
        }
        for (Reponse r : reponses) {
            Question q = parId.get(r.getQuestionId());
            if (q != null && !q.estCorrigeeAutomatiquement() && r.aUnTexte() && r.getPointsObtenus() == null) {
                return true;
            }
        }
        return false;
    }

    /**
     * Score complet : partie automatique (recalculée depuis les choix en base) + points attribués
     * manuellement aux questions ouvertes (plafonnés aux points de la question).
     */
    public double calculerScoreComplet(Collection<Question> questions, Collection<Reponse> reponses) {
        Map<Integer, Question> parId = new HashMap<>();
        for (Question q : questions) {
            parId.put(q.getId(), q);
        }
        double total = calculerScore(questions, reponses);
        for (Reponse r : reponses) {
            Question q = parId.get(r.getQuestionId());
            if (q != null && !q.estCorrigeeAutomatiquement() && r.getPointsObtenus() != null) {
                total += Math.max(0, Math.min(q.getPoints(), r.getPointsObtenus()));
            }
        }
        this.score = Math.round(total * 100.0) / 100.0;
        this.dateCalcul = LocalDateTime.now();
        return this.score;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public double getScore() { return score; }
    public LocalDateTime getDateCalcul() { return dateCalcul; }
    public int getTentativeId() { return tentativeId; }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("score", score);
        m.put("dateCalcul", dateCalcul);
        m.put("tentativeId", tentativeId);
        return m;
    }
}
