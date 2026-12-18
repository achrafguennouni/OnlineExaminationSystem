package ma.ensetm.onlineexam.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.ensetm.onlineexam.model.Examen;
import ma.ensetm.onlineexam.model.StatutExamen;

/** Accès JDBC aux tables EXAMEN et EXAMEN_QUESTION. */
public class ExamenDAO {

    private static final String SELECT = "SELECT e.id, e.titre, e.duree_minutes, e.bareme, e.statut, e.enseignant_id, "
            + "e.date_ouverture, e.date_fermeture, e.surveillance_active, "
            + "u.nom AS enseignant_nom, "
            + "(SELECT COUNT(*) FROM examen_question eq JOIN question q ON q.id = eq.question_id "
            + " WHERE eq.examen_id = e.id AND q.type = 'OUVERTE') AS nb_ouvertes, "
            + "(SELECT COUNT(*) FROM examen_question eq WHERE eq.examen_id = e.id) AS nb_questions, "
            + "(SELECT COALESCE(SUM(q.points), 0) FROM examen_question eq JOIN question q ON q.id = eq.question_id "
            + " WHERE eq.examen_id = e.id) AS total_points "
            + "FROM examen e JOIN utilisateur u ON u.id = e.enseignant_id ";

    private Examen mapper(ResultSet rs) throws SQLException {
        Examen e = new Examen(rs.getInt("id"), rs.getString("titre"), rs.getInt("duree_minutes"),
                rs.getDouble("bareme"), StatutExamen.valueOf(rs.getString("statut")), rs.getInt("enseignant_id"));
        e.setEnseignantNom(rs.getString("enseignant_nom"));
        e.setResume(rs.getInt("nb_questions"), rs.getDouble("total_points"));
        e.setNbQuestionsOuvertes(rs.getInt("nb_ouvertes"));
        e.chargerPlanification(rs.getObject("date_ouverture", LocalDateTime.class), rs.getObject("date_fermeture", LocalDateTime.class));
        e.setSurveillanceActive(rs.getBoolean("surveillance_active"));
        return e;
    }

    public Examen trouverParId(int id) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(SELECT + "WHERE e.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    public List<Examen> listerParEnseignant(int enseignantId) throws SQLException {
        return lister(SELECT + "WHERE e.enseignant_id = ? ORDER BY e.id DESC", enseignantId);
    }

    /** Examens accessibles aux étudiants (statut PUBLIE). */
    public List<Examen> listerPublies() throws SQLException {
        return lister(SELECT + "WHERE e.statut = 'PUBLIE' ORDER BY e.id DESC", null);
    }

    private List<Examen> lister(String sql, Integer param) throws SQLException {
        List<Examen> liste = new ArrayList<>();
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            if (param != null) {
                ps.setInt(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    public List<Integer> questionIdsDe(int examenId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT question_id FROM examen_question WHERE examen_id = ? ORDER BY question_id")) {
            ps.setInt(1, examenId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    /** Insère l'examen et ses associations dans une transaction (L2 §8.2 : insererExamenEtQuestions). */
    public int insererExamenEtQuestions(Examen examen, List<Integer> questionIds) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO examen (titre, duree_minutes, bareme, statut, enseignant_id, date_ouverture, "
                                + "date_fermeture, surveillance_active) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, examen.getTitre());
                    ps.setInt(2, examen.getDureeMinutes());
                    ps.setDouble(3, examen.getBareme());
                    ps.setString(4, examen.getStatut().name());
                    ps.setInt(5, examen.getEnseignantId());
                    ps.setObject(6, examen.getDateOuverture());
                    ps.setObject(7, examen.getDateFermeture());
                    ps.setBoolean(8, examen.isSurveillanceActive());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        id = rs.getInt(1);
                    }
                }
                associer(cn, id, questionIds);
                cn.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** Met à jour la configuration (titre, durée, barème) et remplace les questions associées. */
    public void mettreAJour(Examen examen, List<Integer> questionIds) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(
                        "UPDATE examen SET titre = ?, duree_minutes = ?, bareme = ?, date_ouverture = ?, "
                                + "date_fermeture = ?, surveillance_active = ? WHERE id = ?")) {
                    ps.setString(1, examen.getTitre());
                    ps.setInt(2, examen.getDureeMinutes());
                    ps.setDouble(3, examen.getBareme());
                    ps.setObject(4, examen.getDateOuverture());
                    ps.setObject(5, examen.getDateFermeture());
                    ps.setBoolean(6, examen.isSurveillanceActive());
                    ps.setInt(7, examen.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement("DELETE FROM examen_question WHERE examen_id = ?")) {
                    ps.setInt(1, examen.getId());
                    ps.executeUpdate();
                }
                associer(cn, examen.getId(), questionIds);
                cn.commit();
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    private void associer(Connection cn, int examenId, List<Integer> questionIds) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "INSERT INTO examen_question (examen_id, question_id) VALUES (?, ?)")) {
            for (Integer qid : questionIds) {
                ps.setInt(1, examenId);
                ps.setInt(2, qid);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void changerStatut(int examenId, StatutExamen statut) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement("UPDATE examen SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setInt(2, examenId);
            ps.executeUpdate();
        }
    }

    /** Reprogrammation des dates (possible aussi pour un examen publié) et de la surveillance. */
    public void mettreAJourPlanification(Examen examen) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "UPDATE examen SET date_ouverture = ?, date_fermeture = ?, surveillance_active = ? WHERE id = ?")) {
            ps.setObject(1, examen.getDateOuverture());
            ps.setObject(2, examen.getDateFermeture());
            ps.setBoolean(3, examen.isSurveillanceActive());
            ps.setInt(4, examen.getId());
            ps.executeUpdate();
        }
    }

    /** Passe à TERMINE les examens publiés dont la date de fermeture est atteinte. Retourne le nombre. */
    public int terminerExamensFermes(LocalDateTime maintenant) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "UPDATE examen SET statut = 'TERMINE' WHERE statut = 'PUBLIE' "
                             + "AND date_fermeture IS NOT NULL AND date_fermeture <= ?")) {
            ps.setObject(1, maintenant);
            return ps.executeUpdate();
        }
    }

    public boolean supprimer(int examenId) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement("DELETE FROM examen WHERE id = ?")) {
            ps.setInt(1, examenId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean aDesTentatives(int examenId) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM tentative WHERE examen_id = ? LIMIT 1")) {
            ps.setInt(1, examenId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
