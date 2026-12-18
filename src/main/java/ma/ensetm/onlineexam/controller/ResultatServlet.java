package ma.ensetm.onlineexam.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Enseignant;
import ma.ensetm.onlineexam.model.Etudiant;
import ma.ensetm.onlineexam.model.Utilisateur;
import ma.ensetm.onlineexam.service.CorrectionService;
import ma.ensetm.onlineexam.service.ResultatService;
import ma.ensetm.onlineexam.util.Validation;

/**
 * BF13 : consultation des résultats, statistiques et correction manuelle.
 * Étudiant   : GET /api/resultats (ses propres résultats uniquement, RG11) | GET /api/resultats/tentative/{id}
 * Enseignant : GET /api/resultats (tous ses examens) | GET /api/resultats/examen/{id} (RG12, statistiques)
 *              | GET /api/resultats/tentative/{id} (copie détaillée)
 *              | POST /api/resultats/tentative/{id}/noter (pts_<questionId>, com_<questionId>)
 * L'administrateur n'a pas accès aux résultats (BNF09).
 */
@WebServlet("/api/resultats/*")
public class ResultatServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final transient ResultatService service = new ResultatService();
    private final transient CorrectionService correction = new CorrectionService();

    @Override
    protected void traiterGet(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        Utilisateur u = utilisateur(req);
        if (u instanceof Etudiant etudiant) {
            if (chemin.length == 0) {
                ok(resp, service.mesResultats(etudiant));
            } else if (chemin.length == 2 && "tentative".equals(chemin[0])) {
                ok(resp, service.copiePourEtudiant(etudiant, id(chemin[1])));
            } else {
                throw AppException.interdit("Accès interdit : votre rôle ne permet pas cette opération.");
            }
        } else if (u instanceof Enseignant enseignant) {
            if (chemin.length == 0) {
                ok(resp, service.resultatsDeMesExamens(enseignant));
            } else if (chemin.length == 2 && "examen".equals(chemin[0])) {
                ok(resp, service.resultatsExamen(enseignant, id(chemin[1])));
            } else if (chemin.length == 2 && "tentative".equals(chemin[0])) {
                ok(resp, service.copiePourEnseignant(enseignant, id(chemin[1])));
            } else {
                throw introuvable();
            }
        } else {
            throw AppException.interdit("Accès interdit : votre rôle ne permet pas de consulter les résultats.");
        }
    }

    @Override
    protected void traiterPost(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        Enseignant enseignant = exiger(req, Enseignant.class);
        if (chemin.length == 3 && "tentative".equals(chemin[0]) && "noter".equals(chemin[2])) {
            Map<Integer, Double> points = new LinkedHashMap<>();
            Map<Integer, String> commentaires = new LinkedHashMap<>();
            for (Map.Entry<String, String[]> e : req.getParameterMap().entrySet()) {
                String cle = e.getKey();
                String valeur = e.getValue().length > 0 ? e.getValue()[0] : null;
                if (cle.startsWith("pts_")) {
                    int qid = Validation.entier(cle.substring(4), "L'identifiant de question");
                    points.put(qid, valeur == null || valeur.isBlank() ? null : Validation.decimal(valeur, "Les points"));
                } else if (cle.startsWith("com_")) {
                    commentaires.put(Validation.entier(cle.substring(4), "L'identifiant de question"), valeur);
                }
            }
            ok(resp, correction.noter(enseignant, id(chemin[1]), points, commentaires));
        } else {
            throw introuvable();
        }
    }
}
