package ma.ensetm.onlineexam.service;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import ma.ensetm.onlineexam.dao.SuppressionDAO;
import ma.ensetm.onlineexam.dao.UtilisateurDAO;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Role;
import ma.ensetm.onlineexam.model.Utilisateur;
import ma.ensetm.onlineexam.util.PasswordUtil;
import ma.ensetm.onlineexam.util.Validation;

/** BF02 : gestion des comptes par l'administrateur (ajout, modification, suppression, activation). */
public class GestionUtilisateurService {

    private final UtilisateurDAO dao;
    private final SuppressionDAO suppressionDAO = new SuppressionDAO();

    public GestionUtilisateurService() {
        this(new UtilisateurDAO());
    }

    public GestionUtilisateurService(UtilisateurDAO dao) {
        this.dao = dao;
    }

    public List<Utilisateur> lister() throws SQLException {
        List<Utilisateur> liste = dao.lister();
        liste.forEach(Utilisateur::effacerMotDePasse);
        return liste;
    }

    public Utilisateur consulter(int id) throws SQLException {
        Utilisateur u = dao.trouverParId(id);
        if (u == null) {
            throw AppException.introuvable("Utilisateur introuvable.");
        }
        u.effacerMotDePasse();
        return u;
    }

    public Utilisateur creer(String nom, String email, String motDePasse, String roleTexte, boolean actif)
            throws SQLException {
        String nomValide = Validation.texteObligatoire(nom, "Le nom", 100);
        String emailValide = Validation.email(email);
        Validation.motDePasse(motDePasse);
        Role role = lireRole(roleTexte);
        if (dao.emailExiste(emailValide)) {
            throw AppException.conflit("Cette adresse email est déjà utilisée.");
        }
        Utilisateur u = Utilisateur.creer(role, 0, nomValide, emailValide, PasswordUtil.hacher(motDePasse), actif);
        u.setId(dao.inserer(u));
        u.effacerMotDePasse();
        return u;
    }

    /** Si {@code nouveauMotDePasse} est vide, le mot de passe actuel est conservé. */
    public Utilisateur modifier(int acteurId, int id, String nom, String email, String roleTexte,
                                String nouveauMotDePasse) throws SQLException {
        Utilisateur existant = dao.trouverParId(id);
        if (existant == null) {
            throw AppException.introuvable("Utilisateur introuvable.");
        }
        Role role = lireRole(roleTexte);
        if (acteurId == id && role != existant.getRole()) {
            throw AppException.interdit("Vous ne pouvez pas modifier votre propre rôle.");
        }
        String emailValide = Validation.email(email);
        if (dao.emailExistePourAutre(emailValide, id)) {
            throw AppException.conflit("Cette adresse email est déjà utilisée.");
        }
        String hash = existant.getMotDePasse();
        if (nouveauMotDePasse != null && !nouveauMotDePasse.isEmpty()) {
            Validation.motDePasse(nouveauMotDePasse);
            hash = PasswordUtil.hacher(nouveauMotDePasse);
        }
        Utilisateur maj = Utilisateur.creer(role, id, Validation.texteObligatoire(nom, "Le nom", 100),
                emailValide, hash, existant.isActif());
        dao.mettreAJour(maj);
        maj.effacerMotDePasse();
        return maj;
    }

    public void changerActif(int acteurId, int id, boolean actif) throws SQLException {
        if (acteurId == id && !actif) {
            throw AppException.interdit("Vous ne pouvez pas désactiver votre propre compte.");
        }
        consulter(id);
        dao.changerActif(id, actif);
    }

    /** Données qui seront supprimées avec le compte (affichées dans la confirmation). */
    public Map<String, Object> impactSuppression(int id) throws SQLException {
        consulter(id);
        return suppressionDAO.impactUtilisateur(id);
    }

    /**
     * Supprime le compte et, en cascade, ses tentatives (étudiant) ou ses examens avec les tentatives
     * des étudiants (enseignant). Si de telles données existent, la suppression doit avoir été
     * confirmée explicitement (cascadeConfirmee).
     */
    public void supprimer(int acteurId, int id, boolean cascadeConfirmee) throws SQLException {
        if (acteurId == id) {
            throw AppException.interdit("Vous ne pouvez pas supprimer votre propre compte.");
        }
        consulter(id);
        Map<String, Object> impact = suppressionDAO.impactUtilisateur(id);
        int total = 0;
        for (Object v : impact.values()) {
            total += (Integer) v;
        }
        if (total > 0 && !cascadeConfirmee) {
            throw AppException.conflit("Ce compte possède des examens ou des tentatives : "
                    + "confirmez leur suppression avec le compte.");
        }
        suppressionDAO.supprimerUtilisateur(id);
    }

    private Role lireRole(String texte) {
        try {
            return Role.valueOf(texte == null ? "" : texte.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw AppException.requeteInvalide("Rôle invalide (ADMINISTRATEUR, ENSEIGNANT ou ETUDIANT).");
        }
    }
}
