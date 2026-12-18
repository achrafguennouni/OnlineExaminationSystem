package ma.ensetm.onlineexam.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.util.Validation;

/**
 * Question de la banque de questions (BF04, BF05). Trois types sont pris en charge (voir {@link TypeQuestion}) :
 * QCM (une seule bonne réponse), Vrai/Faux (deux choix) et question ouverte (texte libre, correction manuelle).
 */
public class Question implements Exportable, java.io.Serializable {

    private static final long serialVersionUID = 2L;

    public static final String TEXTE_VRAI = "Vrai";
    public static final String TEXTE_FAUX = "Faux";

    private int id;
    private String enonce;
    private double points;
    private String categorie;
    private TypeQuestion type = TypeQuestion.QCM;
    /** Question ouverte : éléments de réponse attendus (visibles par l'enseignant seulement). */
    private String reponseAttendue;
    private final List<Choix> choix = new ArrayList<>();

    public Question(int id, String enonce, double points, String categorie) {
        this.id = id;
        this.enonce = enonce;
        this.points = points;
        this.categorie = categorie;
    }

    public Question(int id, String enonce, double points, String categorie, TypeQuestion type, String reponseAttendue) {
        this(id, enonce, points, categorie);
        this.type = type == null ? TypeQuestion.QCM : type;
        this.reponseAttendue = reponseAttendue;
    }

    /** Fabrique d'une question Vrai/Faux : deux choix « Vrai » et « Faux », la bonne réponse est indiquée. */
    public static Question vraiFaux(int id, String enonce, double points, String categorie, boolean reponseVraie) {
        Question q = new Question(id, enonce, points, categorie, TypeQuestion.VRAI_FAUX, null);
        q.ajouterChoix(new Choix(TEXTE_VRAI, reponseVraie));
        q.ajouterChoix(new Choix(TEXTE_FAUX, !reponseVraie));
        return q;
    }

    public void ajouterChoix(Choix c) {
        choix.add(c);
    }

    public Optional<Choix> getChoixCorrect() {
        return choix.stream().filter(Choix::estCorrect).findFirst();
    }

    public boolean contientChoix(int choixId) {
        return choix.stream().anyMatch(c -> c.getId() == choixId);
    }

    /** Vrai si le choix donné appartient à cette question ET est la bonne réponse. */
    public boolean estChoixCorrect(int choixId) {
        return choix.stream().anyMatch(c -> c.getId() == choixId && c.estCorrect());
    }

    public boolean estCorrigeeAutomatiquement() {
        return type.estCorrigeAutomatiquement();
    }

    /** Validation métier d'une question (saisie manuelle ou importée), selon son type. */
    public void verifier() {
        enonce = Validation.texteObligatoire(enonce, "L'énoncé", 5000);
        Validation.nombreNonNegatif(points, "Les points");
        categorie = Validation.texteOptionnel(categorie, "La catégorie", 100);
        if (type == null) {
            type = TypeQuestion.QCM;
        }
        switch (type) {
            case OUVERTE -> verifierOuverte();
            case VRAI_FAUX -> verifierVraiFaux();
            default -> verifierQcm();
        }
    }

    private void verifierQcm() {
        reponseAttendue = null;
        if (choix.size() < 2) {
            throw AppException.requeteInvalide("Une question QCM doit proposer au moins deux choix.");
        }
        if (choix.size() > 10) {
            throw AppException.requeteInvalide("Une question ne peut pas avoir plus de dix choix.");
        }
        for (Choix c : choix) {
            c.setTexte(Validation.texteObligatoire(c.getTexte(), "Le texte d'un choix", 1000));
        }
        long bonnes = choix.stream().filter(Choix::estCorrect).count();
        if (bonnes != 1) {
            throw AppException.requeteInvalide("Une question QCM doit avoir exactement une bonne réponse.");
        }
    }

    private void verifierVraiFaux() {
        reponseAttendue = null;
        if (choix.size() != 2
                || !TEXTE_VRAI.equals(choix.get(0).getTexte()) || !TEXTE_FAUX.equals(choix.get(1).getTexte())) {
            throw AppException.requeteInvalide("Une question Vrai/Faux propose exactement les choix « Vrai » et « Faux ».");
        }
        if (choix.get(0).estCorrect() == choix.get(1).estCorrect()) {
            throw AppException.requeteInvalide("Indiquez si la bonne réponse est « Vrai » ou « Faux ».");
        }
    }

    private void verifierOuverte() {
        if (!choix.isEmpty()) {
            throw AppException.requeteInvalide("Une question ouverte ne propose pas de choix de réponse.");
        }
        reponseAttendue = Validation.texteOptionnel(reponseAttendue, "La réponse attendue", 5000);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getEnonce() { return enonce; }
    public void setEnonce(String enonce) { this.enonce = enonce; }
    public double getPoints() { return points; }
    public void setPoints(double points) { this.points = points; }
    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }
    public TypeQuestion getType() { return type; }
    public void setType(TypeQuestion type) { this.type = type == null ? TypeQuestion.QCM : type; }
    public String getReponseAttendue() { return reponseAttendue; }
    public void setReponseAttendue(String reponseAttendue) { this.reponseAttendue = reponseAttendue; }
    public List<Choix> getChoix() { return choix; }

    /** Vue enseignant (avec les bonnes réponses). */
    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("enonce", enonce);
        m.put("points", points);
        m.put("categorie", categorie);
        m.put("type", type);
        m.put("typeLibelle", type.getLibelle());
        m.put("reponseAttendue", reponseAttendue);
        m.put("choix", choix);
        return m;
    }

    /** Vue étudiant : sans les bonnes réponses ni la réponse attendue. */
    public Map<String, Object> toMapPourEtudiant() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("enonce", enonce);
        m.put("points", points);
        m.put("type", type);
        List<Map<String, Object>> liste = new ArrayList<>();
        for (Choix c : choix) {
            liste.add(c.toMapPourEtudiant());
        }
        m.put("choix", liste);
        return m;
    }
}
