package ma.ensetm.onlineexam.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import ma.ensetm.onlineexam.model.Role;
import ma.ensetm.onlineexam.model.Utilisateur;

/** Accès JDBC à la table UTILISATEUR (requêtes préparées uniquement : protection contre l'injection SQL). */
public class UtilisateurDAO {

    private static final String COLONNES = "id, nom, email, mot_de_passe, role, actif";

    private Utilisateur mapper(ResultSet rs) throws SQLException {
        return Utilisateur.creer(Role.valueOf(rs.getString("role")), rs.getInt("id"), rs.getString("nom"),
                rs.getString("email"), rs.getString("mot_de_passe"), rs.getBoolean("actif"));
    }

    public Utilisateur trouverParEmail(String email) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM utilisateur WHERE email = ?";
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    public Utilisateur trouverParId(int id) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM utilisateur WHERE id = ?";
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    public boolean emailExiste(String email) throws SQLException {
        String sql = "SELECT id FROM utilisateur WHERE email = ?";
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Vrai si l'email appartient à un AUTRE utilisateur que {@code idExclu}. */
    public boolean emailExistePourAutre(String email, int idExclu) throws SQLException {
        String sql = "SELECT id FROM utilisateur WHERE email = ? AND id <> ?";
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setInt(2, idExclu);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Utilisateur> lister() throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM utilisateur ORDER BY nom";
        List<Utilisateur> liste = new ArrayList<>();
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapper(rs));
            }
        }
        return liste;
    }

    public int inserer(Utilisateur u) throws SQLException {
        String sql = "INSERT INTO utilisateur (nom, email, mot_de_passe, role, actif) VALUES (?, ?, ?, ?, ?)";
        try (Connection cn = ConnexionDB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getNom());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getMotDePasse());
            ps.setString(4, u.getRole().name());
            ps.setBoolean(5, u.isActif());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void mettreAJour(Utilisateur u) throws SQLException {
        String sql = "UPDATE utilisateur SET nom = ?, email = ?, mot_de_passe = ?, role = ?, actif = ? WHERE id = ?";
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, u.getNom());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getMotDePasse());
            ps.setString(4, u.getRole().name());
            ps.setBoolean(5, u.isActif());
            ps.setInt(6, u.getId());
            ps.executeUpdate();
        }
    }

    public void changerActif(int id, boolean actif) throws SQLException {
        String sql = "UPDATE utilisateur SET actif = ? WHERE id = ?";
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setBoolean(1, actif);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public boolean supprimer(int id) throws SQLException {
        String sql = "DELETE FROM utilisateur WHERE id = ?";
        try (Connection cn = ConnexionDB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}
