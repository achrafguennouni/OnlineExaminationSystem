package ma.ensetm.onlineexam.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import ma.ensetm.onlineexam.dao.ExamenDAO;
import ma.ensetm.onlineexam.dao.QuestionDAO;
import ma.ensetm.onlineexam.dao.SuppressionDAO;
import ma.ensetm.onlineexam.dao.SurveillanceDAO;
import ma.ensetm.onlineexam.dao.TentativeDAO;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Enseignant;
import ma.ensetm.onlineexam.model.Etudiant;
import ma.ensetm.onlineexam.model.EvenementSurveillance;
import ma.ensetm.onlineexam.model.Examen;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.Resultat;
import ma.ensetm.onlineexam.model.StatutExamen;
import ma.ensetm.onlineexam.model.StatutTentative;
import ma.ensetm.onlineexam.model.Tentative;
import ma.ensetm.onlineexam.model.TypeEvenementSurveillance;
import ma.ensetm.onlineexam.model.TypeQuestion;
import ma.ensetm.onlineexam.util.Config;
import ma.ensetm.onlineexam.util.Validation;

/**
 * Coordonne la gestion des examens (BF03, BF06) et leur passage (BF07 à BF10) :
 * démarrage, sauvegarde des réponses, soumission manuelle ou automatique à expiration.
 * Le temps est toujours contrôlé côté serveur (RG06, RG07).
 */
public class ExamenService {

    private static final Object VERROU_DEMARRAGE = new Object();

    private final ExamenDAO examenDAO;
    private final QuestionDAO questionDAO;
    private final TentativeDAO tentativeDAO;
    private final CorrectionService correctionService;
    private final SurveillanceService surveillance;
    private final SurveillanceDAO surveillanceDAO;
    private final SuppressionDAO suppressionDAO = new SuppressionDAO();
    private volatile LocalDateTime dernierePurge = LocalDateTime.MIN;

    /** Nombre maximal d'événements de surveillance enregistrés par tentative (limite anti-abus). */
    public static final int MAX_EVENEMENTS_PAR_TENTATIVE = 500;

    public ExamenService() {
        this(new ExamenDAO(), new QuestionDAO(), new TentativeDAO(), new CorrectionService(),
                new SurveillanceNavigateur());
    }

    public ExamenService(ExamenDAO examenDAO, QuestionDAO questionDAO, TentativeDAO tentativeDAO,
                         CorrectionService correctionService, SurveillanceService surveillance) {
        this.examenDAO = examenDAO;
        this.questionDAO = questionDAO;
        this.tentativeDAO = tentativeDAO;
        this.correctionService = correctionService;
        this.surveillance = surveillance;
        this.surveillanceDAO = new SurveillanceDAO();
    }

    private int maxTentatives() {
        return Math.max(1, Config.getInt("exam.max.attempts", 1));
    }

    private int tolerance() {
        return Math.max(0, Config.getInt("exam.grace.seconds", 5));
    }

    // ------------------------------------------------------------------ Espace enseignant

    public Examen creerExamen(Enseignant enseignant, String titre, int dureeMinutes, double bareme,
                              List<Integer> questionIds) throws SQLException {
        return creerExamen(enseignant, titre, dureeMinutes, bareme, questionIds, null, null, false);
    }

    /** Création avec programmation (ouverture / fermeture facultatives) et option de surveillance. */
    public Examen creerExamen(Enseignant enseignant, String titre, int dureeMinutes, double bareme,
                              List<Integer> questionIds, LocalDateTime ouverture, LocalDateTime fermeture,
                              boolean surveillanceActive) throws SQLException {
        Examen examen = new Examen(0, titre, dureeMinutes, bareme, StatutExamen.BROUILLON, enseignant.getId());
        examen.modifier(titre, dureeMinutes, bareme); // validation (titre, durée > 0, barème >= 0)
        examen.planifier(ouverture, fermeture);
        examen.setSurveillanceActive(surveillanceActive);
        List<Integer> ids = verifierQuestions(questionIds);
        examen.setId(examenDAO.insererExamenEtQuestions(examen, ids));
        return consulterExamen(enseignant, examen.getId());
    }

