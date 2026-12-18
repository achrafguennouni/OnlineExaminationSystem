package ma.ensetm.onlineexam.service;

import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.model.Choix;
import ma.ensetm.onlineexam.model.Question;
import ma.ensetm.onlineexam.model.TypeQuestion;
import ma.ensetm.onlineexam.util.Config;
import ma.ensetm.onlineexam.util.CsvParser;
import ma.ensetm.onlineexam.util.CsvParser.Enregistrement;
import ma.ensetm.onlineexam.util.Validation;

/**
 * BF14 : importation de questions depuis un fichier CSV, avec validation AVANT insertion.
 *
 * <p>Format accepté (UTF-8, séparateur « ; » ou « , », en-tête obligatoire) :
 * <pre>
 * enonce;categorie;points;choix1;choix2;choix3;choix4;choix5;choix6;bonne_reponse
 * </pre>
 * Les colonnes enonce, points, choix1, choix2 et bonne_reponse sont obligatoires ; « bonne_reponse » est le
 * numéro (1 à 6) du choix correct. Colonnes facultatives : « type » (QCM par défaut, VRAI_FAUX ou OUVERTE)
 * et « reponse_attendue » (question ouverte). Pour une question Vrai/Faux, bonne_reponse vaut « vrai » ou
 * « faux » (les colonnes de choix sont ignorées) ; pour une question ouverte, choix et bonne_reponse sont
 * laissés vides. Cette classe n'écrit RIEN en base : les lignes invalides sont signalées
 * sans modifier les données existantes (RG14), l'insertion est faite après confirmation de l'enseignant.
 */
public class ImportService {

    public static final String MODELE_CSV =
            "enonce;categorie;points;choix1;choix2;choix3;choix4;choix5;choix6;bonne_reponse\n"
            + "\"Quel mot-clé Java déclare une constante ?\";Java;2;const;final;static;volatile;;;2\n"
            + "\"Quelle interface représente une liste ordonnée ?\";Collections;1;List;Set;Map;Queue;;;1\n";

    /** Modèle étendu avec les colonnes facultatives « type » et « reponse_attendue ». */
    public static final String MODELE_CSV_COMPLET =
            "type;enonce;categorie;points;choix1;choix2;choix3;choix4;choix5;choix6;bonne_reponse;reponse_attendue\n"
            + "QCM;\"Quel mot-clé Java déclare une constante ?\";Java;2;const;final;static;volatile;;;2;\n"
            + "VRAI_FAUX;\"Une interface Java peut contenir des méthodes default.\";Java;1;;;;;;;vrai;\n"
            + "OUVERTE;\"Expliquez la différence entre surcharge et redéfinition.\";POO;4;;;;;;;;"
            + "\"Surcharge : même nom, paramètres différents ; redéfinition : même signature dans une sous-classe.\"\n";

    private static final int NB_CHOIX_MAX = 6;
    private static final String[] COLONNES_OBLIGATOIRES = {"enonce", "points", "choix1", "choix2", "bonne_reponse"};

    /** Analyse un fichier : contrôle le nom, la taille, l'encodage puis chaque ligne. */
    public RapportImport analyser(String nomFichier, byte[] contenu) {
        verifierFichier(nomFichier, contenu);
        return analyserTexte(decoder(contenu));
    }

    void verifierFichier(String nomFichier, byte[] contenu) {
        if (nomFichier == null || !nomFichier.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw AppException.requeteInvalide("Format de fichier non accepté : un fichier .csv est attendu.");
        }
        if (contenu == null || contenu.length == 0) {
            throw AppException.requeteInvalide("Le fichier est vide.");
        }
        if (contenu.length > Config.getInt("import.max.bytes", 1_048_576)) {
            throw AppException.requeteInvalide("Le fichier est trop volumineux (1 Mo maximum).");
        }
    }

