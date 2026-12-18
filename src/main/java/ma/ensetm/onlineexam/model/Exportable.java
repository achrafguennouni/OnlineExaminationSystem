package ma.ensetm.onlineexam.model;

import java.util.Map;

/** Objet convertible en structure clé/valeur pour la sérialisation JSON (jamais de données sensibles). */
public interface Exportable {
    Map<String, Object> toMap();
}
