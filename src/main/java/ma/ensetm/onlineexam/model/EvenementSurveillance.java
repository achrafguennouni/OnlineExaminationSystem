package ma.ensetm.onlineexam.model;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Événement de surveillance enregistré pendant une tentative (BF15, RG15, RG16, BNF11).
 * Seules des données minimales sont conservées : le type, l'heure et la tentative concernée.
 */
public class EvenementSurveillance implements Exportable {

    private int id;
    private final int tentativeId;
    private final TypeEvenementSurveillance type;
    private final LocalDateTime dateEvenement;

    public EvenementSurveillance(int id, int tentativeId, TypeEvenementSurveillance type, LocalDateTime dateEvenement) {
        this.id = id;
        this.tentativeId = tentativeId;
        this.type = type;
        this.dateEvenement = dateEvenement;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getTentativeId() { return tentativeId; }
    public TypeEvenementSurveillance getType() { return type; }
    public LocalDateTime getDateEvenement() { return dateEvenement; }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("tentativeId", tentativeId);
        m.put("type", type);
        m.put("libelle", type.getLibelle());
        m.put("date", dateEvenement);
        return m;
    }
}
