package ma.ensetm.onlineexam.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.Reponse;
import ma.ensetm.onlineexam.model.TypeQuestion;

/**
 * Calculs statistiques purs (sans base de données, testables unitairement) :
 * résumé des notes, histogramme des notes et statistiques par question
 * (taux de réussite, identification des questions difficiles).
 */
public final class StatistiquesCalcul {

    /** Une question est « difficile » si son taux de réussite est strictement inférieur à ce seuil (%). */
    public static final double SEUIL_DIFFICILE = 50.0;
    /** Une question est « facile » si son taux de réussite est supérieur ou égal à ce seuil (%). */
    public static final double SEUIL_FACILE = 75.0;

    private StatistiquesCalcul() {
    }

    private static double arrondi(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /** Moyenne, médiane, écart-type, min, max et taux de réussite (note >= moitié du barème). */
    public static Map<String, Object> resume(List<Double> scores, double bareme) {
        Map<String, Object> m = new LinkedHashMap<>();
        int n = scores.size();
        m.put("nbNotes", n);
        if (n == 0) {
            m.put("moyenne", null);
            m.put("mediane", null);
            m.put("ecartType", null);
            m.put("min", null);
            m.put("max", null);
            m.put("tauxReussite", null);
            m.put("nbAdmis", 0);
            return m;
        }
        List<Double> tries = new ArrayList<>(scores);
        Collections.sort(tries);
        double somme = 0;
        for (double s : tries) {
            somme += s;
        }
        double moyenne = somme / n;
        double variance = 0;
        for (double s : tries) {
            variance += (s - moyenne) * (s - moyenne);
        }
        variance /= n;
        double mediane = n % 2 == 1 ? tries.get(n / 2) : (tries.get(n / 2 - 1) + tries.get(n / 2)) / 2.0;
        long admis = tries.stream().filter(s -> s + 1e-9 >= bareme / 2.0).count();
        m.put("moyenne", arrondi(moyenne));
        m.put("mediane", arrondi(mediane));
        m.put("ecartType", arrondi(Math.sqrt(variance)));
        m.put("min", arrondi(tries.get(0)));
        m.put("max", arrondi(tries.get(n - 1)));
        m.put("tauxReussite", arrondi(100.0 * admis / n));
        m.put("nbAdmis", admis);
        return m;
    }

    /**
     * Histogramme des notes : {@code nbClasses} intervalles égaux de 0 au barème. Le dernier intervalle est
     * fermé à droite (une note égale au barème y est comptée). Chaque classe : min, max, libelle, effectif.
     */
    public static List<Map<String, Object>> histogramme(List<Double> scores, double bareme, int nbClasses) {
        int k = Math.max(1, nbClasses);
        double haut = bareme > 0 ? bareme : Math.max(1, scores.stream().mapToDouble(Double::doubleValue).max().orElse(1));
        double pas = haut / k;
        int[] effectifs = new int[k];
        for (double s : scores) {
            int i = (int) Math.floor(s / pas);
            if (i >= k) {
                i = k - 1;
            }
            if (i < 0) {
                i = 0;
            }
            effectifs[i]++;
        }
        List<Map<String, Object>> classes = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            Map<String, Object> c = new LinkedHashMap<>();
            double min = arrondi(i * pas);
            double max = arrondi((i + 1) * pas);
            c.put("min", min);
            c.put("max", max);
            c.put("libelle", formater(min) + (i == k - 1 ? "–" : "–<") + formater(max));
            c.put("effectif", effectifs[i]);
            classes.add(c);
        }
        return classes;
    }

    private static String formater(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v).replace('.', ',');
    }

    /**
     * Statistiques par question sur les tentatives corrigées (entièrement ou partiellement).
     * Une question est réussie si l'étudiant obtient au moins la moitié de ses points
     * (pour un QCM ou un Vrai/Faux : bonne réponse). Une absence de réponse compte comme un échec.
     * Les réponses ouvertes non encore notées sont exclues du calcul (« en attente »).
     *
     * @param reponsesParTentative réponses de chaque tentative prise en compte (clé = id de tentative)
     */
    public static List<Map<String, Object>> parQuestion(List<Question> questions,
                                                        Map<Integer, ? extends Collection<Reponse>> reponsesParTentative) {
        List<Map<String, Object>> liste = new ArrayList<>();
        for (Question q : questions) {
            int evaluees = 0;
            int reussites = 0;
            int sansReponse = 0;
            int enAttente = 0;
            double sommePoints = 0;
            for (Collection<Reponse> reponses : reponsesParTentative.values()) {
                Reponse r = null;
                for (Reponse x : reponses) {
                    if (x.getQuestionId() == q.getId()) {
                        r = x;
                        break;
                    }
                }
                boolean repondu = r != null && (q.getType() == TypeQuestion.OUVERTE ? r.aUnTexte() : r.getChoixId() != null);
                double points;
                if (!repondu) {
                    sansReponse++;
                    points = 0;
                } else if (q.getType() == TypeQuestion.OUVERTE) {
                    if (r.getPointsObtenus() == null) {
                        enAttente++;
                        continue;
                    }
                    points = r.getPointsObtenus();
                } else {
                    points = r.estCorrecte(q) ? q.getPoints() : 0;
                }
                evaluees++;
                sommePoints += points;
                boolean reussie = q.getPoints() <= 0
                        ? (q.getType() == TypeQuestion.OUVERTE || r.estCorrecte(q))
                        : points + 1e-9 >= q.getPoints() / 2.0;
                if (repondu && reussie) {
                    reussites++;
                }
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("questionId", q.getId());
            m.put("enonce", q.getEnonce());
            m.put("type", q.getType());
            m.put("typeLibelle", q.getType().getLibelle());
            m.put("points", q.getPoints());
            m.put("nbEvaluees", evaluees);
            m.put("nbReussites", reussites);
            m.put("nbSansReponse", sansReponse);
            m.put("nbEnAttente", enAttente);
            Double taux = evaluees == 0 ? null : arrondi(100.0 * reussites / evaluees);
            m.put("tauxReussite", taux);
            m.put("moyennePoints", evaluees == 0 ? null : arrondi(sommePoints / evaluees));
            String niveau = taux == null ? "NON_EVALUEE"
                    : taux < SEUIL_DIFFICILE ? "DIFFICILE" : taux < SEUIL_FACILE ? "MOYENNE" : "FACILE";
            m.put("niveau", niveau);
            m.put("difficile", "DIFFICILE".equals(niveau));
            liste.add(m);
        }
        return liste;
    }

    /** Questions classées de la plus difficile à la plus facile (taux de réussite croissant). */
    public static List<Map<String, Object>> plusDifficiles(List<Map<String, Object>> parQuestion) {
        List<Map<String, Object>> tries = new ArrayList<>();
        for (Map<String, Object> m : parQuestion) {
            if (m.get("tauxReussite") != null) {
                tries.add(m);
            }
        }
        tries.sort(java.util.Comparator.comparingDouble(m -> ((Number) m.get("tauxReussite")).doubleValue()));
        return tries;
    }
}
