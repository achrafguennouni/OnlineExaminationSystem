package ma.ensetm.onlineexam.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Choix;
import ma.ensetm.onlineexam.model.Enseignant;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.TypeQuestion;
import ma.ensetm.onlineexam.service.ImportService;
import ma.ensetm.onlineexam.service.QuestionService;
import ma.ensetm.onlineexam.service.RapportImport;
import ma.ensetm.onlineexam.util.Config;
import ma.ensetm.onlineexam.util.Validation;

/**
 * BF04, BF05, BF14 : banque de questions et importation CSV (réservées à l'enseignant).
 * GET /api/questions[?categorie=&q=&type=] | GET /{id} | GET /categories | GET /import/modele
 * POST (création) | POST /{id}/modifier | POST /{id}/supprimer
 * POST /import/apercu (multipart, champ « fichier ») | POST /import/confirmer
 */
@WebServlet("/api/questions/*")
@MultipartConfig(maxFileSize = 1_048_576, maxRequestSize = 1_200_000)
public class QuestionServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String SESSION_IMPORT = "importQuestionsValides";

    private final transient QuestionService service = new QuestionService();
    private final transient ImportService importService = new ImportService();

    @Override
    protected void traiterGet(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        exiger(req, Enseignant.class);
        if (chemin.length == 0) {
            String type = req.getParameter("type");
            ok(resp, service.lister(req.getParameter("categorie"), req.getParameter("q"),
                    type == null || type.isBlank() ? null : TypeQuestion.depuis(type)));
        } else if (chemin.length == 1 && "categories".equals(chemin[0])) {
            ok(resp, service.categories());
        } else if (chemin.length == 2 && "import".equals(chemin[0]) && "modele".equals(chemin[1])) {
            resp.setContentType("text/csv;charset=UTF-8");
            resp.setHeader("Content-Disposition", "attachment; filename=\"modele_questions.csv\"");
            boolean complet = "complet".equals(req.getParameter("format"));
            resp.getWriter().write("\uFEFF" + (complet ? ImportService.MODELE_CSV_COMPLET : ImportService.MODELE_CSV));
        } else if (chemin.length == 1) {
            ok(resp, service.consulter(id(chemin[0])));
        } else {
            throw introuvable();
        }
    }

    @Override
    protected void traiterPost(HttpServletRequest req, HttpServletResponse resp, String[] chemin) throws Exception {
        exiger(req, Enseignant.class);
        if (chemin.length == 0) {
            ecrire(resp, HttpServletResponse.SC_CREATED, service.ajouter(lireQuestion(req, 0)));
        } else if (chemin.length == 2 && "import".equals(chemin[0])) {
            switch (chemin[1]) {
                case "apercu" -> apercuImport(req, resp);
                case "confirmer" -> confirmerImport(req, resp);
                default -> throw introuvable();
            }
        } else if (chemin.length == 2) {
            int id = id(chemin[0]);
            switch (chemin[1]) {
                case "modifier" -> ok(resp, service.modifier(lireQuestion(req, id)));
                case "supprimer" -> {
                    service.supprimer(id);
                    ok(resp, map("message", "Question supprimée."));
                }
                default -> throw introuvable();
            }
        } else {
            throw introuvable();
        }
    }

    /**
     * Champs attendus : type (QCM par défaut, VRAI_FAUX, OUVERTE), enonce, points, categorie ;
     * QCM : choix (répété) et correct (numéro 1..n du bon choix) ;
     * VRAI_FAUX : bonneReponse (vrai | faux) ; OUVERTE : reponseAttendue (facultatif).
     */
    private Question lireQuestion(HttpServletRequest req, int id) {
        TypeQuestion type = TypeQuestion.depuis(req.getParameter("type"));
        double points = Validation.decimal(req.getParameter("points"), "Les points");
        if (type == TypeQuestion.VRAI_FAUX) {
            String bonne = req.getParameter("bonneReponse");
            if (!"vrai".equalsIgnoreCase(bonne) && !"faux".equalsIgnoreCase(bonne)) {
                throw AppException.requeteInvalide("Indiquez si la bonne réponse est « Vrai » ou « Faux ».");
            }
            return Question.vraiFaux(id, req.getParameter("enonce"), points, req.getParameter("categorie"),
                    "vrai".equalsIgnoreCase(bonne));
        }
        if (type == TypeQuestion.OUVERTE) {
            return new Question(id, req.getParameter("enonce"), points, req.getParameter("categorie"),
                    TypeQuestion.OUVERTE, req.getParameter("reponseAttendue"));
        }
        Question q = new Question(id, req.getParameter("enonce"), points, req.getParameter("categorie"));
        int correct = Validation.entier(req.getParameter("correct"), "La bonne réponse");
        String[] textes = req.getParameterValues("choix");
        if (textes != null) {
            for (int i = 0; i < textes.length; i++) {
                if (!textes[i].isBlank()) { // les lignes vides sont ignorées, la numérotation est conservée
                    q.ajouterChoix(new Choix(textes[i], i + 1 == correct));
                }
            }
        }
        return q;
    }

    /** Étape 1 (UC5/UC6) : lecture et validation du fichier, sans aucune écriture en base (RG13, RG14). */
    private void apercuImport(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Part fichier;
        try {
            fichier = req.getPart("fichier");
        } catch (IllegalStateException e) {
            throw AppException.requeteInvalide("Le fichier est trop volumineux (1 Mo maximum).");
        } catch (ServletException e) {
            throw AppException.requeteInvalide("Requête invalide : un envoi de fichier (multipart) est attendu.");
        }
        if (fichier == null) {
            throw AppException.requeteInvalide("Aucun fichier reçu (champ « fichier »).");
        }
        int max = Config.getInt("import.max.bytes", 1_048_576);
        byte[] contenu = fichier.getInputStream().readNBytes(max + 1);
        RapportImport rapport = importService.analyser(fichier.getSubmittedFileName(), contenu);
        req.getSession().setAttribute(SESSION_IMPORT, new ArrayList<>(rapport.getValides()));
        ok(resp, rapport);
    }

    /** Étape 2 : l'enseignant a validé l'aperçu ; seules les questions valides sont ajoutées à la banque. */
    @SuppressWarnings("unchecked")
    private void confirmerImport(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        HttpSession session = req.getSession(false);
        List<Question> valides = session == null ? null : (List<Question>) session.getAttribute(SESSION_IMPORT);
        if (valides == null || valides.isEmpty()) {
            throw AppException.requeteInvalide("Aucune analyse en attente : importez d'abord un fichier.");
        }
        int nb = service.ajouterEnLot(valides);
        session.removeAttribute(SESSION_IMPORT);
        ok(resp, map("importees", nb));
    }
}
