package ma.ensetm.onlineexam.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hachage des mots de passe (L2 §11 : jamais de mot de passe en clair).
 * Algorithme : PBKDF2-HMAC-SHA256 avec sel aléatoire (fourni par le JDK, sans dépendance externe).
 * Format stocké : pbkdf2$iterations$selBase64$hashBase64
 */
public final class PasswordUtil {

    private static final String ALGORITHME = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 120_000;
    private static final int TAILLE_SEL = 16;
    private static final int TAILLE_CLE_BITS = 256;
    private static final SecureRandom ALEA = new SecureRandom();

    private PasswordUtil() {
    }

    public static String hacher(String motDePasse) {
        byte[] sel = new byte[TAILLE_SEL];
        ALEA.nextBytes(sel);
        byte[] hash = deriver(motDePasse.toCharArray(), sel, ITERATIONS, TAILLE_CLE_BITS);
        return "pbkdf2$" + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(sel) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verifier(String motDePasse, String stocke) {
        if (motDePasse == null || stocke == null) {
            return false;
        }
        String[] p = stocke.split("\\$");
        if (p.length != 4 || !"pbkdf2".equals(p[0])) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(p[1]);
            byte[] sel = Base64.getDecoder().decode(p[2]);
            byte[] attendu = Base64.getDecoder().decode(p[3]);
            byte[] calcule = deriver(motDePasse.toCharArray(), sel, iterations, attendu.length * 8);
            return MessageDigest.isEqual(attendu, calcule); // comparaison en temps constant
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] deriver(char[] mdp, byte[] sel, int iterations, int bits) {
        try {
            PBEKeySpec spec = new PBEKeySpec(mdp, sel, iterations, bits);
            return SecretKeyFactory.getInstance(ALGORITHME).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Hachage impossible", e);
        }
    }

    /** Utilitaire : java -cp target/classes ma.ensetm.onlineexam.util.PasswordUtil MonMotDePasse */
    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Usage : PasswordUtil <motDePasse>");
            return;
        }
        System.out.println(hacher(args[0]));
    }
}
