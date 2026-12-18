package ma.ensetm.onlineexam.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.ensetm.onlineexam.model.EvenementSurveillance;
import ma.ensetm.onlineexam.model.TypeEvenementSurveillance;

/** Accès JDBC à la table EVENEMENT_SURVEILLANCE (BF15, RG16 : lecture réservée à l'enseignant responsable). */
public class SurveillanceDAO {

    public int inserer(EvenementSurveillance e) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "INSERT INTO evenement_surveillance (tentative_id, type, date_evenement) VALUES (?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, e.getTentativeId());
            ps.setString(2, e.getType().name());
            ps.setObject(3, e.getDateEvenement());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                e.setId(rs.getInt(1));
                return e.getId();
            }
        }
    }

    public int compterParTentative(int tentativeId) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT COUNT(*) FROM evenement_surveillance WHERE tentative_id = ?")) {
            ps.setInt(1, tentativeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public List<EvenementSurveillance> listerParTentative(int tentativeId) throws SQLException {
        List<EvenementSurveillance> liste = new ArrayList<>();
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT id, tentative_id, type, date_evenement FROM evenement_surveillance "
                             + "WHERE tentative_id = ? ORDER BY date_evenement, id")) {
            ps.setInt(1, tentativeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new EvenementSurveillance(rs.getInt("id"), rs.getInt("tentative_id"),
                            TypeEvenementSurveillance.valueOf(rs.getString("type")),
                            rs.getObject("date_evenement", LocalDateTime.class)));
                }
            }
        }
        return liste;
    }

    /** BNF11 : suppression des événements plus anciens que la durée de conservation. */
    public int purgerAvant(LocalDateTime limite) throws SQLException {
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement("DELETE FROM evenement_surveillance WHERE date_evenement < ?")) {
            ps.setObject(1, limite);
            return ps.executeUpdate();
        }
    }
}
