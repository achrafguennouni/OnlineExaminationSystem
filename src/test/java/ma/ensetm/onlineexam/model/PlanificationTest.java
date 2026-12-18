package ma.ensetm.onlineexam.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import ma.ensetm.onlineexam.exception.AppException;
import org.junit.jupiter.api.Test;

/** Programmation des dates d'ouverture / fermeture (V2). */
class PlanificationTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 20, 9, 0);

    private Examen publie(LocalDateTime ouverture, LocalDateTime fermeture) {
        Examen e = new Examen(1, "Examen", 30, 10, StatutExamen.PUBLIE, 2);
        e.planifier(ouverture, fermeture);
        return e;
    }

    @Test
    void fermeturePosterieureALOuverture() {
        Examen e = new Examen(1, "Examen", 30, 10, StatutExamen.BROUILLON, 2);
        assertThrows(AppException.class, () -> e.planifier(T, T));
        assertThrows(AppException.class, () -> e.planifier(T, T.minusHours(1)));
        assertDoesNotThrow(() -> e.planifier(T, T.plusHours(2)));
    }

    @Test
    void etatsAcces() {
        Examen e = publie(T, T.plusHours(2));
        assertEquals("A_VENIR", e.etatAcces(T.minusMinutes(1)));
        assertEquals("OUVERT", e.etatAcces(T));
        assertEquals("OUVERT", e.etatAcces(T.plusMinutes(119)));
        assertEquals("FERME", e.etatAcces(T.plusHours(2)));
        assertEquals("OUVERT", publie(null, null).etatAcces(T));
    }

    @Test
    void etudiantSeulementPendantLaPeriode() {
        Etudiant etu = new Etudiant(3, "E", "e@x.ma", null, true);
        Examen e = publie(T, T.plusHours(2));
        assertFalse(etu.peutPasser(e, T.minusMinutes(5)));
        assertTrue(etu.peutPasser(e, T.plusMinutes(5)));
        assertFalse(etu.peutPasser(e, T.plusHours(3)));
    }

    @Test
    void publicationRefuseeSiFermeturePassee() {
        Examen e = new Examen(1, "Examen", 30, 2, StatutExamen.BROUILLON, 2);
        Question q = new Question(1, "Q", 2, null);
        q.ajouterChoix(new Choix(1, "a", true, 1));
        q.ajouterChoix(new Choix(2, "b", false, 1));
        e.setQuestions(List.of(q));
        e.planifier(LocalDateTime.now().minusDays(2), LocalDateTime.now().minusDays(1));
        assertThrows(AppException.class, e::publier);
    }

    @Test
    void laFermetureLimiteLaTentative() {
        // examen de 60 min commencé à 9 h 30 mais fermé à 10 h : heure limite = 10 h
        Tentative t = Tentative.demarrer(3, 1, 60, T.plusHours(1), T.plusMinutes(30));
        assertEquals(T.plusHours(1), t.heureLimite());
        assertEquals(1800, t.secondesRestantes(T.plusMinutes(30)));
        // sans fermeture : début + durée
        assertEquals(T.plusMinutes(90), Tentative.demarrer(3, 1, 60, null, T.plusMinutes(30)).heureLimite());
    }
}
