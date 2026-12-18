package ma.ensetm.onlineexam.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.util.Validation;

/**
 * Examen configuré par un enseignant : titre, durée, barème, statut, questions associées,
 * période d'ouverture (dates et heures d'ouverture / de fermeture) et surveillance (BF15).
 */
public class Examen implements Exportable {

    private int id;
    private String titre;
    private int dureeMinutes;
    private double bareme;
    private StatutExamen statut;
    private int enseignantId;
    private String enseignantNom;
    private List<Question> questions = new ArrayList<>();
    private int nbQuestions;
    private double totalPoints;
    private int nbQuestionsOuvertes;
    /** Planification (facultative) : null = pas de contrainte. */
    private LocalDateTime dateOuverture;
    private LocalDateTime dateFermeture;
    /** Extension de surveillance (changements d'onglet, sorties du plein écran) activée pour cet examen. */
    private boolean surveillanceActive;

    public Examen(int id, String titre, int dureeMinutes, double bareme, StatutExamen statut, int enseignantId) {
        this.id = id;
        this.titre = titre;
        this.dureeMinutes = dureeMinutes;
        this.bareme = bareme;
        this.statut = statut;
        this.enseignantId = enseignantId;
    }

    /** L2 : modifier() — uniquement tant que l'examen est en brouillon (intégrité, BNF10). */
    public void modifier(String titre, int dureeMinutes, double bareme) {
        if (!estModifiable()) {
            throw AppException.conflit("Un examen publié ou terminé ne peut plus être modifié.");
        }
        this.titre = Validation.texteObligatoire(titre, "Le titre", 150);
        this.dureeMinutes = Validation.dureeMinutes(dureeMinutes);
        this.bareme = Validation.nombreNonNegatif(bareme, "Le barème");
    }

    /**
     * L2 : publier() — RG03 (au moins une question), RG04 (durée > 0)
     * et cohérence barème = somme des points des questions.
     */
    public void publier() {
        if (statut != StatutExamen.BROUILLON) {
            throw AppException.conflit("Seul un examen en brouillon peut être publié.");
        }
        if (questions.isEmpty()) {
            throw AppException.requeteInvalide("Un examen doit contenir au moins une question pour être publié.");
        }
        if (dureeMinutes <= 0) {
            throw AppException.requeteInvalide("La durée de l'examen doit être strictement positive.");
        }
        double total = calculerTotalPoints();
        verifierPlanification(LocalDateTime.now());
        if (Math.abs(total - bareme) > 0.009) {
            throw AppException.requeteInvalide("Le total des points des questions (" + total
                    + ") doit être égal au barème de l'examen (" + bareme + ").");
        }
        statut = StatutExamen.PUBLIE;
    }

    public void cloturer() {
        if (statut != StatutExamen.PUBLIE) {
            throw AppException.conflit("Seul un examen publié peut être clôturé.");
        }
        statut = StatutExamen.TERMINE;
    }

    /**
     * Programme les dates et heures d'ouverture et de fermeture (facultatives).
     * La fermeture doit être postérieure à l'ouverture.
     */
    public void planifier(LocalDateTime ouverture, LocalDateTime fermeture) {
        if (statut == StatutExamen.TERMINE) {
            throw AppException.conflit("Un examen terminé ne peut plus être reprogrammé.");
        }
        if (ouverture != null && fermeture != null && !fermeture.isAfter(ouverture)) {
            throw AppException.requeteInvalide("La date de fermeture doit être postérieure à la date d'ouverture.");
        }
        this.dateOuverture = ouverture;
        this.dateFermeture = fermeture;
    }

    /** Chargement depuis la base (sans contrôle métier). */
    public void chargerPlanification(LocalDateTime ouverture, LocalDateTime fermeture) {
        this.dateOuverture = ouverture;
        this.dateFermeture = fermeture;
    }

    /** Vérifie qu'une publication (ou reprogrammation) reste possible à l'instant donné. */
    public void verifierPlanification(LocalDateTime maintenant) {
        if (dateFermeture != null && !dateFermeture.isAfter(maintenant)) {
            throw AppException.requeteInvalide("La date de fermeture est déjà passée : reprogrammez l'examen.");
        }
    }

    /** État d'accès vu par l'étudiant : A_VENIR, OUVERT ou FERME. */
    public String etatAcces(LocalDateTime maintenant) {
        if (statut != StatutExamen.PUBLIE) {
            return "FERME";
        }
        if (dateOuverture != null && maintenant.isBefore(dateOuverture)) {
            return "A_VENIR";
        }
        if (dateFermeture != null && !maintenant.isBefore(dateFermeture)) {
            return "FERME";
        }
        return "OUVERT";
    }

    /** Vrai si l'examen est publié et que l'instant donné est dans la période d'ouverture. */
    public boolean estOuvert(LocalDateTime maintenant) {
        return "OUVERT".equals(etatAcces(maintenant));
    }

    public boolean estModifiable() {
        return statut == StatutExamen.BROUILLON;
    }

    private double calculerTotalPoints() {
        return questions.stream().mapToDouble(Question::getPoints).sum();
    }

    /** Charge les questions et met à jour les compteurs. */
    public void setQuestions(List<Question> questions) {
        this.questions = new ArrayList<>(questions);
        this.nbQuestions = questions.size();
        this.totalPoints = calculerTotalPoints();
        this.nbQuestionsOuvertes = (int) questions.stream().filter(q -> q.getType() == TypeQuestion.OUVERTE).count();
    }

    /** Résumé calculé par la base pour les listes (sans charger les questions). */
    public void setResume(int nbQuestions, double totalPoints) {
        this.nbQuestions = nbQuestions;
        this.totalPoints = totalPoints;
    }

    public void setNbQuestionsOuvertes(int nb) {
        this.nbQuestionsOuvertes = nb;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public int getDureeMinutes() { return dureeMinutes; }
    public double getBareme() { return bareme; }
    public StatutExamen getStatut() { return statut; }
    public void setStatut(StatutExamen statut) { this.statut = statut; }
    public int getEnseignantId() { return enseignantId; }
    public String getEnseignantNom() { return enseignantNom; }
    public void setEnseignantNom(String enseignantNom) { this.enseignantNom = enseignantNom; }
    public List<Question> getQuestions() { return questions; }
    public int getNbQuestions() { return nbQuestions; }
    public double getTotalPoints() { return totalPoints; }
    public int getNbQuestionsOuvertes() { return nbQuestionsOuvertes; }
    public LocalDateTime getDateOuverture() { return dateOuverture; }
    public LocalDateTime getDateFermeture() { return dateFermeture; }
    public boolean isSurveillanceActive() { return surveillanceActive; }
    public void setSurveillanceActive(boolean surveillanceActive) { this.surveillanceActive = surveillanceActive; }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("titre", titre);
        m.put("dureeMinutes", dureeMinutes);
        m.put("bareme", bareme);
        m.put("statut", statut);
        m.put("enseignantId", enseignantId);
        m.put("enseignantNom", enseignantNom);
        m.put("nbQuestions", nbQuestions);
        m.put("totalPoints", totalPoints);
        m.put("nbQuestionsOuvertes", nbQuestionsOuvertes);
        m.put("dateOuverture", dateOuverture);
        m.put("dateFermeture", dateFermeture);
        m.put("surveillanceActive", surveillanceActive);
        m.put("etatAcces", etatAcces(LocalDateTime.now()));
        return m;
    }
}
