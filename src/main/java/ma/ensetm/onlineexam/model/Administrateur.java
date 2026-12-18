package ma.ensetm.onlineexam.model;

/** Responsable de la gestion des comptes et des accès (L1 §4). */
public class Administrateur extends Utilisateur {

    public Administrateur(int id, String nom, String email, String motDePasse, boolean actif) {
        super(id, nom, email, motDePasse, actif);
    }

    @Override
    public Role getRole() {
        return Role.ADMINISTRATEUR;
    }

    @Override
    public String getEspace() {
        return "admin";
    }
}
