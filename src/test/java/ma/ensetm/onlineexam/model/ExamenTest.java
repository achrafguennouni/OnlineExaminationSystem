package ma.ensetm.onlineexam.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import ma.ensetm.onlineexam.exception.AppException;
import org.junit.jupiter.api.Test;

class ExamenTest {

    private Question question(int id, double points) {
        Question q = new Question(id, "Q" + id, points, null);
        q.ajouterChoix(new Choix(id * 10, "a", true, id));
        q.ajouterChoix(new Choix(id * 10 + 1, "b", false, id));
        return q;
    }

    private Examen brouillon(double bareme) {
        return new Examen(1, "Examen Java", 30, bareme, StatutExamen.BROUILLON, 2);
    }

    @Test
    void publicationRefuseeSansQuestion() { // RG03 / L2 §13.1
        assertThrows(AppException.class, brouillon(10)::publier);
    }

    @Test
    void publicationRefuseeSiBaremeIncoherent() {
        Examen e = brouillon(20);
        e.setQuestions(List.of(question(1, 5), question(2, 5)));
        AppException ex = assertThrows(AppException.class, e::publier);
        assertEquals(400, ex.getStatut());
    }

    @Test
    void publicationReussie() {
        Examen e = brouillon(10);
        e.setQuestions(List.of(question(1, 5), question(2, 5)));
        e.publier();
        assertEquals(StatutExamen.PUBLIE, e.getStatut());
        assertEquals(2, e.getNbQuestions());
    }

    @Test
    void dureeNulleRefusee() { // RG04
        assertThrows(AppException.class, () -> brouillon(10).modifier("Titre", 0, 10));
    }

    @Test
    void examenPublieNonModifiable() {
        Examen e = new Examen(1, "T", 30, 10, StatutExamen.PUBLIE, 2);
        AppException ex = assertThrows(AppException.class, () -> e.modifier("Autre", 40, 10));
        assertEquals(409, ex.getStatut());
    }

    @Test
    void cloture() {
        Examen e = new Examen(1, "T", 30, 10, StatutExamen.PUBLIE, 2);
        e.cloturer();
        assertEquals(StatutExamen.TERMINE, e.getStatut());
        assertThrows(AppException.class, brouillon(10)::cloturer);
    }
}
