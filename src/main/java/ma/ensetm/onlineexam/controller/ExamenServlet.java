package ma.ensetm.onlineexam.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Enseignant;
import ma.ensetm.onlineexam.model.Etudiant;
import ma.ensetm.onlineexam.model.Examen;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.Utilisateur;
import ma.ensetm.onlineexam.service.ExamenService;
import ma.ensetm.onlineexam.util.Validation;

/**
 * BF03, BF06, BF07 : gestion et consultation des examens.
 * Enseignant : GET /api/examens, GET /{id}, GET /{id}/impact-suppression, POST (création), POST /{id}/modifier | /supprimer | /publier | /cloturer
 *              | /planifier (dateOuverture, dateFermeture, surveillanceActive)
 *              /supprimer : paramètre cascade=true obligatoire si l'examen a des tentatives (supprimées avec lui)
 * Étudiant   : GET /api/examens (examens disponibles)
 */
@WebServlet("/api/examens/*")
public class ExamenServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final transient ExamenService service = new ExamenService();

    @Override
    protected void traiterGet(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        Utilisateur u = utilisateur(req);
        if (u instanceof Etudiant etudiant && chemin.length == 0) {
            ok(resp, service.listerExamensDisponibles(etudiant));
        } else if (u instanceof Enseignant enseignant) {
            if (chemin.length == 0) {
                ok(resp, service.listerExamens(enseignant));
            } else if (chemin.length == 1) {
                ok(resp, detail(service.consulterExamen(enseignant, id(chemin[0]))));
            } else if (chemin.length == 2 && "impact-suppression".equals(chemin[1])) {
                ok(resp, service.impactSuppression(enseignant, id(chemin[0])));
            } else {
                throw introuvable();
            }
        } else {
            throw AppException.interdit("Accès interdit : votre rôle ne permet pas cette opération.");
        }
    }

    @Override
    protected void traiterPost(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        Enseignant enseignant = exiger(req, Enseignant.class);
        if (chemin.length == 0) {
            Examen e = service.creerExamen(enseignant, req.getParameter("titre"), duree(req), bareme(req),
                    entiers(req, "questionIds"), ouverture(req), fermeture(req), surveillance(req));
            ecrire(resp, HttpServletResponse.SC_CREATED, detail(e));
            return;
        }
        if (chemin.length != 2) {
            throw introuvable();
        }
        int id = id(chemin[0]);
        switch (chemin[1]) {
            case "modifier" -> ok(resp, detail(service.modifierExamen(enseignant, id, req.getParameter("titre"),
                    duree(req), bareme(req), entiers(req, "questionIds"), ouverture(req), fermeture(req),
                    surveillance(req))));
            case "planifier" -> ok(resp, detail(service.planifierExamen(enseignant, id, ouverture(req),
                    fermeture(req), surveillance(req))));
            case "publier" -> ok(resp, service.publierExamen(enseignant, id));
            case "cloturer" -> ok(resp, service.cloturerExamen(enseignant, id));
            case "supprimer" -> {
                service.supprimerExamen(enseignant, id, cascade(req));
                ok(resp, map("message", "Examen supprimé."));
            }
            default -> throw introuvable();
        }
    }

    /** Confirmation explicite de la suppression en cascade (tentatives, réponses, résultats). */
    static boolean cascade(HttpServletRequest req) {
        return "true".equalsIgnoreCase(req.getParameter("cascade"));
    }

    private int duree(HttpServletRequest req) {
        return Validation.entier(req.getParameter("dureeMinutes"), "La durée");
    }

    private double bareme(HttpServletRequest req) {
        return Validation.decimal(req.getParameter("bareme"), "Le barème");
    }

    private java.time.LocalDateTime ouverture(HttpServletRequest req) {
        return Validation.dateHeureOptionnelle(req.getParameter("dateOuverture"), "La date d'ouverture");
    }

    private java.time.LocalDateTime fermeture(HttpServletRequest req) {
        return Validation.dateHeureOptionnelle(req.getParameter("dateFermeture"), "La date de fermeture");
    }

    private boolean surveillance(HttpServletRequest req) {
        String v = req.getParameter("surveillanceActive");
        return v != null && Validation.booleen(v, "L'option de surveillance");
    }

    private Map<String, Object> detail(Examen e) {
        List<Integer> ids = new ArrayList<>();
        for (Question q : e.getQuestions()) {
            ids.add(q.getId());
        }
        Map<String, Object> m = e.toMap();
        m.put("questionIds", ids);
        m.put("questions", e.getQuestions());
        return m;
    }
}
