package ma.ensetm.onlineexam.service;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.ensetm.onlineexam.dao.ExamenDAO;
import ma.ensetm.onlineexam.model.Examen;
import ma.ensetm.onlineexam.util.Config;

/**
 * Extension de surveillance légère (BF15) : le navigateur signale les changements d'onglet et les sorties
 * du plein écran. Aucune image, aucun son, aucune donnée de l'ordinateur n'est collectée (BNF11).
 * Elle est activée examen par examen par l'enseignant, et globalement par « surveillance.enabled ».
 */
public class SurveillanceNavigateur implements SurveillanceService {

    private static final Logger LOG = Logger.getLogger(SurveillanceNavigateur.class.getName());

    public static final String MESSAGE_ACTIVE = "Cet examen est surveillé : l'examen se déroule en plein écran, "
            + "et chaque changement d'onglet ou de fenêtre ainsi que chaque sortie du plein écran sont enregistrés "
            + "(type d'événement et heure uniquement) et visibles par votre enseignant. Aucune image, aucun son "
            + "et aucune autre donnée de votre ordinateur ne sont collectés.";
    public static final String MESSAGE_INACTIVE =
            "Aucune surveillance (audio, vidéo ou comportementale) n'est activée pour cet examen.";

    private final ExamenDAO examenDAO;

    public SurveillanceNavigateur() {
        this(new ExamenDAO());
    }

    public SurveillanceNavigateur(ExamenDAO examenDAO) {
        this.examenDAO = examenDAO;
    }

    public static boolean extensionActivee() {
        return Config.getBoolean("surveillance.enabled", true);
    }

    @Override
    public boolean estActive(int examenId) {
        if (!extensionActivee()) {
            return false;
        }
        try {
            Examen e = examenDAO.trouverParId(examenId);
            return e != null && e.isSurveillanceActive();
        } catch (SQLException ex) {
            LOG.log(Level.WARNING, "Lecture de la surveillance impossible : " + ex.getMessage());
            return false;
        }
    }

    @Override
    public String messageInformation(int examenId) {
        return estActive(examenId) ? MESSAGE_ACTIVE : MESSAGE_INACTIVE;
    }
}
