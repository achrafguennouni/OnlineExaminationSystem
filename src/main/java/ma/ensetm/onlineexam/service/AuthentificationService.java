package ma.ensetm.onlineexam.service;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import ma.ensetm.onlineexam.dao.UtilisateurDAO;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Utilisateur;
import ma.ensetm.onlineexam.util.Config;
import ma.ensetm.onlineexam.util.LimiteurTentatives;
import ma.ensetm.onlineexam.util.PasswordUtil;

/** BF01 / BNF02 : vérifie l'identité avant tout accès (L2 §8.1). */
public class AuthentificationService {

    private static final LimiteurTentatives LIMITEUR = new LimiteurTentatives(
            Config.getInt("auth.max.failures", 5), Duration.ofMinutes(Config.getInt("auth.lockout.minutes", 5)));
    /** Hash factice : égalise le temps de réponse quand l'email n'existe pas. */
    private static final String HASH_FACTICE = PasswordUtil.hacher("facticeFactice1");

    private final UtilisateurDAO utilisateurDAO;

    public AuthentificationService() {
        this(new UtilisateurDAO());
    }

    public AuthentificationService(UtilisateurDAO utilisateurDAO) {
        this.utilisateurDAO = utilisateurDAO;
    }

    public Utilisateur authentifier(String email, String motDePasse) throws SQLException {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isEmpty()) {
            throw AppException.requeteInvalide("L'email et le mot de passe sont obligatoires.");
        }
        String cle = email.trim().toLowerCase();
        LIMITEUR.verifier(cle, Instant.now());

        Utilisateur u = utilisateurDAO.trouverParEmail(cle);
        if (u == null) {
            PasswordUtil.verifier(motDePasse, HASH_FACTICE);
            LIMITEUR.echec(cle, Instant.now());
            throw AppException.nonAuthentifie("Identifiants invalides.");
        }
        if (!u.verifierMotDePasse(motDePasse)) {
            LIMITEUR.echec(cle, Instant.now());
            throw AppException.nonAuthentifie("Identifiants invalides.");
        }
        if (!u.isActif()) { // RG01 / L2 §8.1 : compte désactivé => accès refusé
            throw AppException.interdit("Ce compte est désactivé. Contactez l'administrateur.");
        }
        LIMITEUR.reussite(cle);
        u.effacerMotDePasse();
        return u;
    }
}
