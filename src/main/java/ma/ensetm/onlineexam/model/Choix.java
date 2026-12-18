package ma.ensetm.onlineexam.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Proposition de réponse d'une question QCM. */
public class Choix implements Exportable, java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String texte;
    private boolean estCorrect;
    private int questionId;

    public Choix(int id, String texte, boolean estCorrect, int questionId) {
        this.id = id;
        this.texte = texte;
        this.estCorrect = estCorrect;
        this.questionId = questionId;
    }

    public Choix(String texte, boolean estCorrect) {
        this(0, texte, estCorrect, 0);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTexte() { return texte; }
    public void setTexte(String texte) { this.texte = texte; }
    public boolean estCorrect() { return estCorrect; }
    public void setEstCorrect(boolean estCorrect) { this.estCorrect = estCorrect; }
    public int getQuestionId() { return questionId; }
    public void setQuestionId(int questionId) { this.questionId = questionId; }

    /** Vue enseignant : inclut l'information « bonne réponse ». */
    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = toMapPourEtudiant();
        m.put("estCorrect", estCorrect);
        return m;
    }

    /** Vue étudiant : la bonne réponse n'est JAMAIS envoyée au navigateur. */
    public Map<String, Object> toMapPourEtudiant() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("texte", texte);
        return m;
    }
}
