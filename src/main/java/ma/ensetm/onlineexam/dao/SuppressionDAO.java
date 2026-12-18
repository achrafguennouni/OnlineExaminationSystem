package ma.ensetm.onlineexam.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * V3 : suppression d'un examen ou d'un compte AVEC toutes les données qui en dépendent
 * (tentatives, réponses, résultats, événements de surveillance, examens d'un enseignant).
 * Tout est fait dans une seule transaction : soit tout est supprimé, soit rien.
 * Les suppressions sont explicites, ce qui fonctionne même sur une base dont les clés étrangères
 * n'ont pas encore été passées en ON DELETE CASCADE (database/migration_v3.sql).
 */
public class SuppressionDAO {

    /* Filtres de sélection des tentatives concernées (sous-requêtes paramétrées par un seul id). */
    private static final String TENTATIVES_EXAMEN = "SELECT id FROM tentative WHERE examen_id = ?";
    private static final String TENTATIVES_ETUDIANT = "SELECT id FROM tentative WHERE etudiant_id = ?";
    private static final String TENTATIVES_ENSEIGNANT =
            "SELECT t.id FROM tentative t JOIN examen e ON e.id = t.examen_id WHERE e.enseignant_id = ?";

    /* Suppression des tentatives elles-mêmes, pour chacun des filtres ci-dessus. */
    private static final String SUPPR_TENTATIVES_EXAMEN = "DELETE FROM tentative WHERE examen_id = ?";
    private static final String SUPPR_TENTATIVES_ETUDIANT = "DELETE FROM tentative WHERE etudiant_id = ?";
    private static final String SUPPR_TENTATIVES_ENSEIGNANT =
            "DELETE t FROM tentative t JOIN examen e ON e.id = t.examen_id WHERE e.enseignant_id = ?";

    /** Nombre de tentatives (et d'étudiants distincts) qui seront supprimées avec l'examen. */
    public Map<String, Object> impactExamen(int examenId) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT COUNT(*), COUNT(DISTINCT etudiant_id) FROM tentative WHERE examen_id = ?")) {
            ps.setInt(1, examenId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                m.put("nbTentatives", rs.getInt(1));
                m.put("nbEtudiants", rs.getInt(2));
            }
        }
        return m;
    }

    /**
     * Données supprimées avec un compte : examens créés (enseignant), tentatives passées (étudiant)
     * et tentatives des étudiants sur les examens de l'enseignant.
     */
    public Map<String, Object> impactUtilisateur(int utilisateurId) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        try (Connection cn = ConnexionDB.getConnection()) {
            m.put("nbExamens", compter(cn, "SELECT COUNT(*) FROM examen WHERE enseignant_id = ?", utilisateurId));
            m.put("nbTentativesPassees", compter(cn, "SELECT COUNT(*) FROM tentative WHERE etudiant_id = ?", utilisateurId));
            m.put("nbTentativesSurExamens", compter(cn,
                    "SELECT COUNT(*) FROM tentative t JOIN examen e ON e.id = t.examen_id WHERE e.enseignant_id = ?",
                    utilisateurId));
        }
        return m;
    }

    /** Supprime l'examen, ses tentatives (réponses, résultats, surveillance) et ses liens aux questions. */
    public boolean supprimerExamen(int examenId) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                supprimerTentatives(cn, TENTATIVES_EXAMEN, SUPPR_TENTATIVES_EXAMEN, examenId);
                executer(cn, "DELETE FROM examen_question WHERE examen_id = ?", examenId);
                boolean ok = executer(cn, "DELETE FROM examen WHERE id = ?", examenId) > 0;
                cn.commit();
                return ok;
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /**
     * Supprime un compte et tout ce qui en dépend : ses tentatives (étudiant), ses examens et
     * les tentatives des étudiants sur ces examens (enseignant). Les questions de la banque sont conservées.
     */
    public boolean supprimerUtilisateur(int utilisateurId) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                supprimerTentatives(cn, TENTATIVES_ETUDIANT, SUPPR_TENTATIVES_ETUDIANT, utilisateurId);
                supprimerTentatives(cn, TENTATIVES_ENSEIGNANT, SUPPR_TENTATIVES_ENSEIGNANT, utilisateurId);
                executer(cn, "DELETE eq FROM examen_question eq JOIN examen e ON e.id = eq.examen_id "
                        + "WHERE e.enseignant_id = ?", utilisateurId);
                executer(cn, "DELETE FROM examen WHERE enseignant_id = ?", utilisateurId);
                boolean ok = executer(cn, "DELETE FROM utilisateur WHERE id = ?", utilisateurId) > 0;
                cn.commit();
                return ok;
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** Supprime les tentatives choisies par le filtre et leurs données (ordre imposé par les clés étrangères). */
    private void supprimerTentatives(Connection cn, String filtre, String suppression, int id) throws SQLException {
        String cible = " WHERE tentative_id IN (" + filtre + ")";
        executer(cn, "DELETE FROM reponse" + cible, id);
        executer(cn, "DELETE FROM resultat" + cible, id);
        executer(cn, "DELETE FROM evenement_surveillance" + cible, id);
        executer(cn, suppression, id);
    }

    private int executer(Connection cn, String sql, int id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    private int compter(Connection cn, String sql, int id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