    public Examen modifierExamen(Enseignant enseignant, int id, String titre, int dureeMinutes, double bareme,
                                 List<Integer> questionIds) throws SQLException {
        Examen actuel = chargerExamenGere(enseignant, id);
        return modifierExamen(enseignant, id, titre, dureeMinutes, bareme, questionIds,
                actuel.getDateOuverture(), actuel.getDateFermeture(), actuel.isSurveillanceActive());
    }

    public Examen modifierExamen(Enseignant enseignant, int id, String titre, int dureeMinutes, double bareme,
                                 List<Integer> questionIds, LocalDateTime ouverture, LocalDateTime fermeture,
                                 boolean surveillanceActive) throws SQLException {
        Examen examen = chargerExamenGere(enseignant, id);
        examen.modifier(titre, dureeMinutes, bareme); // refuse si publié/terminé
        examen.planifier(ouverture, fermeture);
        examen.setSurveillanceActive(surveillanceActive);
        List<Integer> ids = verifierQuestions(questionIds);
        examenDAO.mettreAJour(examen, ids);
        return consulterExamen(enseignant, id);
    }

    /** Données qui seront supprimées avec l'examen (affichées dans la confirmation). */
    public Map<String, Object> impactSuppression(Enseignant enseignant, int id) throws SQLException {
        chargerExamenGere(enseignant, id);
        return suppressionDAO.impactExamen(id);
    }

    /**
     * Supprime l'examen et, en cascade, ses tentatives (réponses, résultats, événements de surveillance).
     * Si des tentatives existent, la suppression doit avoir été confirmée explicitement (cascadeConfirmee).
     */
    public void supprimerExamen(Enseignant enseignant, int id, boolean cascadeConfirmee) throws SQLException {
        chargerExamenGere(enseignant, id);
        int nb = (Integer) suppressionDAO.impactExamen(id).get("nbTentatives");
        if (nb > 0 && !cascadeConfirmee) {
            throw AppException.conflit("Cet examen possède " + nb + " tentative(s) d'étudiants : "
                    + "confirmez la suppression de l'examen et de ses tentatives.");
        }
        suppressionDAO.supprimerExamen(id);
    }

    public Examen publierExamen(Enseignant enseignant, int id) throws SQLException {
        Examen examen = chargerExamenGere(enseignant, id);
        examen.setQuestions(questionDAO.listerParExamen(id));
        examen.publier(); // RG03, RG04, cohérence du barème
        examenDAO.changerStatut(id, examen.getStatut());
        return examen;
    }

    /**
     * Programmation des dates d'ouverture / de fermeture et de la surveillance, possible aussi après
     * publication (par exemple pour prolonger un examen). Interdite pour un examen terminé.
     */
    public Examen planifierExamen(Enseignant enseignant, int id, LocalDateTime ouverture, LocalDateTime fermeture,
                                  boolean surveillanceActive) throws SQLException {
        Examen examen = chargerExamenGere(enseignant, id);
        examen.planifier(ouverture, fermeture);
        if (examen.getStatut() == StatutExamen.PUBLIE) {
            examen.verifierPlanification(LocalDateTime.now());
        }
        examen.setSurveillanceActive(surveillanceActive);
        examenDAO.mettreAJourPlanification(examen);
        return consulterExamen(enseignant, id);
    }

    public Examen cloturerExamen(Enseignant enseignant, int id) throws SQLException {
        Examen examen = chargerExamenGere(enseignant, id);
        examen.cloturer();
        examenDAO.changerStatut(id, examen.getStatut());
        return examen;
    }

    public List<Examen> listerExamens(Enseignant enseignant) throws SQLException {
        return examenDAO.listerParEnseignant(enseignant.getId());
    }

    /** Examen avec ses questions (bonnes réponses incluses : réservé à l'enseignant propriétaire). */
    public Examen consulterExamen(Enseignant enseignant, int id) throws SQLException {
        Examen examen = chargerExamenGere(enseignant, id);
        examen.setQuestions(questionDAO.listerParExamen(id));
        return examen;
    }

    private Examen chargerExamenGere(Enseignant enseignant, int id) throws SQLException {
        Examen examen = examenDAO.trouverParId(id);
        if (examen == null) {
            throw AppException.introuvable("Examen introuvable.");
        }
        if (!enseignant.peutGerer(examen)) { // RG02
            throw AppException.interdit("Vous ne pouvez gérer que vos propres examens.");
        }
        return examen;
    }

