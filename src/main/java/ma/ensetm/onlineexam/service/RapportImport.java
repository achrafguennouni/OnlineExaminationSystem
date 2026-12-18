package ma.ensetm.onlineexam.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.ensetm.onlineexam.model.Exportable;
import ma.ensetm.onlineexam.model.Question;

/** Résultat de l'analyse d'un fichier de questions : questions valides et lignes en erreur (RG13, RG14). */
public class RapportImport implements Exportable {

    /** Une ligne du fichier rejetée, avec la raison. */
    public record ErreurLigne(int ligne, String message) {
    }

    private final List<Question> valides = new ArrayList<>();
    private final List<ErreurLigne> erreurs = new ArrayList<>();
    private int totalLignes;

    void ajouterValide(Question q) {
        valides.add(q);
    }

    void ajouterErreur(int ligne, String message) {
        erreurs.add(new ErreurLigne(ligne, message));
    }

    void setTotalLignes(int totalLignes) {
        this.totalLignes = totalLignes;
    }

    public List<Question> getValides() { return valides; }
    public List<ErreurLigne> getErreurs() { return erreurs; }
    public int getTotalLignes() { return totalLignes; }

    @Override
    public Map<String, Object> toMap() {
        List<Map<String, Object>> liste = new ArrayList<>();
        for (ErreurLigne e : erreurs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ligne", e.ligne());
            m.put("message", e.message());
            liste.add(m);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalLignes", totalLignes);
        m.put("nbValides", valides.size());
        m.put("nbErreurs", erreurs.size());
        m.put("valides", valides);
        m.put("erreurs", liste);
        return m;
    }
}
