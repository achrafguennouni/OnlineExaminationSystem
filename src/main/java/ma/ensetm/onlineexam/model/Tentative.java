package ma.ensetm.onlineexam.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import ma.ensetm.onlineexam.exception.AppException;

/**
 * Participation d'un étudiant à un examen. L'heure de début et la fin sont contrôlées côté serveur
 * (BF09, RG06, RG07) : le chronomètre du navigateur n'est qu'informatif.
 */
public class Tentative implements Exportable {

    private int id;
    private LocalDateTime debut;
    private LocalDateTime fin;
    private StatutTentative statut;
    private int etudiantId;
    private int examenId;
    private int dureeMinutes; // durée de l'examen associé (chargée par jointure)
    private LocalDateTime fermetureExamen; // date de fermeture programmée de l'examen (peut être null)

    public Tentative(int id, LocalDateTime debut, LocalDateTime fin, StatutTentative statut,
                     int etudiantId, int examenId, int dureeMinutes) {
        this.id = id;
        this.debut = debut;
        this.fin = fin;
        this.statut = statut;
        this.etudiantId = etudiantId;
        this.examenId = examenId;
        this.dureeMinutes = dureeMinutes;
    }

    public Tentative(int id, LocalDateTime debut, LocalDateTime fin, StatutTentative statut,
                     int etudiantId, int examenId, int dureeMinutes, LocalDateTime fermetureExamen) {
        this(id, debut, fin, statut, etudiantId, examenId, dureeMinutes);
        this.fermetureExamen = fermetureExamen;
    }

    /** RG06 : le chronomètre démarre à l'ouverture de la tentative. */
    public static Tentative demarrer(int etudiantId, int examenId, int dureeMinutes, LocalDateTime maintenant) {
        return new Tentative(0, maintenant, null, StatutTentative.EN_COURS, etudiantId, examenId, dureeMinutes);
    }

    public static Tentative demarrer(int etudiantId, int examenId, int dureeMinutes, LocalDateTime fermetureExamen,
                                     LocalDateTime maintenant) {
        return new Tentative(0, maintenant, null, StatutTentative.EN_COURS, etudiantId, examenId, dureeMinutes,
                fermetureExamen);
    }

    /**
     * Heure limite = début + durée de l'examen, sans jamais dépasser la date de fermeture programmée
     * de l'examen (un examen fermé à 10 h clôt toutes les tentatives à 10 h).
     */
    public LocalDateTime heureLimite() {
        LocalDateTime limite = debut.plusMinutes(dureeMinutes);
        if (fermetureExamen != null && fermetureExamen.isBefore(limite)) {
            return fermetureExamen.isBefore(debut) ? debut : fermetureExamen;
        }
        return limite;
    }

    /** RG07 : vrai lorsque l'heure limite est atteinte. */
    public boolean estExpiree(LocalDateTime maintenant) {
        return !maintenant.isBefore(heureLimite());
    }

    /** Vrai si l'heure limite + tolérance réseau est dépassée (les nouvelles réponses sont refusées). */
    public boolean estExpireeAvecTolerance(LocalDateTime maintenant, int toleranceSecondes) {
        return maintenant.isAfter(heureLimite().plusSeconds(toleranceSecondes));
    }

    public long secondesRestantes(LocalDateTime maintenant) {
        return Math.max(0, Duration.between(maintenant, heureLimite()).getSeconds());
    }

    public boolean estEnCours() {
        return statut == StatutTentative.EN_COURS;
    }

    /** L2 : soumettre() — la fin enregistrée ne dépasse jamais l'heure limite. */
    public void soumettre(LocalDateTime maintenant) {
        if (!estEnCours()) {
            throw AppException.conflit("Cette tentative est déjà soumise.");
        }
        LocalDateTime limite = heureLimite();
        this.fin = maintenant.isAfter(limite) ? limite : maintenant;
        this.statut = StatutTentative.SOUMISE;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public LocalDateTime getDebut() { return debut; }
    public LocalDateTime getFin() { return fin; }
    public StatutTentative getStatut() { return statut; }
    public int getEtudiantId() { return etudiantId; }
    public int getExamenId() { return examenId; }
    public int getDureeMinutes() { return dureeMinutes; }
    public LocalDateTime getFermetureExamen() { return fermetureExamen; }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("debut", debut);
        m.put("fin", fin);
        m.put("statut", statut);
        m.put("examenId", examenId);
        return m;
    }
}
