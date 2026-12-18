package ma.ensetm.onlineexam.model;

/** Prépare les examens, gère la banque de questions et consulte les résultats (L1 §4). */
public class Enseignant extends Utilisateur {

    public Enseignant(int id, String nom, String email, String motDePasse, boolean actif) {
        super(id, nom, email, motDePasse, actif);
    }

    @Override
    public Role getRole() {
        return Role.ENSEIGNANT;
    }

    @Override
    public String getEspace() {
        return "enseignant";
    }

    /** RG02 / RG12 : un enseignant ne gère que les examens dont il est responsable. */
    public boolean peutGerer(Examen examen) {
        return examen != null && examen.getEnseignantId() == getId();
    }
}