    private List<Integer> verifierQuestions(List<Integer> questionIds) throws SQLException {
        Set<Integer> distincts = new LinkedHashSet<>(questionIds == null ? List.of() : questionIds);
        List<Integer> ids = new ArrayList<>(distincts);
        if (questionDAO.trouverParIds(ids).size() != ids.size()) {
            throw AppException.requeteInvalide("Une ou plusieurs questions sélectionnées n'existent pas.");
        }
        return ids;
    }

    // ------------------------------------------------------------------ Espace étudiant

    /** BF07 : examens accessibles à l'étudiant, avec l'état de ses tentatives. */
    public List<Map<String, Object>> listerExamensDisponibles(Etudiant etudiant) throws SQLException {
        List<Map<String, Object>> liste = new ArrayList<>();
        LocalDateTime maintenant = LocalDateTime.now();
        for (Examen e : examenDAO.listerPublies()) {
            Tentative enCours = tentativeDAO.trouverEnCours(etudiant.getId(), e.getId());
            int utilisees = tentativeDAO.compter(etudiant.getId(), e.getId());
            Map<String, Object> m = new LinkedHashMap<>(e.toMap());
            m.put("tentativesUtilisees", utilisees);
            m.put("maxTentatives", maxTentatives());
            m.put("tentativeEnCoursId", enCours == null ? null : enCours.getId());
            m.put("peutDemarrer", enCours != null || (utilisees < maxTentatives() && e.estOuvert(maintenant)));
            m.put("messageSurveillance", surveillance.messageInformation(e.getId()));
            liste.add(m);
        }
        return liste;
    }

    /** L2 §8.3 : demarrerTentative(etudiant, examen) — ouvre (ou reprend) une tentative. */
    public Map<String, Object> demarrerTentative(Etudiant etudiant, int examenId) throws SQLException {
        synchronized (VERROU_DEMARRAGE) {
            Examen examen = examenDAO.trouverParId(examenId);
            if (examen == null) {
                throw AppException.introuvable("Examen introuvable.");
            }
            if (!etudiant.peutPasser(examen)) { // RG05
                throw AppException.interdit("Cet examen n'est pas accessible.");
            }
            LocalDateTime maintenant = LocalDateTime.now();
            Tentative t = tentativeDAO.trouverEnCours(etudiant.getId(), examenId);
            if (t != null && t.estExpiree(maintenant)) {
                soumettreAutomatiquement(t);
                t = null;
            }
            if (t == null) {
                verifierPeriode(examen, maintenant);
                if (tentativeDAO.compter(etudiant.getId(), examenId) >= maxTentatives()) {
                    throw AppException.conflit("Nombre maximal de tentatives atteint pour cet examen.");
                }
                if (questionDAO.listerParExamen(examenId).isEmpty()) {
                    throw AppException.conflit("Cet examen ne contient aucune question.");
                }
                t = Tentative.demarrer(etudiant.getId(), examenId, examen.getDureeMinutes(),
                        examen.getDateFermeture(), maintenant);
                t.setId(tentativeDAO.creerTentative(t)); // RG06 : le chronomètre démarre ici
            }
            return etatTentative(t, examen.getTitre(), maintenant);
        }
    }

    /** Reprise d'une tentative (rechargement de la page) : l'heure restante vient du serveur. */
    public Map<String, Object> consulterTentative(Etudiant etudiant, int tentativeId) throws SQLException {
        Tentative t = tentativeDe(etudiant, tentativeId);
        LocalDateTime maintenant = LocalDateTime.now();
        if (t.estEnCours() && t.estExpiree(maintenant)) {
            soumettreAutomatiquement(t);
            t = tentativeDe(etudiant, tentativeId);
        }
        if (!t.estEnCours()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("tentativeId", t.getId());
            m.put("statut", t.getStatut());
            m.put("terminee", true);
            return m;
        }
        Examen examen = examenDAO.trouverParId(t.getExamenId());
        return etatTentative(t, examen.getTitre(), maintenant);
    }