    private String decoder(byte[] contenu) {
        try {
            String texte = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(contenu)).toString();
            return texte.startsWith("\uFEFF") ? texte.substring(1) : texte; // retire le BOM éventuel
        } catch (CharacterCodingException e) {
            throw AppException.requeteInvalide("Le fichier doit être encodé en UTF-8.");
        }
    }

    /** Analyse du contenu texte (méthode séparée pour faciliter les tests unitaires). */
    public RapportImport analyserTexte(String texte) {
        char sep = CsvParser.detecterSeparateur(texte);
        List<Enregistrement> lignes = CsvParser.analyser(texte, sep);
        if (lignes.isEmpty()) {
            throw AppException.requeteInvalide("Le fichier ne contient aucune donnée.");
        }
        Map<String, Integer> colonnes = lireEntete(lignes.get(0));
        int nbDonnees = lignes.size() - 1;
        if (nbDonnees == 0) {
            throw AppException.requeteInvalide("Le fichier ne contient aucune question (en-tête seul).");
        }
        if (nbDonnees > Config.getInt("import.max.lines", 500)) {
            throw AppException.requeteInvalide("Trop de lignes : " + Config.getInt("import.max.lines", 500)
                    + " questions maximum par fichier.");
        }

        RapportImport rapport = new RapportImport();
        rapport.setTotalLignes(nbDonnees);
        for (Enregistrement ligne : lignes.subList(1, lignes.size())) {
            try {
                rapport.ajouterValide(lireQuestion(ligne, colonnes));
            } catch (AppException e) {
                rapport.ajouterErreur(ligne.ligne(), e.getMessage());
            }
        }
        return rapport;
    }

    private Map<String, Integer> lireEntete(Enregistrement entete) {
        Map<String, Integer> colonnes = new HashMap<>();
        for (int i = 0; i < entete.champs().size(); i++) {
            colonnes.put(entete.champs().get(i).trim().toLowerCase(Locale.ROOT), i);
        }
        StringBuilder manquantes = new StringBuilder();
        for (String c : COLONNES_OBLIGATOIRES) {
            if (!colonnes.containsKey(c)) {
                manquantes.append(manquantes.length() > 0 ? ", " : "").append(c);
            }
        }
        if (manquantes.length() > 0) {
            throw AppException.requeteInvalide("En-tête invalide : colonne(s) manquante(s) : " + manquantes + ".");
        }
        return colonnes;
    }

    private Question lireQuestion(Enregistrement ligne, Map<String, Integer> colonnes) {
        String enonce = champ(ligne, colonnes, "enonce");
        if (enonce.isBlank()) {
            throw AppException.requeteInvalide("L'énoncé est vide.");
        }
        double points = Validation.decimal(champ(ligne, colonnes, "points"), "Les points");
        String categorie = champ(ligne, colonnes, "categorie");
        TypeQuestion type = TypeQuestion.depuis(champ(ligne, colonnes, "type"));
        if (type == TypeQuestion.VRAI_FAUX) {
            String bonneVF = champ(ligne, colonnes, "bonne_reponse").toLowerCase(Locale.ROOT);
            boolean vrai;
            if (bonneVF.equals("vrai") || bonneVF.equals("v") || bonneVF.equals("1") || bonneVF.equals("true")) {
                vrai = true;
            } else if (bonneVF.equals("faux") || bonneVF.equals("f") || bonneVF.equals("2") || bonneVF.equals("false")) {
                vrai = false;
            } else {
                throw AppException.requeteInvalide("Question Vrai/Faux : bonne_reponse doit valoir « vrai » ou « faux ».");
            }
            Question vf = Question.vraiFaux(0, enonce, points, categorie.isBlank() ? null : categorie, vrai);
            vf.verifier();
            return vf;
        }
        if (type == TypeQuestion.OUVERTE) {
            String attendue = champ(ligne, colonnes, "reponse_attendue");
            Question ouverte = new Question(0, enonce, points, categorie.isBlank() ? null : categorie,
                    TypeQuestion.OUVERTE, attendue.isBlank() ? null : attendue);
            ouverte.verifier();
            return ouverte;
        }

        Question q = new Question(0, enonce, points, categorie.isBlank() ? null : categorie);
        int numeroBonne = Validation.entier(champ(ligne, colonnes, "bonne_reponse"), "La colonne bonne_reponse");
        Choix bonne = null;
        for (int i = 1; i <= NB_CHOIX_MAX; i++) {
            String texte = champ(ligne, colonnes, "choix" + i);
            if (texte.isBlank()) {
                if (i == numeroBonne) {
                    throw AppException.requeteInvalide("La bonne réponse désigne le choix " + i + " qui est vide.");
                }
                continue;
            }
            Choix c = new Choix(texte, i == numeroBonne);
            if (i == numeroBonne) {
                bonne = c;
            }
            q.ajouterChoix(c);
        }
        if (bonne == null) {
            throw AppException.requeteInvalide("bonne_reponse doit être un numéro de choix compris entre 1 et "
                    + NB_CHOIX_MAX + ".");
        }
        q.verifier(); // mêmes règles que la saisie manuelle (2 choix minimum, 1 bonne réponse, points >= 0...)
        return q;
    }

    private String champ(Enregistrement ligne, Map<String, Integer> colonnes, String nom) {
        Integer index = colonnes.get(nom);
        if (index == null || index >= ligne.champs().size()) {
            return "";
        }
        return ligne.champs().get(index).trim();
    }
}
