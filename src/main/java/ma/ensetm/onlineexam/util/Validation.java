package ma.ensetm.onlineexam.util;

import java.util.regex.Pattern;
import ma.ensetm.onlineexam.exception.AppException;

/**
 * Validation centralisée des données reçues (L2 §11 : contrôler champs obligatoires, durées, barèmes).
 * Toutes les méthodes lèvent une {@link AppException} 400 avec un message explicite.
 */
public final class Validation {

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    /** Limite de DECIMAL(7,2) en base. */
    public static final double MAX_DECIMAL = 99999.99;

    private Validation() {
    }

    public static String texteObligatoire(String valeur, String champ, int longueurMax) {
        if (valeur == null || valeur.isBlank()) {
            throw AppException.requeteInvalide(champ + " est obligatoire.");
        }
        String v = valeur.trim();
        if (v.length() > longueurMax) {
            throw AppException.requeteInvalide(champ + " ne doit pas dépasser " + longueurMax + " caractères.");
        }
        return v;
    }

    public static String texteOptionnel(String valeur, String champ, int longueurMax) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        String v = valeur.trim();
        if (v.length() > longueurMax) {
            throw AppException.requeteInvalide(champ + " ne doit pas dépasser " + longueurMax + " caractères.");
        }
        return v;
    }

    /** Retourne l'email normalisé (minuscules, sans espaces). */
    public static String email(String valeur) {
        String v = texteObligatoire(valeur, "L'adresse email", 150).toLowerCase();
        if (!EMAIL.matcher(v).matches()) {
            throw AppException.requeteInvalide("L'adresse email n'est pas valide.");
        }
        return v;
    }

    /** Politique minimale : 8 caractères, au moins une lettre et un chiffre. */
    public static void motDePasse(String valeur) {
        if (valeur == null || valeur.length() < 8 || valeur.length() > 100) {
            throw AppException.requeteInvalide("Le mot de passe doit contenir entre 8 et 100 caractères.");
        }
        boolean lettre = valeur.chars().anyMatch(Character::isLetter);
        boolean chiffre = valeur.chars().anyMatch(Character::isDigit);
        if (!lettre || !chiffre) {
            throw AppException.requeteInvalide("Le mot de passe doit contenir au moins une lettre et un chiffre.");
        }
    }

    /** RG04 : durée strictement positive. */
    public static int dureeMinutes(int duree) {
        if (duree <= 0 || duree > 1440) {
            throw AppException.requeteInvalide("La durée doit être comprise entre 1 et 1440 minutes.");
        }
        return duree;
    }

    public static double nombreNonNegatif(double valeur, String champ) {
        if (Double.isNaN(valeur) || Double.isInfinite(valeur) || valeur < 0 || valeur > MAX_DECIMAL) {
            throw AppException.requeteInvalide(champ + " doit être un nombre compris entre 0 et " + MAX_DECIMAL + ".");
        }
        return valeur;
    }

    public static int entier(String valeur, String champ) {
        try {
            return Integer.parseInt(valeur == null ? "" : valeur.trim());
        } catch (NumberFormatException e) {
            throw AppException.requeteInvalide(champ + " doit être un nombre entier.");
        }
    }

    /** Accepte la virgule ou le point comme séparateur décimal. */
    public static double decimal(String valeur, String champ) {
        try {
            return Double.parseDouble((valeur == null ? "" : valeur.trim()).replace(',', '.'));
        } catch (NumberFormatException e) {
            throw AppException.requeteInvalide(champ + " doit être un nombre.");
        }
    }

    /**
     * Date et heure facultatives, au format du champ HTML « datetime-local » (2026-12-20T09:30)
     * ou « 2026-12-20 09:30[:00] ». Retourne null si la valeur est vide.
     */
    public static java.time.LocalDateTime dateHeureOptionnelle(String valeur, String champ) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        String v = valeur.trim().replace(' ', 'T');
        if (v.length() == 16) {
            v = v + ":00";
        }
        try {
            return java.time.LocalDateTime.parse(v).withNano(0);
        } catch (java.time.format.DateTimeParseException e) {
            throw AppException.requeteInvalide(champ + " n'est pas une date et heure valide (AAAA-MM-JJ HH:MM).");
        }
    }

    public static boolean booleen(String valeur, String champ) {
        if ("true".equalsIgnoreCase(valeur)) {
            return true;
        }
        if ("false".equalsIgnoreCase(valeur)) {
            return false;
        }
        throw AppException.requeteInvalide(champ + " doit valoir true ou false.");
    }
}