    /** Sauvegarde immédiate d'une réponse (évite toute perte en cas de coupure, BNF04). */
    public void enregistrerReponse(Etudiant etudiant, int tentativeId, int questionId, int choixId)
            throws SQLException {
        Tentative t = tentativeDe(etudiant, tentativeId);
        LocalDateTime maintenant = LocalDateTime.now();
        if (!t.estEnCours()) {
            throw AppException.conflit("Cette tentative est déjà soumise.");
        }
        if (t.estExpireeAvecTolerance(maintenant, tolerance())) {
            soumettreAutomatiquement(t);
            throw AppException.conflit("Temps écoulé : la tentative a été soumise automatiquement.");
        }
        verifierReponse(t.getExamenId(), questionId, choixId);
        tentativeDAO.enregistrerReponse(tentativeId, questionId, choixId);
    }

    /** Sauvegarde immédiate de la réponse écrite à une question ouverte. */
    public void enregistrerReponseTexte(Etudiant etudiant, int tentativeId, int questionId, String texte)
            throws SQLException {
        Tentative t = tentativeDe(etudiant, tentativeId);
        LocalDateTime maintenant = LocalDateTime.now();
        if (!t.estEnCours()) {
            throw AppException.conflit("Cette tentative est déjà soumise.");
        }
        if (t.estExpireeAvecTolerance(maintenant, tolerance())) {
            soumettreAutomatiquement(t);
            throw AppException.conflit("Temps écoulé : la tentative a été soumise automatiquement.");
        }
        verifierReponseTexte(t.getExamenId(), questionId);
        tentativeDAO.enregistrerReponseTexte(tentativeId, questionId, normaliserTexte(texte));
    }

    /**
     * BF15 : enregistre un événement de surveillance (changement d'onglet, sortie du plein écran) pour une
     * tentative en cours, uniquement si la surveillance est activée pour l'examen (annoncée, RG15).
     *
     * @return le nombre total d'événements enregistrés pour la tentative
     */
    public int enregistrerEvenement(Etudiant etudiant, int tentativeId, String type) throws SQLException {
        Tentative t = tentativeDe(etudiant, tentativeId);
        TypeEvenementSurveillance typeEvt;
        try {
            typeEvt = TypeEvenementSurveillance.valueOf(type == null ? "" : type.trim());
        } catch (IllegalArgumentException e) {
            throw AppException.requeteInvalide("Type d'événement de surveillance inconnu.");
        }
        if (!surveillance.estActive(t.getExamenId())) {
            throw AppException.conflit("La surveillance n'est pas activée pour cet examen.");
        }
        int nb = surveillanceDAO.compterParTentative(tentativeId);
        if (!t.estEnCours() || nb >= MAX_EVENEMENTS_PAR_TENTATIVE) {
            return nb; // ignoré silencieusement : tentative terminée ou limite atteinte
        }
        surveillanceDAO.inserer(new EvenementSurveillance(0, tentativeId, typeEvt, LocalDateTime.now()));
        return nb + 1;
    }

    /**
     * L2 §8.3 : soumettreTentative(). Les réponses finales éventuelles ne sont acceptées que dans le temps
     * imparti (+ tolérance réseau). Dans tous les cas la tentative est clôturée puis corrigée (RG07, RG10).
     */
    public Map<String, Object> soumettreTentative(Etudiant etudiant, int tentativeId,
                                                  Map<Integer, Integer> reponsesFinales) throws SQLException {
        return soumettreTentative(etudiant, tentativeId, reponsesFinales, Map.of());
    }

