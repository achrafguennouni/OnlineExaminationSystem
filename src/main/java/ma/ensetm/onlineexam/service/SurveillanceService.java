package ma.ensetm.onlineexam.service;

/**
 * Point d'extension pour la surveillance des examens (BF15, RG15, RG16).
 * Implémentations : {@link SurveillanceDesactivee} (aucune surveillance) et {@link SurveillanceNavigateur}
 * (détection des changements d'onglet et des sorties du plein écran, activable examen par examen).
 * Toute implémentation doit informer les étudiants avant l'examen, limiter les données collectées
 * et restreindre leur accès.
 */
public interface SurveillanceService {

    /** Vrai si une surveillance est active pour l'examen donné. */
    boolean estActive(int examenId);

    /** Message d'information à présenter à l'étudiant AVANT le début de l'examen (RG15). */
    String messageInformation(int examenId);
}
