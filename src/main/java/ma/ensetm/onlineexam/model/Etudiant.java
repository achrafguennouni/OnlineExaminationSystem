package ma.ensetm.onlineexam.model;

/** Passe les examens et consulte ses propres résultats (L1 §4). */
public class Etudiant extends Utilisateur {

    public Etudiant(int id, String nom, String email, String motDePasse, boolean actif) {
        super(id, nom, email, motDePasse, actif);
    }

    @Override
    public Role getRole() {
        return Role.ETUDIANT;
    }

    @Override
    public String getEspace() {
        return "etudiant";
    }

    /**
     * RG05 : un étudiant ne passe que les examens auxquels il est autorisé.
     * En V1 (modalités d'autorisation à confirmer, cf. L2 annexe) : examen publié et compte actif.
     */
    public boolean peutPasser(Examen examen) {
        return isActif() && examen != null && examen.getStatut() == StatutExamen.PUBLIE;
    }

    /** RG05 + planification : l'examen doit en plus être dans sa période d'ouverture. */
    public boolean peutPasser(Examen examen, java.time.LocalDateTime maintenant) {
        return peutPasser(examen) && examen.estOuvert(maintenant);
    }
}