    /** Soumission avec les réponses à choix et les réponses écrites (questions ouvertes). */
    public Map<String, Object> soumettreTentative(Etudiant etudiant, int tentativeId,
                                                  Map<Integer, Integer> reponsesFinales,
                                                  Map<Integer, String> textesFinaux) throws SQLException {
        Tentative t = tentativeDe(etudiant, tentativeId);
        if (!t.estEnCours()) {
            throw AppException.conflit("Cette tentative est déjà soumise.");
        }
        LocalDateTime maintenant = LocalDateTime.now();
        boolean horsDelai = t.estExpireeAvecTolerance(maintenant, tolerance());
        Map<Integer, Integer> choix = reponsesFinales == null ? Map.of() : reponsesFinales;
        Map<Integer, String> textes = new LinkedHashMap<>();
        if (textesFinaux != null) {
            for (Map.Entry<Integer, String> e : textesFinaux.entrySet()) {
                textes.put(e.getKey(), normaliserTexte(e.getValue()));
            }
        }
        if (!horsDelai && (!choix.isEmpty() || !textes.isEmpty())) {
            for (Map.Entry<Integer, Integer> e : choix.entrySet()) {
                verifierReponse(t.getExamenId(), e.getKey(), e.getValue());
            }
            for (Integer qid : textes.keySet()) {
                verifierReponseTexte(t.getExamenId(), qid);
            }
            tentativeDAO.enregistrerReponses(tentativeId, choix, textes);
        }
        boolean tempsEcoule = t.estExpiree(maintenant);
        t.soumettre(maintenant);
        if (!tentativeDAO.marquerSoumise(tentativeId, t.getFin())) {
            throw AppException.conflit("Cette tentative est déjà soumise.");
        }
        Resultat resultat = correctionService.corriger(tentativeId);
        Examen examen = examenDAO.trouverParId(t.getExamenId());

        Tentative apres = tentativeDAO.trouverParId(tentativeId);
        boolean enAttente = apres != null && apres.getStatut() == StatutTentative.EN_CORRECTION;

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tentativeId", tentativeId);
        m.put("statut", enAttente ? StatutTentative.EN_CORRECTION.name() : "CORRIGEE");
        m.put("soumissionAutomatique", tempsEcoule);
        m.put("enAttenteCorrection", enAttente);
        m.put("score", enAttente ? null : resultat.getScore()); // note définitive après correction manuelle
        m.put("bareme", examen.getBareme());
        return m;
    }

    /**
     * Appelée périodiquement (voir ExpirationListener) : soumet automatiquement les tentatives dont le temps
     * est écoulé (RG07) et corrige celles restées « SOUMISE » après un incident.
     */
    public int soumettreTentativesExpirees() throws SQLException {
        LocalDateTime maintenant = LocalDateTime.now();
        int nb = 0;
        for (Tentative t : tentativeDAO.listerEnCours()) {
            if (t.estExpiree(maintenant)) {
                soumettreAutomatiquement(t);
                nb++;
            }
        }
        for (Tentative t : tentativeDAO.listerSoumisesNonCorrigees()) {
            correctionService.corriger(t.getId());
        }
        // Planification : les examens dont la date de fermeture est passée sont terminés automatiquement
        // (leurs tentatives en cours ont été soumises ci-dessus : leur heure limite est la fermeture).
        examenDAO.terminerExamensFermes(maintenant);
        purgerSurveillance(maintenant);
        return nb;
    }

    /** BNF11 : durée de conservation des données de surveillance (une purge par heure au plus). */
    private void purgerSurveillance(LocalDateTime maintenant) throws SQLException {
        if (dernierePurge.plusHours(1).isAfter(maintenant)) {
            return;
        }
        dernierePurge = maintenant;
        int jours = Math.max(1, Config.getInt("surveillance.retention.days", 90));
        surveillanceDAO.purgerAvant(maintenant.minusDays(jours));
    }

    // ------------------------------------------------------------------ Méthodes internes

    /** L2 §9.2 : verrouiller, marquer SOUMISE (fin = heure limite) puis lancer la correction. */
    private void soumettreAutomatiquement(Tentative t) throws SQLException {
        if (tentativeDAO.marquerSoumise(t.getId(), t.heureLimite())) {
            correctionService.corriger(t.getId());
        }
    }

    private Tentative tentativeDe(Etudiant etudiant, int tentativeId) throws SQLException {
        Tentative t = tentativeDAO.trouverParId(tentativeId);
        if (t == null) {
            throw AppException.introuvable("Tentative introuvable.");
        }
        if (t.getEtudiantId() != etudiant.getId()) {
            throw AppException.interdit("Cette tentative ne vous appartient pas.");
        }
        return t;
    }

