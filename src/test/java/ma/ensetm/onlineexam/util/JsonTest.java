package ma.ensetm.onlineexam.util;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonTest {

    @Test
    void objetsEtTableaux() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("a", 1);
        m.put("b", List.of("x", "y"));
        m.put("c", null);
        m.put("d", true);
        assertEquals("{\"a\":1,\"b\":[\"x\",\"y\"],\"c\":null,\"d\":true}", Json.toJson(m));
    }

    @Test
    void echappementDesCaracteresSpeciaux() {
        assertEquals("\"a\\\"b\\\\c\\n\"", Json.toJson("a\"b\\c\n"));
        assertFalse(Json.toJson("<script>").contains("<")); // protection XSS
    }

    @Test
    void dateEtNombresSpeciaux() {
        assertEquals("\"2026-12-05 10:30:00\"", Json.toJson(LocalDateTime.of(2026, 12, 5, 10, 30)));
        assertEquals("null", Json.toJson(Double.NaN));
        assertEquals("12.5", Json.toJson(12.5));
    }
}
