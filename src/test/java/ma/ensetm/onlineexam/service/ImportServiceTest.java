package ma.ensetm.onlineexam.service;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import ma.ensetm.onlineexam.exception.AppException;
import org.junit.jupiter.api.Test;

class ImportServiceTest {

    private static final String ENTETE =
            "enonce;categorie;points;choix1;choix2;choix3;choix4;choix5;choix6;bonne_reponse\n";

    private final ImportService service = new ImportService();

    @Test
    void leModeleFourniEstValide() {
        RapportImport r = service.analyserTexte(ImportService.MODELE_CSV);
        assertEquals(2, r.getValides().size());
        assertTrue(r.getErreurs().isEmpty());
        assertEquals("final", r.getValides().get(0).getChoixCorrect().orElseThrow().getTexte());
    }

    @Test
    void questionIncompleteSignaleeSansBloquerLesAutres() { // L2 §13.1
        String csv = ENTETE
                + "Q valide;Java;1;a;b;;;;;1\n"
                + ";Java;1;a;b;;;;;1\n"                // énoncé vide
                + "Un seul choix;Java;1;a;;;;;;1\n"    // moins de deux choix
                + "Mauvaise bonne réponse;Java;1;a;b;;;;;5\n"
                + "Points invalides;Java;abc;a;b;;;;;1\n"
                + "Bonne réponse vide;Java;1;a;b;;;;;3\n";
        RapportImport r = service.analyserTexte(csv);
        assertEquals(1, r.getValides().size());
        assertEquals(5, r.getErreurs().size());
        assertEquals(3, r.getErreurs().get(0).ligne()); // numéro de ligne du fichier
    }

    @Test
    void separateurVirguleEtVirguleDecimaleDansPoints() {
        String csv = "enonce,points,choix1,choix2,bonne_reponse\n\"Q, avec virgule\",\"1,5\",oui,non,1\n";
        RapportImport r = service.analyserTexte(csv);
        assertEquals(1, r.getValides().size());
        assertEquals(1.5, r.getValides().get(0).getPoints());
        assertEquals("Q, avec virgule", r.getValides().get(0).getEnonce());
    }

    @Test
    void enteteIncompletRefuse() {
        AppException e = assertThrows(AppException.class,
                () -> service.analyserTexte("enonce;points\nQ;1\n"));
        assertTrue(e.getMessage().contains("choix1"));
    }

    @Test
    void fichierSansDonneeRefuse() {
        assertThrows(AppException.class, () -> service.analyserTexte(ENTETE));
        assertThrows(AppException.class, () -> service.analyserTexte(""));
    }

    @Test
    void formatNonAccepteRejeteAvecMessageExplicite() { // L2 §13.1
        byte[] contenu = "x".getBytes(StandardCharsets.UTF_8);
        AppException e = assertThrows(AppException.class, () -> service.analyser("questions.xlsx", contenu));
        assertTrue(e.getMessage().contains("csv"));
        assertThrows(AppException.class, () -> service.analyser(null, contenu));
        assertThrows(AppException.class, () -> service.analyser("vide.csv", new byte[0]));
    }

    @Test
    void encodageNonUtf8Refuse() {
        byte[] latin1 = (ENTETE + "Qu\u00e9;;1;a;b;;;;;1\n").getBytes(StandardCharsets.ISO_8859_1);
        assertThrows(AppException.class, () -> service.analyser("q.csv", latin1));
    }

    @Test
    void bomUtf8EstSupporte() {
        byte[] contenu = ("\uFEFF" + ImportService.MODELE_CSV).getBytes(StandardCharsets.UTF_8);
        assertEquals(2, service.analyser("modele.csv", contenu).getValides().size());
    }

    @Test
    void importDesTroisTypesDeQuestions() {
        RapportImport r = new ImportService().analyserTexte(ImportService.MODELE_CSV_COMPLET);
        assertEquals(3, r.getTotalLignes());
        assertEquals(3, r.getValides().size(), () -> r.getErreurs().toString());
        assertEquals(ma.ensetm.onlineexam.model.TypeQuestion.QCM, r.getValides().get(0).getType());
        assertEquals(ma.ensetm.onlineexam.model.TypeQuestion.VRAI_FAUX, r.getValides().get(1).getType());
        assertEquals("Vrai", r.getValides().get(1).getChoixCorrect().orElseThrow().getTexte());
        assertEquals(ma.ensetm.onlineexam.model.TypeQuestion.OUVERTE, r.getValides().get(2).getType());
        assertNotNull(r.getValides().get(2).getReponseAttendue());
    }

    @Test
    void vraiFauxInvalideSignale() {
        String csv = "type;enonce;points;choix1;choix2;bonne_reponse\nVRAI_FAUX;Énoncé;1;;;peut-être\n";
        RapportImport r = new ImportService().analyserTexte(csv);
        assertEquals(0, r.getValides().size());
        assertEquals(1, r.getErreurs().size());
    }
}
