package ma.ensetm.onlineexam.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.ensetm.onlineexam.model.Choix;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.Reponse;
import ma.ensetm.onlineexam.model.Resultat;
import ma.ensetm.onlineexam.model.TypeQuestion;
import org.junit.jupiter.api.Test;

/** Statistiques (résumé, histogramme, réussite par question) et correction mixte (V2). */
class StatistiquesCalculTest {

    private Question qcm(int id, double points) {
        Question q = new Question(id, "Q" + id, points, null);
        q.ajouterChoix(new Choix(id * 10, "juste", true, id));
        q.ajouterChoix(new Choix(id * 10 + 1, "faux", false, id));
        return q;
    }

    @Test
    void resumeDesNotes() {
        Map<String, Object> r = StatistiquesCalcul.resume(List.of(4.0, 6.0, 8.0, 10.0), 10);
        assertEquals(7.0, r.get("moyenne"));
        assertEquals(7.0, r.get("mediane"));
        assertEquals(4.0, r.get("min"));
        assertEquals(10.0, r.get("max"));
        assertEquals(75.0, r.get("tauxReussite")); // 6, 8, 10 >= 5
        assertEquals(2.24, r.get("ecartType"));
        assertNull(StatistiquesCalcul.resume(List.of(), 10).get("moyenne"));
    }

    @Test
    void histogrammeSurLeBareme() {
        List<Map<String, Object>> c = StatistiquesCalcul.histogramme(List.of(0.0, 1.9, 2.0, 19.5, 20.0), 20, 10);
        assertEquals(10, c.size());
        assertEquals(2, c.get(0).get("effectif"));  // [0 ; 2[
        assertEquals(1, c.get(1).get("effectif"));  // [2 ; 4[
        assertEquals(2, c.get(9).get("effectif"));  // [18 ; 20] : la note maximale est incluse
        assertEquals("18–20", c.get(9).get("libelle"));
        int total = c.stream().mapToInt(m -> (Integer) m.get("effectif")).sum();
        assertEquals(5, total);
    }

    @Test
    void reussiteParQuestionEtQuestionsDifficiles() {
        Question q1 = qcm(1, 2);
        Question q2 = qcm(2, 2);
        Map<Integer, List<Reponse>> copies = new LinkedHashMap<>();
        copies.put(1, List.of(new Reponse(0, 1, 1, 10, null), new Reponse(0, 1, 2, 21, null)));
        copies.put(2, List.of(new Reponse(0, 2, 1, 10, null)));                 // Q2 sans réponse
        copies.put(3, List.of(new Reponse(0, 3, 1, 11, null), new Reponse(0, 3, 2, 20, null)));
        copies.put(4, List.of(new Reponse(0, 4, 1, 10, null), new Reponse(0, 4, 2, 21, null)));
        List<Map<String, Object>> stats = StatistiquesCalcul.parQuestion(List.of(q1, q2), copies);
        assertEquals(75.0, stats.get(0).get("tauxReussite"));
        assertEquals("FACILE", stats.get(0).get("niveau"));
        assertEquals(25.0, stats.get(1).get("tauxReussite"));
        assertEquals(1, stats.get(1).get("nbSansReponse"));
        assertEquals(Boolean.TRUE, stats.get(1).get("difficile"));
        assertEquals(2, StatistiquesCalcul.plusDifficiles(stats).get(0).get("questionId"));
    }

    @Test
    void questionOuverteNonNoteeExclue() {
        Question o = new Question(5, "Expliquez", 4, null, TypeQuestion.OUVERTE, null);
        Map<Integer, List<Reponse>> copies = new LinkedHashMap<>();
        copies.put(1, List.of(new Reponse(0, 1, 5, null, "texte", null, null)));   // en attente
        copies.put(2, List.of(new Reponse(0, 2, 5, null, "texte", 3.0, null)));    // 3/4 : réussie
        copies.put(3, List.of(new Reponse(0, 3, 5, null, "texte", 1.0, null)));    // 1/4 : échouée
        Map<String, Object> s = StatistiquesCalcul.parQuestion(List.of(o), copies).get(0);
        assertEquals(1, s.get("nbEnAttente"));
        assertEquals(2, s.get("nbEvaluees"));
        assertEquals(50.0, s.get("tauxReussite"));
        assertEquals(2.0, s.get("moyennePoints"));
    }

    @Test
    void correctionMixteAutomatiqueEtManuelle() {
        Question q = qcm(1, 2);
        Question vf = Question.vraiFaux(2, "VF", 1, null, false);
        vf.getChoix().get(0).setId(20); // Vrai
        vf.getChoix().get(1).setId(21); // Faux (bonne réponse)
        Question o = new Question(3, "Expliquez", 4, null, TypeQuestion.OUVERTE, null);
        List<Question> questions = List.of(q, vf, o);
        List<Reponse> avant = List.of(new Reponse(0, 1, 1, 10, null), new Reponse(0, 1, 2, 21, null),
                new Reponse(0, 1, 3, null, "Ma réponse", null, null));
        assertTrue(Resultat.correctionManuelleEnAttente(questions, avant));
        Map<Integer, Double> auto = Resultat.pointsAutomatiques(questions, avant);
        assertEquals(2.0, auto.get(1));
        assertEquals(1.0, auto.get(2));
        assertFalse(auto.containsKey(3));
        assertEquals(3.0, new Resultat(1).calculerScoreComplet(questions, avant));

        List<Reponse> apres = List.of(new Reponse(0, 1, 1, 10, null), new Reponse(0, 1, 2, 21, null),
                new Reponse(0, 1, 3, null, "Ma réponse", 3.5, "Bien"));
        assertFalse(Resultat.correctionManuelleEnAttente(questions, apres));
        assertEquals(6.5, new Resultat(1).calculerScoreComplet(questions, apres));
    }

    @Test
    void nombreDeClasses() {
        assertEquals(10, ResultatService.nbClasses(20));
        assertEquals(4, ResultatService.nbClasses(4));
        assertEquals(1, ResultatService.nbClasses(0));
    }
}
