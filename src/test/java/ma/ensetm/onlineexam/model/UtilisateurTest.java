package ma.ensetm.onlineexam.model;

import static org.junit.jupiter.api.Assertions.*;

import ma.ensetm.onlineexam.util.PasswordUtil;
import org.junit.jupiter.api.Test;

class UtilisateurTest {

    @Test
    void laFabriqueInstancieLaBonneSpecialisation() {
        assertInstanceOf(Administrateur.class, Utilisateur.creer(Role.ADMINISTRATEUR, 1, "A", "a@x.ma", "h", true));
        assertInstanceOf(Enseignant.class, Utilisateur.creer(Role.ENSEIGNANT, 2, "E", "e@x.ma", "h", true));
        assertInstanceOf(Etudiant.class, Utilisateur.creer(Role.ETUDIANT, 3, "S", "s@x.ma", "h", true));
    }

    @Test
    void polymorphismeRoleEtEspace() {
        Utilisateur u = Utilisateur.creer(Role.ENSEIGNANT, 2, "E", "e@x.ma", "h", true);
        assertEquals(Role.ENSEIGNANT, u.getRole());
        assertEquals("enseignant", u.getEspace());
    }

    @Test
    void connexionRefuseeSiMotDePasseIncorrect() { // L2 §13.1
        Utilisateur u = Utilisateur.creer(Role.ETUDIANT, 3, "S", "s@x.ma", PasswordUtil.hacher("Bonjour123"), true);
        assertTrue(u.seConnecter("Bonjour123"));
        assertFalse(u.seConnecter("Mauvais123"));
    }

    @Test
    void connexionRefuseeSiCompteDesactive() { // L2 §13.1
        Utilisateur u = Utilisateur.creer(Role.ETUDIANT, 3, "S", "s@x.ma", PasswordUtil.hacher("Bonjour123"), false);
        assertFalse(u.seConnecter("Bonjour123"));
    }

    @Test
    void lExportNeContientJamaisLeMotDePasse() {
        Utilisateur u = Utilisateur.creer(Role.ETUDIANT, 3, "S", "s@x.ma", "secret-hash", true);
        assertFalse(u.toMap().containsKey("motDePasse"));
        assertFalse(u.toMap().toString().contains("secret-hash"));
    }

    @Test
    void regleDAutorisationEnseignantEtEtudiant() {
        Enseignant ens = new Enseignant(2, "E", "e@x.ma", "h", true);
        Examen mien = new Examen(1, "T", 30, 10, StatutExamen.BROUILLON, 2);
        Examen autre = new Examen(2, "T", 30, 10, StatutExamen.BROUILLON, 99);
        assertTrue(ens.peutGerer(mien));   // RG02
        assertFalse(ens.peutGerer(autre));

        Etudiant etu = new Etudiant(3, "S", "s@x.ma", "h", true);
        Examen publie = new Examen(3, "T", 30, 10, StatutExamen.PUBLIE, 2);
        assertTrue(etu.peutPasser(publie)); // RG05
        assertFalse(etu.peutPasser(mien));  // brouillon : non accessible
    }
}
