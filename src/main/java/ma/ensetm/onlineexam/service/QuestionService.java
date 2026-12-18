package ma.ensetm.onlineexam.service;

import java.sql.SQLException;
import java.util.List;
import ma.ensetm.onlineexam.dao.QuestionDAO;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Question;

/** BF04 / BF05 : gestion de la banque de questions réutilisables. */
public class QuestionService {

    private final QuestionDAO dao;

    public QuestionService() {
        this(new QuestionDAO());
    }

    public QuestionService(QuestionDAO dao) {
        this.dao = dao;
    }

    public List<Question> lister(String categorie, String recherche) throws SQLException {
        return dao.lister(categorie, recherche);
    }

    public List<Question> lister(String categorie, String recherche, ma.ensetm.onlineexam.model.TypeQuestion type)
            throws SQLException {
        return dao.lister(categorie, recherche, type);
    }

    public List<String> categories() throws SQLException {
        return dao.categories();
    }

    public Question consulter(int id) throws SQLException {
        Question q = dao.trouverParId(id);
        if (q == null) {
            throw AppException.introuvable("Question introuvable.");
        }
        return q;
    }

    public Question ajouter(Question q) throws SQLException {
        q.verifier();
        dao.inserer(q);
        return consulter(q.getId());
    }

    /** Importation validée : insertion atomique de toutes les questions (RG14). */
    public int ajouterEnLot(List<Question> questions) throws SQLException {
        if (questions.isEmpty()) {
            throw AppException.requeteInvalide("Aucune question valide à importer.");
        }
        for (Question q : questions) {
            q.verifier();
        }
        return dao.insererEnLot(questions);
    }

    public Question modifier(Question q) throws SQLException {
        consulter(q.getId());
        if (dao.compterExamensNonBrouillon(q.getId()) > 0) {
            throw AppException.conflit("Cette question est utilisée dans un examen publié ou terminé : "
                    + "elle ne peut plus être modifiée.");
        }
        q.verifier();
        dao.mettreAJour(q);
        return consulter(q.getId());
    }

    public void supprimer(int id) throws SQLException {
        consulter(id);
        if (dao.compterExamens(id) > 0) {
            throw AppException.conflit("Cette question est utilisée dans un examen : "
                    + "retirez-la d'abord des examens concernés.");
        }
        dao.supprimer(id);
    }
}
