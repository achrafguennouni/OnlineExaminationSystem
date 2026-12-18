package ma.ensetm.onlineexam.model;

import static org.junit.jupiter.api.Assertions.*;

import ma.ensetm.onlineexam.exception.AppException;
import org.junit.jupiter.api.Test;

class QuestionTest {

    private Question valide() {
        Question q = new Question(1, "Capitale du Maroc ?", 2, "Géographie");
        q.ajouterChoix(new Choix(10, "Rabat", true, 1));
        q.ajouterChoix(new Choix(11, "Fès", false, 1));
        return q;
    }

    @Test
    void questionValideEstAcceptee() {
        assertDoesNotThrow(() -> valide().verifier());
    }

    @Test
    void auMoinsDeuxChoix() {
        Question q = new Question(1, "Q ?", 1, null);
        q.ajouterChoix(new Choix("seul", true));
        assertThrows(AppException.class, q::verifier);
    }

    @Test
    void exactementUneBonneReponse() {
        Question aucune = new Question(1, "Q ?", 1, null);
        aucune.ajouterChoix(new Choix("a", false));
        aucune.ajouterChoix(new Choix("b", false));
        assertThrows(AppException.class, aucune::verifier);

        Question deux = new Question(1, "Q ?", 1, null);
        deux.ajouterChoix(new Choix("a", true));
        deux.ajouterChoix(new Choix("b", true));
        assertThrows(AppException.class, deux::verifier);
    }

    @Test
    void enonceVideOuPointsNegatifsRefuses() {
        Question q = valide();
        q.setEnonce(" ");
        assertThrows(AppException.class, q::verifier);
        Question p = valide();
        p.setPoints(-1);
        assertThrows(AppException.class, p::verifier);
    }

    @Test
    void choixDeLaBonneQuestionUniquement() {
        Question q = valide();
        assertTrue(q.estChoixCorrect(10));
        assertFalse(q.estChoixCorrect(11));
        assertFalse(q.estChoixCorrect(999)); // choix d'une autre question
        assertTrue(q.contientChoix(11));
    }

    @Test
    void laVueEtudiantNeRevelePasLaBonneReponse() {
        String vue = ma.ensetm.onlineexam.util.Json.toJson(valide().toMapPourEtudiant());
        assertFalse(vue.contains("estCorrect"));
        assertTrue(ma.ensetm.onlineexam.util.Json.toJson(valide().toMap()).contains("estCorrect"));
    }
}
