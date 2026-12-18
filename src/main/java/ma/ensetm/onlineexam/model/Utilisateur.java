package ma.ensetm.onlineexam.model;

import java.util.LinkedHashMap;
import java.util.Map;
import ma.ensetm.onlineexam.util.PasswordUtil;

/**
 * Classe mère abstraite des utilisateurs (L2 §6). Spécialisée par Administrateur, Enseignant et Etudiant.
 * Le mot de passe n'est jamais conservé en clair : seul le hash est stocké.
 */
public abstract class Utilisateur implements Exportable, java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String nom;
    private String email;
    private String motDePasse; // hash PBKDF2
    private boolean actif;

    protected Utilisateur(int id, String nom, String email, String motDePasse, boolean actif) {
        this.id = id;
        this.nom = nom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.actif = actif;
    }

    /** Fabrique : instancie la bonne spécialisation selon le rôle (polymorphisme). */
    public static Utilisateur creer(Role role, int id, String nom, String email, String motDePasse, boolean actif) {
        return switch (role) {
            case ADMINISTRATEUR -> new Administrateur(id, nom, email, motDePasse, actif);
            case ENSEIGNANT -> new Enseignant(id, nom, email, motDePasse, actif);
            case ETUDIANT -> new Etudiant(id, nom, email, motDePasse, actif);
        };
    }

    public abstract Role getRole();

    /** Route de l'espace d'accueil du rôle (redirection après connexion). */
    public abstract String getEspace();

    public boolean verifierMotDePasse(String saisi) {
        return PasswordUtil.verifier(saisi, motDePasse);
    }

    /** L2 : seConnecter() — réussit si le mot de passe est correct et le compte actif (RG01). */
    public boolean seConnecter(String motDePasseSaisi) {
        return actif && verifierMotDePasse(motDePasseSaisi);
    }

    /** Supprime le hash de la mémoire une fois l'authentification terminée. */
    public void effacerMotDePasse() {
        this.motDePasse = null;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("nom", nom);
        m.put("email", email);
        m.put("role", getRole());
        m.put("roleLibelle", getRole().getLibelle());
        m.put("actif", actif);
        return m; // le mot de passe n'est jamais exporté
    }
}
