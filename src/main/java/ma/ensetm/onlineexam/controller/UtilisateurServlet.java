package ma.ensetm.onlineexam.controller;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import ma.ensetm.onlineexam.model.Administrateur;
import ma.ensetm.onlineexam.model.Utilisateur;
import ma.ensetm.onlineexam.service.GestionUtilisateurService;
import ma.ensetm.onlineexam.util.Validation;

/**
 * BF02 : gestion des comptes (réservée à l'administrateur).
 * GET /api/utilisateurs | GET /api/utilisateurs/{id} | GET /{id}/impact-suppression | POST /api/utilisateurs
 * POST /api/utilisateurs/{id}/modifier | /actif | /supprimer (cascade=true si examens ou tentatives liés)
 */
@WebServlet("/api/utilisateurs/*")
public class UtilisateurServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final transient GestionUtilisateurService service = new GestionUtilisateurService();

    @Override
    protected void traiterGet(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        exiger(req, Administrateur.class);
        if (chemin.length == 0) {
            ok(resp, service.lister());
        } else if (chemin.length == 1) {
            ok(resp, service.consulter(id(chemin[0])));
        } else if (chemin.length == 2 && "impact-suppression".equals(chemin[1])) {
            ok(resp, service.impactSuppression(id(chemin[0])));
        } else {
            throw introuvable();
        }
    }

    @Override
    protected void traiterPost(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        Administrateur admin = exiger(req, Administrateur.class);
        if (chemin.length == 0) {
            boolean actif = req.getParameter("actif") == null || Validation.booleen(req.getParameter("actif"), "actif");
            Utilisateur u = service.creer(req.getParameter("nom"), req.getParameter("email"),
                    req.getParameter("motDePasse"), req.getParameter("role"), actif);
            ecrire(resp, HttpServletResponse.SC_CREATED, u);
            return;
        }
        if (chemin.length != 2) {
            throw introuvable();
        }
        int id = id(chemin[0]);
        switch (chemin[1]) {
            case "modifier" -> ok(resp, service.modifier(admin.getId(), id, req.getParameter("nom"),
                    req.getParameter("email"), req.getParameter("role"), req.getParameter("motDePasse")));
            case "actif" -> {
                service.changerActif(admin.getId(), id, Validation.booleen(req.getParameter("actif"), "actif"));
                ok(resp, map("message", "État du compte mis à jour."));
            }
            case "supprimer" -> {
                service.supprimer(admin.getId(), id, ExamenServlet.cascade(req));
                ok(resp, map("message", "Compte supprimé."));
            }
            default -> throw introuvable();
        }
    }
}
