package ma.ensetm.onlineexam.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PasswordUtilTest {

    @Test
    void motDePasseCorrectEstAccepte() {
        String hash = PasswordUtil.hacher("Secret123");
        assertTrue(PasswordUtil.verifier("Secret123", hash));
    }

    @Test
    void motDePasseIncorrectEstRefuse() {
        String hash = PasswordUtil.hacher("Secret123");
        assertFalse(PasswordUtil.verifier("secret123", hash));
    }

    @Test
    void lHashNeContientPasLeMotDePasseEnClair() {
        String hash = PasswordUtil.hacher("Secret123");
        assertFalse(hash.contains("Secret123"));
        assertTrue(hash.startsWith("pbkdf2$"));
    }

    @Test
    void deuxHachagesDuMemeMotDePasseDifferent() {
        assertNotEquals(PasswordUtil.hacher("Secret123"), PasswordUtil.hacher("Secret123"));
    }

    @Test
    void formatInvalideEstRefuse() {
        assertFalse(PasswordUtil.verifier("x", "n'importe quoi"));
        assertFalse(PasswordUtil.verifier("x", null));
        assertFalse(PasswordUtil.verifier(null, PasswordUtil.hacher("x")));
    }
}