    /** Planification : un examen ne peut être commencé que pendant sa période d'ouverture. */
    private void verifierPeriode(Examen examen, LocalDateTime maintenant) {
        String etat = examen.etatAcces(maintenant);
        java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");
        if ("A_VENIR".equals(etat)) {
            throw AppException.conflit("Cet examen n'est pas encore ouvert. Ouverture le "
                    + examen.getDateOuverture().format(f) + ".");
        }
        if ("FERME".equals(etat)) {
            throw AppException.conflit("Cet examen est fermé : la période de passage est terminée.");
        }
    }

    /** La question doit appartenir à l'examen et être une question ouverte. */
    private void verifierReponseTexte(int examenId, int questionId) throws SQLException {
        for (Question q : questionDAO.listerParExamen(examenId)) {
            if (q.getId() == questionId) {
                if (q.getType() != TypeQuestion.OUVERTE) {
                    throw AppException.requeteInvalide("Cette question attend un choix de réponse.");
                }
                return;
            }
        }
        throw AppException.requeteInvalide("Cette question ne fait pas partie de l'examen.");
    }

    private static String normaliserTexte(String texte) {
        if (texte == null) {
            return null;
        }
        if (texte.length() > 10000) {
            throw AppException.requeteInvalide("La réponse ne doit pas dépasser 10 000 caractères.");
        }
        return texte;
    }

    /** Le choix doit appartenir à la question, et la question à l'examen (contrôle côté Java, cf. L2 §7). */
    private void verifierReponse(int examenId, int questionId, int choixId) throws SQLException {
        for (Question q : questionDAO.listerParExamen(examenId)) {
            if (q.getId() == questionId) {
                if (!q.contientChoix(choixId)) {
                    throw AppException.requeteInvalide("Ce choix n'appartient pas à la question.");
                }
                return;
            }
        }
        throw AppException.requeteInvalide("Cette question ne fait pas partie de l'examen.");
    }

    private Map<String, Object> etatTentative(Tentative t, String titre, LocalDateTime maintenant)
            throws SQLException {
        List<Map<String, Object>> questions = new ArrayList<>();
        for (Question q : questionDAO.listerParExamen(t.getExamenId())) {
            questions.add(q.toMapPourEtudiant()); // sans les bonnes réponses
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tentativeId", t.getId());
        m.put("examenId", t.getExamenId());
        m.put("examenTitre", titre);
        m.put("statut", t.getStatut());
        m.put("dureeMinutes", t.getDureeMinutes());
        m.put("secondesRestantes", t.secondesRestantes(maintenant));
        m.put("questions", questions);
        m.put("heureLimite", t.heureLimite());
        m.put("reponses", tentativeDAO.reponsesSauvegardees(t.getId()));
        m.put("textes", tentativeDAO.textesSauvegardes(t.getId()));
        m.put("nbAlertes", surveillanceDAO.compterParTentative(t.getId()));
        m.put("surveillanceActive", surveillance.estActive(t.getExamenId()));
        m.put("messageSurveillance", surveillance.messageInformation(t.getExamenId()));
        return m;
    }

    /** Utilitaire de lecture des paramètres « txt_<questionId>=<texte> » (questions ouvertes). */
    public static Map<Integer, String> lireTextes(Map<String, String[]> parametres) {
        Map<Integer, String> textes = new LinkedHashMap<>();
        for (Map.Entry<String, String[]> e : parametres.entrySet()) {
            if (e.getKey().startsWith("txt_") && e.getValue().length > 0) {
                int questionId = Validation.entier(e.getKey().substring(4), "L'identifiant de question");
                textes.put(questionId, e.getValue()[0]);
            }
        }
        return textes;
    }

    /** Utilitaire de lecture des paramètres « rep_<questionId>=<choixId> » (soumission finale). */
    public static Map<Integer, Integer> lireReponses(Map<String, String[]> parametres) {
        Map<Integer, Integer> reponses = new LinkedHashMap<>();
        for (Map.Entry<String, String[]> e : parametres.entrySet()) {
            if (e.getKey().startsWith("rep_") && e.getValue().length > 0) {
                int questionId = Validation.entier(e.getKey().substring(4), "L'identifiant de question");
                reponses.put(questionId, Validation.entier(e.getValue()[0], "L'identifiant du choix"));
            }
        }
        return reponses;
    }
}
