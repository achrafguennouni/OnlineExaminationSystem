package ma.ensetm.onlineexam.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.ensetm.onlineexam.model.Choix;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.TypeQuestion;

/** Accès JDBC aux tables QUESTION et CHOIX (banque de questions, BF05 ; types QCM, Vrai/Faux, ouverte). */
public class QuestionDAO {

    private static final String SELECT_QUESTION = "SELECT q.id, q.enonce, q.points, q.categorie, q.type, q.reponse_attendue FROM question q ";

    private Question mapperQuestion(ResultSet rs) throws SQLException {
        return new Question(rs.getInt("id"), rs.getString("enonce"), rs.getDouble("points"), rs.getString("categorie"),
                TypeQuestion.depuis(rs.getString("type")), rs.getString("reponse_attendue"));
    }

    /** Charge les choix de toutes les questions données en une seule requête. */
    private void chargerChoix(Connection cn, Map<Integer, Question> parId) throws SQLException {
        if (parId.isEmpty()) {
            return;
        }
        String marques = String.join(",", java.util.Collections.nCopies(parId.size(), "?"));
        String sql = "SELECT id, texte, est_correct, question_id FROM choix WHERE question_id IN (" + marques
                + ") ORDER BY id";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            int i = 1;
            for (Integer id : parId.keySet()) {
                ps.setInt(i++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Question q = parId.get(rs.getInt("question_id"));
                    q.ajouterChoix(new Choix(rs.getInt("id"), rs.getString("texte"),
                            rs.getBoolean("est_correct"), rs.getInt("question_id")));
                }
            }
        }
    }

    private List<Question> executerEtCharger(Connection cn, PreparedStatement ps) throws SQLException {
        Map<Integer, Question> parId = new LinkedHashMap<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Question q = mapperQuestion(rs);
                parId.put(q.getId(), q);
            }
        }
        chargerChoix(cn, parId);
        return new ArrayList<>(parId.values());
    }

    public Question trouverParId(int id) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(SELECT_QUESTION + "WHERE q.id = ?")) {
            ps.setInt(1, id);
            List<Question> r = executerEtCharger(cn, ps);
            return r.isEmpty() ? null : r.get(0);
        }
    }

    /** Liste filtrée par catégorie (optionnelle) et mot-clé de l'énoncé (optionnel). */
    public List<Question> lister(String categorie, String recherche) throws SQLException {
        return lister(categorie, recherche, null);
    }

    /** Liste filtrée par catégorie, mot-clé et type de question (filtres optionnels). */
    public List<Question> lister(String categorie, String recherche, TypeQuestion type) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_QUESTION).append("WHERE 1=1 ");
        List<String> params = new ArrayList<>();
        if (type != null) {
            sql.append("AND q.type = ? ");
            params.add(type.name());
        }
        if (categorie != null && !categorie.isBlank()) {
            sql.append("AND q.categorie = ? ");
            params.add(categorie);
        }
        if (recherche != null && !recherche.isBlank()) {
            sql.append("AND q.enonce LIKE ? ");
            params.add("%" + recherche.trim() + "%");
        }
        sql.append("ORDER BY q.id DESC");
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            return executerEtCharger(cn, ps);
        }
    }

    /** Questions d'un examen (avec bonnes réponses : usage serveur uniquement). */
    public List<Question> listerParExamen(int examenId) throws SQLException {
        String sql = SELECT_QUESTION + "JOIN examen_question eq ON eq.question_id = q.id "
                + "WHERE eq.examen_id = ? ORDER BY q.id";
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, examenId);
            return executerEtCharger(cn, ps);
        }
    }

    /** Retourne les questions existantes parmi les identifiants fournis. */
    public List<Question> trouverParIds(Collection<Integer> ids) throws SQLException {
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        String marques = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
        String sql = SELECT_QUESTION + "WHERE q.id IN (" + marques + ") ORDER BY q.id";
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            int i = 1;
            for (Integer id : ids) {
                ps.setInt(i++, id);
            }
            return executerEtCharger(cn, ps);
        }
    }

    public List<String> categories() throws SQLException {
        String sql = "SELECT DISTINCT categorie FROM question WHERE categorie IS NOT NULL AND categorie <> '' ORDER BY categorie";
        List<String> liste = new ArrayList<>();
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(rs.getString(1));
            }
        }
        return liste;
    }

    /** Insère une question et ses choix dans une même transaction. */
    public int inserer(Question q) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                int id = insererSansCommit(cn, q);
                cn.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** Importation : toutes les questions sont insérées ou aucune (RG14). */
    public int insererEnLot(List<Question> questions) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                for (Question q : questions) {
                    insererSansCommit(cn, q);
                }
                cn.commit();
                return questions.size();
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    private int insererSansCommit(Connection cn, Question q) throws SQLException {
        String sql = "INSERT INTO question (enonce, points, categorie, type, reponse_attendue) VALUES (?, ?, ?, ?, ?)";
        int id;
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, q.getEnonce());
            ps.setDouble(2, q.getPoints());
            ps.setString(3, q.getCategorie());
            ps.setString(4, q.getType().name());
            ps.setString(5, q.getReponseAttendue());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                id = rs.getInt(1);
            }
        }
        q.setId(id);
        insererChoix(cn, id, q.getChoix());
        return id;
    }

    private void insererChoix(Connection cn, int questionId, List<Choix> choix) throws SQLException {
        if (choix.isEmpty()) {
            return; // question ouverte
        }
        String sql = "INSERT INTO choix (texte, est_correct, question_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            for (Choix c : choix) {
                ps.setString(1, c.getTexte());
                ps.setBoolean(2, c.estCorrect());
                ps.setInt(3, questionId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Met à jour la question et remplace ses choix (transaction). */
    public void mettreAJour(Question q) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(
                        "UPDATE question SET enonce = ?, points = ?, categorie = ?, type = ?, reponse_attendue = ? "
                                + "WHERE id = ?")) {
                    ps.setString(1, q.getEnonce());
                    ps.setDouble(2, q.getPoints());
                    ps.setString(3, q.getCategorie());
                    ps.setString(4, q.getType().name());
                    ps.setString(5, q.getReponseAttendue());
                    ps.setInt(6, q.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement("DELETE FROM choix WHERE question_id = ?")) {
                    ps.setInt(1, q.getId());
                    ps.executeUpdate();
                }
                insererChoix(cn, q.getId(), q.getChoix());
                cn.commit();
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    public boolean supprimer(int id) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement("DELETE FROM question WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0; // les choix sont supprimés en cascade
        }
    }

    /** Nombre d'examens (tous statuts) utilisant la question. */
    public int compterExamens(int questionId) throws SQLException {
        return compter("SELECT COUNT(*) FROM examen_question WHERE question_id = ?", questionId);
    }

    /** Nombre d'examens publiés ou terminés utilisant la question (modification interdite). */
    public int compterExamensNonBrouillon(int questionId) throws SQLException {
        return compter("SELECT COUNT(*) FROM examen_question eq JOIN examen e ON e.id = eq.examen_id "
                + "WHERE eq.question_id = ? AND e.statut <> 'BROUILLON'", questionId);
    }

    private int compter(String sql, int id) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
