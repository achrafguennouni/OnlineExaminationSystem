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
import ma.ensetm.onlineexam.model.Reponse;
import ma.ensetm.onlineexam.model.StatutTentative;
import ma.ensetm.onlineexam.model.Tentative;

/** Accès JDBC aux tables TENTATIVE et REPONSE. */
public class TentativeDAO {

    private static final String SELECT = "SELECT t.id, t.debut, t.fin, t.statut, t.etudiant_id, t.examen_id, "
            + "e.duree_minutes, e.date_fermeture FROM tentative t JOIN examen e ON e.id = t.examen_id ";

    private Tentative mapper(ResultSet rs) throws SQLException {
        return new Tentative(rs.getInt("id"), rs.getObject("debut", LocalDateTime.class),
                rs.getObject("fin", LocalDateTime.class), StatutTentative.valueOf(rs.getString("statut")),
                rs.getInt("etudiant_id"), rs.getInt("examen_id"), rs.getInt("duree_minutes"),
                rs.getObject("date_fermeture", LocalDateTime.class));
    }

    /** L2 §8.3 : creerTentative() — enregistre le début de la tentative. */
    public int creerTentative(Tentative t) throws SQLException {
        String sql = "INSERT INTO tentative (debut, statut, etudiant_id, examen_id) VALUES (?, ?, ?, ?)";
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setObject(1, t.getDebut());
            ps.setString(2, t.getStatut().name());
            ps.setInt(3, t.getEtudiantId());
            ps.setInt(4, t.getExamenId());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public Tentative trouverParId(int id) throws SQLException {
        return unique(SELECT + "WHERE t.id = ?", id);
    }

    public Tentative trouverEnCours(int etudiantId, int examenId) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     SELECT + "WHERE t.etudiant_id = ? AND t.examen_id = ? AND t.statut = 'EN_COURS' LIMIT 1")) {
            ps.setInt(1, etudiantId);
            ps.setInt(2, examenId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    private Tentative unique(String sql, int param) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    public int compter(int etudiantId, int examenId) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT COUNT(*) FROM tentative WHERE etudiant_id = ? AND examen_id = ?")) {
            ps.setInt(1, etudiantId);
            ps.setInt(2, examenId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Toutes les tentatives encore en cours (pour la soumission automatique à expiration). */
    public List<Tentative> listerEnCours() throws SQLException {
        return lister(SELECT + "WHERE t.statut = 'EN_COURS'");
    }

    /** Tentatives soumises mais non encore corrigées (reprise après incident). */
    public List<Tentative> listerSoumisesNonCorrigees() throws SQLException {
        return lister(SELECT + "WHERE t.statut = 'SOUMISE'");
    }

    private List<Tentative> lister(String sql) throws SQLException {
        List<Tentative> liste = new ArrayList<>();
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapper(rs));
            }
        }
        return liste;
    }

    /** Sauvegarde (ou remplace) la réponse d'une question : une seule réponse par (tentative, question). */
    public void enregistrerReponse(int tentativeId, int questionId, int choixId) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            upsert(cn, tentativeId, questionId, choixId);
        }
    }

    /** Sauvegarde (ou remplace) la réponse écrite d'une question ouverte. */
    public void enregistrerReponseTexte(int tentativeId, int questionId, String texte) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            upsertTexte(cn, tentativeId, questionId, texte);
        }
    }

    /** Sauvegarde un lot de réponses dans une transaction (soumission finale). */
    public void enregistrerReponses(int tentativeId, Map<Integer, Integer> reponses) throws SQLException {
        enregistrerReponses(tentativeId, reponses, Map.of());
    }

    /** Sauvegarde un lot de réponses (choix et textes) dans une transaction (soumission finale). */
    public void enregistrerReponses(int tentativeId, Map<Integer, Integer> reponses, Map<Integer, String> textes)
            throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                for (Map.Entry<Integer, Integer> e : reponses.entrySet()) {
                    upsert(cn, tentativeId, e.getKey(), e.getValue());
                }
                for (Map.Entry<Integer, String> e : textes.entrySet()) {
                    upsertTexte(cn, tentativeId, e.getKey(), e.getValue());
                }
                cn.commit();
            } catch (SQLException | RuntimeException ex) {
                cn.rollback();
                throw ex;
            }
        }
    }

    private void upsert(Connection cn, int tentativeId, int questionId, int choixId) throws SQLException {
        String sql = "INSERT INTO reponse (tentative_id, question_id, choix_id) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE choix_id = VALUES(choix_id)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, tentativeId);
            ps.setInt(2, questionId);
            ps.setInt(3, choixId);
            ps.executeUpdate();
        }
    }

    private void upsertTexte(Connection cn, int tentativeId, int questionId, String texte) throws SQLException {
        String sql = "INSERT INTO reponse (tentative_id, question_id, reponse_texte) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE reponse_texte = VALUES(reponse_texte)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, tentativeId);
            ps.setInt(2, questionId);
            ps.setString(3, texte);
            ps.executeUpdate();
        }
    }

    private static final String SELECT_REPONSE = "SELECT id, tentative_id, question_id, choix_id, reponse_texte, "
            + "points_obtenus, commentaire FROM reponse ";

    private Reponse mapperReponse(ResultSet rs) throws SQLException {
        int choix = rs.getInt("choix_id");
        Integer choixId = rs.wasNull() ? null : choix;
        double pts = rs.getDouble("points_obtenus");
        Double points = rs.wasNull() ? null : pts;
        return new Reponse(rs.getInt("id"), rs.getInt("tentative_id"), rs.getInt("question_id"),
                choixId, rs.getString("reponse_texte"), points, rs.getString("commentaire"));
    }

    public List<Reponse> reponsesDe(int tentativeId) throws SQLException {
        List<Reponse> liste = new ArrayList<>();
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(SELECT_REPONSE + "WHERE tentative_id = ?")) {
            ps.setInt(1, tentativeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapperReponse(rs));
                }
            }
        }
        return liste;
    }

    /**
     * Réponses de toutes les tentatives soumises d'un examen, regroupées par tentative
     * (statistiques par question). Les tentatives en cours sont exclues.
     */
    public Map<Integer, List<Reponse>> reponsesParTentativeDeLExamen(int examenId) throws SQLException {
        Map<Integer, List<Reponse>> m = new LinkedHashMap<>();
        try (Connection cn = ConnexionDB.getConnection()) {
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT id FROM tentative WHERE examen_id = ? AND statut IN ('EN_CORRECTION','CORRIGEE') ORDER BY id")) {
                ps.setInt(1, examenId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        m.put(rs.getInt(1), new ArrayList<>());
                    }
                }
            }
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT r.id, r.tentative_id, r.question_id, r.choix_id, r.reponse_texte, r.points_obtenus, "
                            + "r.commentaire FROM reponse r JOIN tentative t ON t.id = r.tentative_id "
                            + "WHERE t.examen_id = ? AND t.statut IN ('EN_CORRECTION','CORRIGEE')")) {
                ps.setInt(1, examenId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Reponse r = mapperReponse(rs);
                        m.computeIfAbsent(r.getTentativeId(), k -> new ArrayList<>()).add(r);
                    }
                }
            }
        }
        return m;
    }

    /** Réponses sauvegardées sous forme {questionId -> choixId} (reprise d'une tentative). */
    public Map<Integer, Integer> reponsesSauvegardees(int tentativeId) throws SQLException {
        Map<Integer, Integer> m = new LinkedHashMap<>();
        for (Reponse r : reponsesDe(tentativeId)) {
            if (r.getChoixId() != null) {
                m.put(r.getQuestionId(), r.getChoixId());
            }
        }
        return m;
    }

    /** Réponses écrites sauvegardées {questionId -> texte} (reprise d'une tentative). */
    public Map<Integer, String> textesSauvegardes(int tentativeId) throws SQLException {
        Map<Integer, String> m = new LinkedHashMap<>();
        for (Reponse r : reponsesDe(tentativeId)) {
            if (r.getReponseTexte() != null) {
                m.put(r.getQuestionId(), r.getReponseTexte());
            }
        }
        return m;
    }

    /**
     * Correction manuelle : enregistre les points et commentaires attribués par l'enseignant.
     * Crée la ligne de réponse si l'étudiant n'avait rien écrit.
     */
    public void noterReponses(int tentativeId, Map<Integer, Double> points, Map<Integer, String> commentaires)
            throws SQLException {
        String sql = "INSERT INTO reponse (tentative_id, question_id, points_obtenus, commentaire) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE points_obtenus = VALUES(points_obtenus), commentaire = VALUES(commentaire)";
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                for (Map.Entry<Integer, Double> e : points.entrySet()) {
                    ps.setInt(1, tentativeId);
                    ps.setInt(2, e.getKey());
                    if (e.getValue() == null) {
                        ps.setNull(3, java.sql.Types.DECIMAL);
                    } else {
                        ps.setDouble(3, e.getValue());
                    }
                    ps.setString(4, commentaires.get(e.getKey()));
                    ps.addBatch();
                }
                ps.executeBatch();
                cn.commit();
            } catch (SQLException | RuntimeException ex) {
                cn.rollback();
                throw ex;
            }
        }
    }

    /**
     * Passe la tentative à SOUMISE de façon atomique. Retourne false si elle n'était plus EN_COURS
     * (soumission concurrente) : évite une double soumission/correction.
     */
    public boolean marquerSoumise(int tentativeId, LocalDateTime fin) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "UPDATE tentative SET statut = 'SOUMISE', fin = ? WHERE id = ? AND statut = 'EN_COURS'")) {
            ps.setObject(1, fin);
            ps.setInt(2, tentativeId);
            return ps.executeUpdate() == 1;
        }
    }
}
