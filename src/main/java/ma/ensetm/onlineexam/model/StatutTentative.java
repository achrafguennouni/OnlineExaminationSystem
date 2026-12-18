package ma.ensetm.onlineexam.model;

/**
 * Cycle de vie d'une tentative : EN_COURS -> SOUMISE -> CORRIGEE.
 * EN_CORRECTION : la partie automatique (QCM, Vrai/Faux) est corrigée mais des questions ouvertes
 * attendent encore la correction manuelle de l'enseignant.
 */
public enum StatutTentative {
    EN_COURS, SOUMISE, EN_CORRECTION, CORRIGEE
}
