package ma.ensetm.onlineexam.model;

/**
 * Réponse donnée par un étudiant à une question pendant une tentative.
 * QCM / Vrai-Faux : choixId ; question ouverte : reponseTexte.
 * pointsObtenus est renseigné par la correction (automatique ou manuelle) ; null = pas encore corrigée.
 */
public class Reponse {

    private int id;
    private int tentativeId;
    private int questionId;
    private Integer choixId;       // null si aucune réponse ou question ouverte
    private String reponseTexte;   // question ouverte (texte libre)
    private Double pointsObtenus;  // null = non corrigée
    private String commentaire;    // commentaire de l'enseignant (correction manuelle)

    public Reponse(int id, int tentativeId, int questionId, Integer choixId, String reponseTexte) {
        this.id = id;
        this.tentativeId = tentativeId;
        this.questionId = questionId;
        this.choixId = choixId;
        this.reponseTexte = reponseTexte;
    }

    public Reponse(int id, int tentativeId, int questionId, Integer choixId, String reponseTexte,
                   Double pointsObtenus, String commentaire) {
        this(id, tentativeId, questionId, choixId, reponseTexte);
        this.pointsObtenus = pointsObtenus;
        this.commentaire = commentaire;
    }

    /**
     * Compare avec la question chargée DEPUIS LA BASE (jamais une information venue du navigateur) :
     * le choix doit appartenir à la question et être la bonne réponse.
     */
    public boolean estCorrecte(Question question) {
        return choixId != null && question != null
                && question.getId() == questionId
                && question.estChoixCorrect(choixId);
    }

    /** Vrai si l'étudiant a écrit quelque chose (question ouverte). */
    public boolean aUnTexte() {
        return reponseTexte != null && !reponseTexte.isBlank();
    }

    public int getId() { return id; }
    public int getTentativeId() { return tentativeId; }
    public int getQuestionId() { return questionId; }
    public Integer getChoixId() { return choixId; }
    public String getReponseTexte() { return reponseTexte; }
    public Double getPointsObtenus() { return pointsObtenus; }
    public void setPointsObtenus(Double pointsObtenus) { this.pointsObtenus = pointsObtenus; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
}
