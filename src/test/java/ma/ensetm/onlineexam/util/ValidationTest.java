package ma.ensetm.onlineexam.util;

import static org.junit.jupiter.api.Assertions.*;

import ma.ensetm.onlineexam.exception.AppException;
import org.junit.jupiter.api.Test;

class ValidationTest {

    @Test
    void emailValideEstNormalise() {
        assertEquals("a.b@ose.ma", Validation.email("  A.B@OSE.ma "));
    }

    @Test
    void emailInvalideEstRefuse() {
        assertThrows(AppException.class, () -> Validation.email("pas-un-email"));
        assertThrows(AppException.class, () -> Validation.email(""));
    }

    @Test
    void dureeZeroOuNegativeEstRefusee() { // L2 §13.1 : « Durée égale à zéro »
        assertThrows(AppException.class, () -> Validation.dureeMinutes(0));
        assertThrows(AppException.class, () -> Validation.dureeMinutes(-5));
        assertEquals(30, Validation.dureeMinutes(30));
    }

    @Test
    void baremeNegatifEstRefuse() {
        assertThrows(AppException.class, () -> Validation.nombreNonNegatif(-1, "Le barème"));
        assertThrows(AppException.class, () -> Validation.nombreNonNegatif(Double.NaN, "Le barème"));
        assertEquals(20.0, Validation.nombreNonNegatif(20, "Le barème"));
    }

    @Test
    void motDePasseFaibleEstRefuse() {
        assertThrows(AppException.class, () -> Validation.motDePasse("court1"));
        assertThrows(AppException.class, () -> Validation.motDePasse("uniquementlettres"));
        assertThrows(AppException.class, () -> Validation.motDePasse("12345678"));
        assertDoesNotThrow(() -> Validation.motDePasse("Robuste123"));
    }

    @Test
    void decimalAccepteLaVirgule() {
        assertEquals(2.5, Validation.decimal("2,5", "Points"));
        assertThrows(AppException.class, () -> Validation.decimal("abc", "Points"));
    }

    @Test
    void texteObligatoireRefuseVideEtTropLong() {
        assertThrows(AppException.class, () -> Validation.texteObligatoire("  ", "Le titre", 10));
        assertThrows(AppException.class, () -> Validation.texteObligatoire("x".repeat(11), "Le titre", 10));
        assertEquals("ok", Validation.texteObligatoire(" ok ", "Le titre", 10));
    }

    @Test
    void dateHeureOptionnelle() {
        assertNull(Validation.dateHeureOptionnelle("", "La date"));
        assertEquals(java.time.LocalDateTime.of(2026, 12, 20, 9, 30), Validation.dateHeureOptionnelle("2026-12-20T09:30", "La date"));
        assertEquals(java.time.LocalDateTime.of(2026, 12, 20, 9, 30, 15), Validation.dateHeureOptionnelle("2026-12-20 09:30:15", "La date"));
        assertThrows(ma.ensetm.onlineexam.exception.AppException.class, () -> Validation.dateHeureOptionnelle("20/12/2026", "La date"));
    }
}
