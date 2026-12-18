package ma.ensetm.onlineexam.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import ma.ensetm.onlineexam.exception.AppException;
import org.junit.jupiter.api.Test;

class TentativeTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 12, 5, 10, 0, 0);

    private Tentative tentative() {
        return Tentative.demarrer(3, 1, 30, DEBUT); // examen de 30 minutes
    }

    @Test
    void heureLimiteEstDebutPlusDuree() { // RG06
        assertEquals(DEBUT.plusMinutes(30), tentative().heureLimite());
    }

    @Test
    void expirationExactementALHeureLimite() { // RG07
        Tentative t = tentative();
        assertFalse(t.estExpiree(DEBUT.plusMinutes(29).plusSeconds(59)));
        assertTrue(t.estExpiree(DEBUT.plusMinutes(30)));
    }

    @Test
    void toleranceReseau() {
        Tentative t = tentative();
        assertFalse(t.estExpireeAvecTolerance(DEBUT.plusMinutes(30).plusSeconds(3), 5));
        assertTrue(t.estExpireeAvecTolerance(DEBUT.plusMinutes(30).plusSeconds(6), 5));
    }

    @Test
    void secondesRestantes() {
        Tentative t = tentative();
        assertEquals(1800, t.secondesRestantes(DEBUT));
        assertEquals(60, t.secondesRestantes(DEBUT.plusMinutes(29)));
        assertEquals(0, t.secondesRestantes(DEBUT.plusHours(2)));
    }

    @Test
    void laFinNeDepasseJamaisLHeureLimite() {
        Tentative t = tentative();
        t.soumettre(DEBUT.plusHours(1));
        assertEquals(DEBUT.plusMinutes(30), t.getFin());
        assertEquals(StatutTentative.SOUMISE, t.getStatut());
    }

    @Test
    void soumissionAnticipeeEnregistreLHeureReelle() {
        Tentative t = tentative();
        t.soumettre(DEBUT.plusMinutes(12));
        assertEquals(DEBUT.plusMinutes(12), t.getFin());
    }

    @Test
    void doubleSoumissionRefusee() {
        Tentative t = tentative();
        t.soumettre(DEBUT.plusMinutes(1));
        assertThrows(AppException.class, () -> t.soumettre(DEBUT.plusMinutes(2)));
    }
}
