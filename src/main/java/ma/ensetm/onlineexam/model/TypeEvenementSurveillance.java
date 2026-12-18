package ma.ensetm.onlineexam.model;

/** Événements relevés par l'extension de surveillance (BF15) : aucune image, aucun son. */
public enum TypeEvenementSurveillance {
    CHANGEMENT_ONGLET("Changement d'onglet / fenêtre masquée"),
    SORTIE_PLEIN_ECRAN("Sortie du plein écran");

    private final String libelle;

    TypeEvenementSurveillance(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
