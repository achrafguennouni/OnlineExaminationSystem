package ma.ensetm.onlineexam.util;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import ma.ensetm.onlineexam.exception.AppException;
import org.junit.jupiter.api.Test;

class LimiteurTentativesTest {

    @Test
    void blocageApresTropDEchecsPuisDeblocage() {
        LimiteurTentatives l = new LimiteurTentatives(3, Duration.ofMinutes(5));
        Instant t0 = Instant.parse("2026-12-05T10:00:00Z");
        for (int i = 0; i < 3; i++) {
            l.verifier("a@ose.ma", t0);
            l.echec("a@ose.ma", t0);
        }
        AppException e = assertThrows(AppException.class, () -> l.verifier("a@ose.ma", t0.plusSeconds(60)));
        assertEquals(429, e.getStatut());
        assertDoesNotThrow(() -> l.verifier("a@ose.ma", t0.plus(Duration.ofMinutes(6))));
    }

    @Test
    void reussiteRemetLeCompteurAZero() {
        LimiteurTentatives l = new LimiteurTentatives(2, Duration.ofMinutes(5));
        Instant t0 = Instant.now();
        l.echec("b@ose.ma", t0);
        l.reussite("b@ose.ma");
        l.echec("b@ose.ma", t0);
        assertDoesNotThrow(() -> l.verifier("b@ose.ma", t0));
    }
}
