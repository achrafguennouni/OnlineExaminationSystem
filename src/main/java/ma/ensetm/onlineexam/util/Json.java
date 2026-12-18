package ma.ensetm.onlineexam.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import ma.ensetm.onlineexam.model.Exportable;

/**
 * Sérialiseur JSON minimal (aucune bibliothèque externe).
 * Types pris en charge : null, String, Number, Boolean, Enum, LocalDateTime,
 * Map, Iterable, tableaux d'objets et {@link Exportable}.
 */
public final class Json {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Json() {
    }

    public static String toJson(Object valeur) {
        StringBuilder sb = new StringBuilder();
        ecrire(sb, valeur);
        return sb.toString();
    }

    private static void ecrire(StringBuilder sb, Object o) {
        if (o == null) {
            sb.append("null");
        } else if (o instanceof String s) {
            chaine(sb, s);
        } else if (o instanceof Boolean b) {
            sb.append(b.booleanValue());
        } else if (o instanceof Number n) {
            double d = n.doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                sb.append("null");
            } else {
                sb.append(n);
            }
        } else if (o instanceof Enum<?> e) {
            chaine(sb, e.name());
        } else if (o instanceof LocalDateTime dt) {
            chaine(sb, dt.format(FORMAT_DATE));
        } else if (o instanceof Exportable ex) {
            ecrire(sb, ex.toMap());
        } else if (o instanceof Map<?, ?> m) {
            sb.append('{');
            boolean premier = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!premier) {
                    sb.append(',');
                }
                premier = false;
                chaine(sb, String.valueOf(e.getKey()));
                sb.append(':');
                ecrire(sb, e.getValue());
            }
            sb.append('}');
        } else if (o instanceof Iterable<?> it) {
            sb.append('[');
            boolean premier = true;
            for (Object x : it) {
                if (!premier) {
                    sb.append(',');
                }
                premier = false;
                ecrire(sb, x);
            }
            sb.append(']');
        } else if (o instanceof Object[] tab) {
            sb.append('[');
            for (int i = 0; i < tab.length; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                ecrire(sb, tab[i]);
            }
            sb.append(']');
        } else {
            chaine(sb, o.toString());
        }
    }

    private static void chaine(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<' -> sb.append("\\u003c");
                case '>' -> sb.append("\\u003e");
                case '&' -> sb.append("\\u0026");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }
}
