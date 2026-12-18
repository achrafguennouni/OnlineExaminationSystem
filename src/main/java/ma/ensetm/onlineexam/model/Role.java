package ma.ensetm.onlineexam.model;

/** Rôles de la plateforme (L1 §4). Les noms correspondent à l'ENUM SQL. */
public enum Role {
    ADMINISTRATEUR("Administrateur"),
    ENSEIGNANT("Enseignant"),
    ETUDIANT("Étudiant");

    private final String libelle;

    Role(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
