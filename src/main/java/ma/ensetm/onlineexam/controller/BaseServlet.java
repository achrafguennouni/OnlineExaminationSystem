package ma.ensetm.onlineexam.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Utilisateur;
import ma.ensetm.onlineexam.util.Json;
import ma.ensetm.onlineexam.util.Validation;

/**
 * Classe de base des contrôleurs : réponses JSON, gestion centralisée des erreurs et contrôle des rôles.
 * Les sous-classes implémentent {@link #traiterGet} / {@link #traiterPost}. Toutes les modifications
 * passent par POST (formulaires « application/x-www-form-urlencoded »), protégées par le jeton CSRF.
 */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    public static final String SESSION_UTILISATEUR = "utilisateur";
    public static final String SESSION_CSRF = "csrfToken";

    protected void traiterGet(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        throw AppException.introuvable("Ressource introuvable.");
    }

    protected void traiterPost(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        throw AppException.introuvable("Ressource introuvable.");
    }

    @Override
    protected final void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        executer(req, resp, true);
    }

    @Override
    protected final void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        executer(req, resp, false);
    }

    private void executer(HttpServletRequest req, HttpServletResponse resp, boolean get) throws IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");
        try {
            String[] chemin = chemin(req);
            if (get) {
                traiterGet(req, resp, chemin);
            } else {
                traiterPost(req, resp, chemin);
            }
        } catch (AppException e) {
            erreur(resp, e.getStatut(), e.getMessage());
        } catch (SQLException e) {
            log("Erreur SQL : " + e.getMessage(), e);
            erreur(resp, 500, "Erreur d'accès aux données. Veuillez réessayer.");
        } catch (Exception e) {
            log("Erreur inattendue : " + e.getMessage(), e);
            erreur(resp, 500, "Erreur interne du serveur.");
        }
    }

    // ------------------------------------------------------------------ Aides

    protected static String[] chemin(HttpServletRequest req) {
        String info = req.getPathInfo();
        if (info == null || info.isBlank() || "/".equals(info)) {
            return new String[0];
        }
        List<String> segments = new ArrayList<>();
        for (String s : info.split("/")) {
            if (!s.isEmpty()) {
                segments.add(s);
            }
        }
        return segments.toArray(new String[0]);
    }

    protected static int id(String segment) {
        try {
            return Integer.parseInt(segment);
        } catch (NumberFormatException e) {
            throw AppException.introuvable("Ressource introuvable.");
        }
    }

    protected static AppException introuvable() {
        return AppException.introuvable("Ressource introuvable.");
    }

    protected static int entier(HttpServletRequest req, String nom) {
        return Validation.entier(req.getParameter(nom), "Le paramètre « " + nom + " »");
    }

    protected static List<Integer> entiers(HttpServletRequest req, String nom) {
        List<Integer> liste = new ArrayList<>();
        String[] valeurs = req.getParameterValues(nom);
        if (valeurs != null) {
            for (String v : valeurs) {
                liste.add(Validation.entier(v, "Le paramètre « " + nom + " »"));
            }
        }
        return liste;
    }

    /** Utilisateur connecté (la session est déjà vérifiée par SecurityFilter). */
    protected static Utilisateur utilisateur(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        Object u = session == null ? null : session.getAttribute(SESSION_UTILISATEUR);
        if (u == null) {
            throw AppException.nonAuthentifie("Authentification requise.");
        }
        return (Utilisateur) u;
    }

    /** Vérifie côté serveur le rôle de l'utilisateur (BNF09) et retourne l'objet typé. */
    protected static <T extends Utilisateur> T exiger(HttpServletRequest req, Class<T> type) {
        Utilisateur u = utilisateur(req);
        if (!type.isInstance(u)) {
            throw AppException.interdit("Accès interdit : votre rôle ne permet pas cette opération.");
        }
        return type.cast(u);
    }

    protected static Map<String, Object> map(Object... paires) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < paires.length; i += 2) {
            m.put(String.valueOf(paires[i]), paires[i + 1]);
        }
        return m;
    }

    protected static void ecrire(HttpServletResponse resp, int statut, Object corps) throws IOException {
        resp.setStatus(statut);
        resp.getWriter().write(Json.toJson(corps));
    }

    protected static void ok(HttpServletResponse resp, Object corps) throws IOException {
        ecrire(resp, HttpServletResponse.SC_OK, corps);
    }

    protected static void erreur(HttpServletResponse resp, int statut, String message) throws IOException {
        if (resp.isCommitted()) {
            return;
        }
        resp.reset();
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");
        ecrire(resp, statut, map("erreur", message));
    }
}
