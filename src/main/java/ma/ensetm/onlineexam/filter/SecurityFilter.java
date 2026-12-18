package ma.ensetm.onlineexam.filter;

import java.io.IOException;
import java.sql.SQLException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import ma.ensetm.onlineexam.controller.BaseServlet;
import ma.ensetm.onlineexam.dao.UtilisateurDAO;
import ma.ensetm.onlineexam.model.Utilisateur;
import ma.ensetm.onlineexam.util.Json;

/**
 * Filtre de sécurité (BNF01, BNF02, BNF09, BNF10) :
 * - en-têtes de sécurité HTTP sur toutes les réponses ;
 * - toute requête /api/* (hors connexion) exige une session valide ET un compte toujours actif ;
 * - les requêtes POST exigent le jeton CSRF de la session (en-tête X-CSRF-Token).
 * Les contrôles de rôle restent faits côté serveur dans chaque contrôleur.
 */
@WebFilter("/*")
public class SecurityFilter implements Filter {

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "same-origin");
        resp.setHeader("Content-Security-Policy",
                "default-src 'self'; script-src 'self'; style-src 'self'; frame-ancestors 'none'");

        String chemin = req.getRequestURI().substring(req.getContextPath().length());
        if (!chemin.startsWith("/api/")) {
            // V3 : fichiers statiques revalidés à chaque chargement (réponse 304 si inchangés),
            // pour qu'une mise à jour du JS/CSS soit prise en compte sans vider le cache du navigateur.
            resp.setHeader("Cache-Control", "no-cache");
            chain.doFilter(request, response);
            return;
        }

        resp.setHeader("Cache-Control", "no-store");
        if (!"/api/auth/login".equals(chemin)) {
            HttpSession session = req.getSession(false);
            Utilisateur courant = session == null ? null
                    : (Utilisateur) session.getAttribute(BaseServlet.SESSION_UTILISATEUR);
            if (courant == null) {
                refuser(resp, 401, "Authentification requise.");
                return;
            }
            // Recharge le compte : un compte désactivé ou un rôle modifié prend effet immédiatement.
            try {
                Utilisateur frais = utilisateurDAO.trouverParId(courant.getId());
                if (frais == null || !frais.isActif()) {
                    session.invalidate();
                    refuser(resp, 401, "Session expirée ou compte désactivé.");
                    return;
                }
                frais.effacerMotDePasse();
                session.setAttribute(BaseServlet.SESSION_UTILISATEUR, frais);
            } catch (SQLException e) {
                refuser(resp, 500, "Erreur d'accès aux données.");
                return;
            }
            if ("POST".equalsIgnoreCase(req.getMethod())) {
                String attendu = (String) session.getAttribute(BaseServlet.SESSION_CSRF);
                String recu = req.getHeader("X-CSRF-Token");
                if (attendu == null || !attendu.equals(recu)) {
                    refuser(resp, 403, "Jeton CSRF invalide.");
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }

    private void refuser(HttpServletResponse resp, int statut, String message) throws IOException {
        resp.setStatus(statut);
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(Json.toJson(java.util.Map.of("erreur", message)));
    }
}
