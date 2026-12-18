package ma.ensetm.onlineexam.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import ma.ensetm.onlineexam.exception.AppException;
import ma.ensetm.onlineexam.util.CsvParser.Enregistrement;
import org.junit.jupiter.api.Test;

class CsvParserTest {

    @Test
    void lectureSimpleAvecPointVirgule() {
        List<Enregistrement> r = CsvParser.analyser("a;b;c\n1;2;3\n", ';');
        assertEquals(2, r.size());
        assertEquals(List.of("1", "2", "3"), r.get(1).champs());
        assertEquals(2, r.get(1).ligne());
    }

    @Test
    void champsEntreGuillemetsAvecSeparateurEtGuillemetsDoubles() {
        List<Enregistrement> r = CsvParser.analyser("\"a;b\";\"dit \"\"oui\"\"\"\n", ';');
        assertEquals(List.of("a;b", "dit \"oui\""), r.get(0).champs());
    }

    @Test
    void retourALaLigneDansUnChampEtNumerotation() {
        List<Enregistrement> r = CsvParser.analyser("x;y\n\"ligne1\nligne2\";z\nfin;fin\n", ';');
        assertEquals("ligne1\nligne2", r.get(1).champs().get(0));
        assertEquals(4, r.get(2).ligne());
    }

    @Test
    void finDeLigneWindowsEtLignesVidesIgnorees() {
        List<Enregistrement> r = CsvParser.analyser("a;b\r\n\r\n1;2\r\n", ';');
        assertEquals(2, r.size());
        assertEquals(List.of("1", "2"), r.get(1).champs());
    }

    @Test
    void guillemetNonFermeLeveUneException() {
        assertThrows(AppException.class, () -> CsvParser.analyser("a;\"b\n", ';'));
    }

    @Test
    void detectionDuSeparateur() {
        assertEquals(';', CsvParser.detecterSeparateur("a;b;c\n"));
        assertEquals(',', CsvParser.detecterSeparateur("a,b,c\n"));
    }
}
