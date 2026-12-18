package ma.ensetm.onlineexam.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import ma.ensetm.onlineexam.model.Choix;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.Reponse;
import org.junit.jupiter.api.Test;

class CorrectionServiceTest {

    private final CorrectionService service = new CorrectionService();

    /** Question id, points ; choix correct = id*10, choix faux = id*10+1. */
    private Question question(int id, double points) {
        Question q = new Question(id, "Q" + id, points, null);
        q.ajouterChoix(new Choix(id * 10, "juste", true, id));
        q.ajouterChoix(new Choix(id * 10 + 1, "faux", false, id));
        return q;
    }

    private Reponse reponse(int questionId, Integer choixId) {
        return new Reponse(0, 1, questionId, choixId, null);
    }

    @Test
    void reponseCorrecteAttribueLesPoints() { // L2 §13.1
        double score = service.calculerScore(List.of(question(1, 2.5)), List.of(reponse(1, 10)));
        assertEquals(2.5, score);
    }

    @Test
    void reponseFausseOuAbsenteNAttribueRien() {
        List<Question> qs = List.of(question(1, 2), question(2, 3));
        assertEquals(0.0, service.calculerScore(qs, List.of(reponse(1, 11), reponse(2, null))));
        assertEquals(0.0, service.calculerScore(qs, List.of()));
    }

    @Test
    void scoreTotalSurPlusieursQuestions() {
        List<Question> qs = List.of(question(1, 2), question(2, 3), question(3, 5));
        List<Reponse> rs = List.of(reponse(1, 10), reponse(2, 21), reponse(3, 30));
        assertEquals(7.0, service.calculerScore(qs, rs)); // 2 + 0 + 5
    }

    @Test
    void unChoixAppartenantAUneAutreQuestionNeRapporteRien() {
        // Le navigateur envoie le choix « juste » de la question 2 pour la question 1.
        List<Question> qs = List.of(question(1, 4), question(2, 4));
        assertEquals(0.0, service.calculerScore(qs, List.of(reponse(1, 20))));
    }

    @Test
    void reponseSurQuestionHorsExamenIgnoree() {
        assertEquals(0.0, service.calculerScore(List.of(question(1, 4)), List.of(reponse(99, 990))));
    }

    @Test
    void arrondiADeuxDecimales() {
        List<Question> qs = List.of(question(1, 0.1), question(2, 0.2));
        assertEquals(0.3, service.calculerScore(qs, List.of(reponse(1, 10), reponse(2, 20))));
    }
}
