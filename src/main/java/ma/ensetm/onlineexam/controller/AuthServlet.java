package ma.ensetm.onlineexam.controller;

import java.math.BigInteger;
import java.security.SecureRandom;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import ma.ensetm.onlineexam.model.Utilisateur;
import ma.ensetm.onlineexam.service.AuthentificationService;

/**
 * BF01 : authentification.
 * POST /api/auth/login (email, motDePasse) | POST /api/auth/logout | GET /api/auth/me
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final SecureRandom ALEA = new SecureRandom();

    private final transient AuthentificationService service = new AuthentificationService();

    @Override
    protected void traiterGet(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        if (chemin.length == 1 && "me".equals(chemin[0])) {
            Utilisateur u = utilisateur(req);
            ok(resp, reponseUtilisateur(u, (String) req.getSession(false).getAttribute(SESSION_CSRF)));
            return;
        }
        throw introuvable();
    }

    @Override
    protected void traiterPost(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        if (chemin.length != 1) {
            throw introuvable();
        }
        switch (chemin[0]) {
            case "login" -> {
                Utilisateur u = service.authentifier(req.getParameter("email"), req.getParameter("motDePasse"));
                HttpSession ancienne = req.getSession(false);
                if (ancienne != null) {
                    ancienne.invalidate(); // évite la fixation de session
                }
                HttpSession session = req.getSession(true);
                String csrf = new BigInteger(256, ALEA).toString(16);
                session.setAttribute(SESSION_UTILISATEUR, u);
                session.setAttribute(SESSION_CSRF, csrf);
                ok(resp, reponseUtilisateur(u, csrf));
            }
            case "logout" -> {
                HttpSession session = req.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                ok(resp, map("message", "Déconnexion réussie."));
            }
            default -> throw introuvable();
        }
    }

    private Object reponseUtilisateur(Utilisateur u, String csrf) {
        return map("utilisateur", u, "espace", u.getEspace(), "csrfToken", csrf);
    }
}
