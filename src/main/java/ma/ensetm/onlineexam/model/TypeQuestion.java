package ma.ensetm.onlineexam.model;

/**
 * Types de questions pris en charge.
 * <ul>
 *   <li>QCM : plusieurs choix, une seule bonne réponse, correction automatique (RG08) ;</li>
 *   <li>VRAI_FAUX : deux choix « Vrai » / « Faux », correction automatique ;</li>
 *   <li>OUVERTE : réponse en texte libre, correction manuelle par l'enseignant.</li>
 * </ul>
 */
public enum TypeQuestion {
    QCM("QCM", true),
    VRAI_FAUX("Vrai / Faux", true),
    OUVERTE("Question ouverte", false);

    private final String libelle;
    private final boolean correctionAutomatique;

    TypeQuestion(String libelle, boolean correctionAutomatique) {
        this.libelle = libelle;
        this.correctionAutomatique = correctionAutomatique;
    }

    public String getLibelle() {
        return libelle;
    }

    public boolean estCorrigeAutomatiquement() {
        return correctionAutomatique;
    }

    /** Lecture tolérante (null ou vide = QCM, pour la compatibilité avec la V1). */
    public static TypeQuestion depuis(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return QCM;
        }
        String v = valeur.trim().toUpperCase(java.util.Locale.ROOT).replace('/', '_').replace(' ', '_').replace('-', '_');
        return switch (v) {
            case "QCM" -> QCM;
            case "VRAI_FAUX", "VF", "VRAI_OU_FAUX", "VRAIFAUX" -> VRAI_FAUX;
            case "OUVERTE", "TEXTE", "TEXTE_LIBRE", "LIBRE" -> OUVERTE;
            default -> throw ma.ensetm.onlineexam.exception.AppException.requeteInvalide(
                    "Type de question inconnu : " + valeur + " (QCM, VRAI_FAUX ou OUVERTE).");
        };
    }
}
