package ma.ensetm.onlineexam.util;

import java.util.ArrayList;
import java.util.List;
import ma.ensetm.onlineexam.exception.AppException;

/**
 * Lecteur CSV (RFC 4180 simplifié) : séparateur configurable, champs entre guillemets,
 * guillemets doublés ("") et retours à la ligne dans les champs.
 */
public final class CsvParser {

    /** Un enregistrement CSV avec le numéro de la ligne où il commence. */
    public record Enregistrement(int ligne, List<String> champs) {
    }

    private CsvParser() {
    }

    /** Détecte le séparateur (';' ou ',') d'après la première ligne. */
    public static char detecterSeparateur(String texte) {
        int fin = texte.indexOf('\n');
        String premiere = fin < 0 ? texte : texte.substring(0, fin);
        long pointsVirgules = premiere.chars().filter(c -> c == ';').count();
        long virgules = premiere.chars().filter(c -> c == ',').count();
        return virgules > pointsVirgules ? ',' : ';';
    }

    /** Analyse le texte ; les lignes totalement vides sont ignorées. */
    public static List<Enregistrement> analyser(String texte, char separateur) {
        List<Enregistrement> resultat = new ArrayList<>();
        List<String> champs = new ArrayList<>();
        StringBuilder courant = new StringBuilder();
        boolean entreGuillemets = false;
        int ligne = 1;
        int debutLigne = 1;
        int n = texte.length();

        for (int i = 0; i < n; i++) {
            char c = texte.charAt(i);
            if (entreGuillemets) {
                if (c == '"') {
                    if (i + 1 < n && texte.charAt(i + 1) == '"') {
                        courant.append('"');
                        i++;
                    } else {
                        entreGuillemets = false;
                    }
                } else {
                    if (c == '\n') {
                        ligne++;
                    }
                    courant.append(c);
                }
            } else if (c == '"') {
                entreGuillemets = true;
            } else if (c == separateur) {
                champs.add(courant.toString());
                courant.setLength(0);
            } else if (c == '\n') {
                champs.add(courant.toString());
                courant.setLength(0);
                ajouter(resultat, champs, debutLigne);
                champs = new ArrayList<>();
                ligne++;
                debutLigne = ligne;
            } else if (c != '\r') {
                courant.append(c);
            }
        }
        if (entreGuillemets) {
            throw AppException.requeteInvalide("Fichier CSV invalide : guillemet non fermé (ligne " + debutLigne + ").");
        }
        if (courant.length() > 0 || !champs.isEmpty()) {
            champs.add(courant.toString());
            ajouter(resultat, champs, debutLigne);
        }
        return resultat;
    }

    private static void ajouter(List<Enregistrement> liste, List<String> champs, int ligne) {
        boolean vide = champs.stream().allMatch(String::isBlank);
        if (!vide) {
            liste.add(new Enregistrement(ligne, champs));
        }
    }
}
