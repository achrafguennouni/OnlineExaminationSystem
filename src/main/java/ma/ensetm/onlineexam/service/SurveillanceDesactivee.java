package ma.ensetm.onlineexam.service;

/** Implémentation V1 : aucune surveillance, aucune capture audio/vidéo, aucune donnée collectée. */
public class SurveillanceDesactivee implements SurveillanceService {

    @Override
    public boolean estActive(int examenId) {
        return false;
    }

    @Override
    public String messageInformation(int examenId) {
        return "Aucune surveillance (audio, vidéo ou comportementale) n'est activée pour cet examen.";
    }
}
