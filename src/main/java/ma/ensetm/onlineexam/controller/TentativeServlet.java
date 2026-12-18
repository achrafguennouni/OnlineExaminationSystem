package ma.ensetm.onlineexam.controller;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import ma.ensetm.onlineexam.model.Etudiant;
import ma.ensetm.onlineexam.service.ExamenService;

/**
 * BF08 à BF10 : passage d'un examen (réservé à l'étudiant).
 * POST /api/tentatives/demarrer (examenId) | GET /api/tentatives/{id}
 * POST /api/tentatives/{id}/repondre (questionId, choixId | texte)
 * POST /api/tentatives/{id}/soumettre [rep_<questionId>=<choixId>... txt_<questionId>=<texte>...]
 * POST /api/tentatives/{id}/evenement (type = CHANGEMENT_ONGLET | SORTIE_PLEIN_ECRAN) — surveillance (BF15)
 */
@WebServlet("/api/tentatives/*")
public class TentativeServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final transient ExamenService service = new ExamenService();

    @Override
    protected void traiterGet(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        Etudiant etudiant = exiger(req, Etudiant.class);
        if (chemin.length == 1) {
            ok(resp, service.consulterTentative(etudiant, id(chemin[0])));
        } else {
            throw introuvable();
        }
    }

    @Override
    protected void traiterPost(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        Etudiant etudiant = exiger(req, Etudiant.class);
        if (chemin.length == 1 && "demarrer".equals(chemin[0])) {
            ok(resp, service.demarrerTentative(etudiant, entier(req, "examenId")));
        } else if (chemin.length == 2) {
            int id = id(chemin[0]);
            switch (chemin[1]) {
                case "repondre" -> {
                    if (req.getParameter("choixId") == null && req.getParameter("texte") != null) {
                        service.enregistrerReponseTexte(etudiant, id, entier(req, "questionId"), req.getParameter("texte"));
                    } else {
                        service.enregistrerReponse(etudiant, id, entier(req, "questionId"), entier(req, "choixId"));
                    }
                    ok(resp, map("message", "Réponse enregistrée."));
                }
                case "soumettre" -> ok(resp, service.soumettreTentative(etudiant, id,
                        ExamenService.lireReponses(req.getParameterMap()),
                        ExamenService.lireTextes(req.getParameterMap())));
                case "evenement" -> ok(resp, map("nbAlertes",
                        service.enregistrerEvenement(etudiant, id, req.getParameter("type"))));
                default -> throw introuvable();
            }
        } else {
            throw introuvable();
        }
    }
}
