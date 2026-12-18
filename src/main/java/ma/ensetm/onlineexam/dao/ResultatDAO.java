package ma.ensetm.onlineexam.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.ensetm.onlineexam.model.Resultat;
import ma.ensetm.onlineexam.model.StatutTentative;

/** Accès JDBC à la table RESULTAT et requêtes de consultation (BF13). */
public class ResultatDAO {

    private static final String SELECT_VUE = "SELECT t.id AS tentative_id, t.statut, t.debut, t.fin, "
            + "e.id AS examen_id, e.titre, e.bareme, r.score, r.date_calcul, "
            + "u.id AS etudiant_id, u.nom AS etudiant_nom, u.email AS etudiant_email, "
            + "(SELECT COUNT(*) FROM evenement_surveillance es WHERE es.tentative_id = t.id) AS nb_alertes "
            + "FROM tentative t JOIN examen e ON e.id = t.examen_id "
            + "JOIN utilisateur u ON u.id = t.etudiant_id "
            + "LEFT JOIN resultat r ON r.tentative_id = t.id ";

    public Resultat trouverParTentative(int tentativeId) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT id, score, date_calcul, tentative_id FROM resultat WHERE tentative_id = ?")) {
            ps.setInt(1, tentativeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Resultat(rs.getInt("id"), rs.getDouble("score"),
                        rs.getObject("date_calcul", LocalDateTime.class), rs.getInt("tentative_id"));
            }
        }
    }

    /** L2 §8.4 : enregistrerResultat(score) — insère le résultat et passe la tentative à CORRIGEE (transaction). */
    public int enregistrerResultat(Resultat r) throws SQLException {
        return enregistrerResultat(r, StatutTentative.CORRIGEE, Map.of());
    }

    /**
     * Enregistre le résultat, les points obtenus question par question (correction automatique)
     * et le nouveau statut de la tentative (CORRIGEE, ou EN_CORRECTION si des questions ouvertes
     * attendent la correction manuelle), dans une même transaction.
     */
    public int enregistrerResultat(Resultat r, StatutTentative statut, Map<Integer, Double> pointsParQuestion)
            throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO resultat (score, date_calcul, tentative_id) VALUES (?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setDouble(1, r.getScore());
                    ps.setObject(2, r.getDateCalcul());
                    ps.setInt(3, r.getTentativeId());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        id = rs.getInt(1);
                    }
                }
                ecrirePoints(cn, r.getTentativeId(), pointsParQuestion);
                try (PreparedStatement ps = cn.prepareStatement("UPDATE tentative SET statut = ? WHERE id = ?")) {
                    ps.setString(1, statut.name());
                    ps.setInt(2, r.getTentativeId());
                    ps.executeUpdate();
                }
                cn.commit();
                r.setId(id);
                return id;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    private void ecrirePoints(Connection cn, int tentativeId, Map<Integer, Double> points) throws SQLException {
        if (points.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = cn.prepareStatement(
                "UPDATE reponse SET points_obtenus = ? WHERE tentative_id = ? AND question_id = ?")) {
            for (Map.Entry<Integer, Double> e : points.entrySet()) {
                ps.setDouble(1, e.getValue());
                ps.setInt(2, tentativeId);
                ps.setInt(3, e.getKey());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Après une correction manuelle : met à jour le score et le statut de la tentative (transaction). */
    public void mettreAJourScore(int tentativeId, double score, StatutTentative statut) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(
                        "UPDATE resultat SET score = ?, date_calcul = ? WHERE tentative_id = ?")) {
                    ps.setDouble(1, score);
                    ps.setObject(2, LocalDateTime.now());
                    ps.setInt(3, tentativeId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement("UPDATE tentative SET statut = ? WHERE id = ?")) {
                    ps.setString(1, statut.name());
                    ps.setInt(2, tentativeId);
                    ps.executeUpdate();
                }
                cn.commit();
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** Une ligne de la vue des résultats pour une tentative donnée (ou null). */
    public Map<String, Object> ligneTentative(int tentativeId) throws SQLException {
        List<Map<String, Object>> l = lister(SELECT_VUE + "WHERE t.id = ?", tentativeId);
        return l.isEmpty() ? null : l.get(0);
    }

    /** RG11 : le filtre sur l'étudiant est appliqué dans la requête SQL. */
    public List<Map<String, Object>> listerParEtudiant(int etudiantId) throws SQLException {
        return lister(SELECT_VUE + "WHERE t.etudiant_id = ? ORDER BY t.debut DESC", etudiantId);
    }

    /** RG12 : résultats de tous les examens d'un enseignant. */
    public List<Map<String, Object>> listerParEnseignant(int enseignantId) throws SQLException {
        return lister(SELECT_VUE + "WHERE e.enseignant_id = ? ORDER BY t.debut DESC", enseignantId);
    }

    public List<Map<String, Object>> listerParExamen(int examenId) throws SQLException {
        return lister(SELECT_VUE + "WHERE e.id = ? ORDER BY u.nom, t.debut", examenId);
    }

    private List<Map<String, Object>> lister(String sql, int param) throws SQLException {
        List<Map<String, Object>> liste = new ArrayList<>();
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("tentativeId", rs.getInt("tentative_id"));
                    m.put("statut", rs.getString("statut"));
                    m.put("debut", rs.getObject("debut", LocalDateTime.class));
                    m.put("fin", rs.getObject("fin", LocalDateTime.class));
                    m.put("examenId", rs.getInt("examen_id"));
                    m.put("examenTitre", rs.getString("titre"));
                    m.put("bareme", rs.getDouble("bareme"));
                    double score = rs.getDouble("score");
                    m.put("score", rs.wasNull() ? null : score);
                    m.put("dateCalcul", rs.getObject("date_calcul", LocalDateTime.class));
                    m.put("etudiantId", rs.getInt("etudiant_id"));
                    m.put("etudiantNom", rs.getString("etudiant_nom"));
                    m.put("etudiantEmail", rs.getString("etudiant_email"));
                    m.put("nbAlertes", rs.getInt("nb_alertes"));
                    liste.add(m);
                }
            }
        }
        return liste;
    }
}
