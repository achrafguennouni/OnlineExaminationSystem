package ma.ensetm.onlineexam.model;

import static org.junit.jupiter.api.Assertions.*;

import ma.ensetm.onlineexam.exception.AppException;
import org.junit.jupiter.api.Test;

/** Questions Vrai/Faux et ouvertes (V2). */
class QuestionTypesTest {

    @Test
    void vraiFauxValide() {
        Question q = Question.vraiFaux(0, "Java est compilé en bytecode.", 1, "Java", true);
        assertDoesNotThrow(q::verifier);
        assertEquals(TypeQuestion.VRAI_FAUX, q.getType());
        assertEquals(2, q.getChoix().size());
        assertEquals("Vrai", q.getChoixCorrect().orElseThrow().getTexte());
        assertTrue(q.estCorrigeeAutomatiquement());
    }

    @Test
    void vraiFauxAvecAutresChoixRefuse() {
        Question q = new Question(0, "Énoncé", 1, null, TypeQuestion.VRAI_FAUX, null);
        q.ajouterChoix(new Choix("Oui", true));
        q.ajouterChoix(new Choix("Non", false));
        assertThrows(AppException.class, q::verifier);
    }

    @Test
    void questionOuverteSansChoix() {
        Question q = new Question(0, "Expliquez le polymorphisme.", 4, "POO", TypeQuestion.OUVERTE, "Redéfinition...");
        assertDoesNotThrow(q::verifier);
        assertFalse(q.estCorrigeeAutomatiquement());
        q.ajouterChoix(new Choix("a", true));
        assertThrows(AppException.class, q::verifier);
    }

    @Test
    void vueEtudiantSansReponseAttendue() {
        Question q = new Question(1, "Expliquez.", 4, null, TypeQuestion.OUVERTE, "secret");
        assertFalse(q.toMapPourEtudiant().containsKey("reponseAttendue"));
        assertEquals(TypeQuestion.OUVERTE, q.toMapPourEtudiant().get("type"));
        assertEquals("secret", q.toMap().get("reponseAttendue"));
    }

    @Test
    void lectureDuType() {
        assertEquals(TypeQuestion.QCM, TypeQuestion.depuis(null));
        assertEquals(TypeQuestion.VRAI_FAUX, TypeQuestion.depuis("vrai/faux"));
        assertEquals(TypeQuestion.OUVERTE, TypeQuestion.depuis("ouverte"));
        assertThrows(AppException.class, () -> TypeQuestion.depuis("dessin"));
    }
}
