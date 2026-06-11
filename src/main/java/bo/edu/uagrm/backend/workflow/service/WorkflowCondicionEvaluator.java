package bo.edu.uagrm.backend.workflow.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Evaluador mínimo de condiciones de conexiones CONDICIONALES.
 *
 * Sintaxis soportada (en {@code condicionEtiqueta}):
 * - DEFAULT | ELSE  → match siempre (fallback)
 * - key == value
 * - key != value
 * - key > value, key >= value, key < value, key <= value (numérico o fecha yyyy-MM-dd)
 * - key contains value (substring, case-insensitive)
 *
 * value puede venir con comillas simples/dobles o sin comillas (número/true/false/texto).
 */
public class WorkflowCondicionEvaluator {

    private static final Pattern BIN =
            Pattern.compile("^\\s*([a-zA-Z0-9_\\-.]+)\\s*(==|!=|>=|<=|>|<|contains)\\s*(.+?)\\s*$");

    public boolean matches(String condicionEtiqueta, Map<String, Object> facts) {
        String c = condicionEtiqueta == null ? "" : condicionEtiqueta.trim();
        if (c.isEmpty()) return false;

        String u = c.toUpperCase(Locale.ROOT);
        if (u.equals("DEFAULT") || u.equals("ELSE")) return true;

        Matcher m = BIN.matcher(c);
        if (!m.matches()) return false;

        String key = m.group(1);
        String op = m.group(2);
        String raw = m.group(3);

        Object left = facts == null ? null : facts.get(key);
        Object right = parseLiteral(raw);

        return switch (op) {
            case "==" -> eq(left, right);
            case "!=" -> !eq(left, right);
            case "contains" -> contains(left, right);
            case ">" -> cmp(left, right) > 0;
            case ">=" -> cmp(left, right) >= 0;
            case "<" -> cmp(left, right) < 0;
            case "<=" -> cmp(left, right) <= 0;
            default -> false;
        };
    }

    private static Object parseLiteral(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if ((s.startsWith("'") && s.endsWith("'")) || (s.startsWith("\"") && s.endsWith("\""))) {
            s = s.substring(1, s.length() - 1);
        }

        String sl = s.toLowerCase(Locale.ROOT);
        if (sl.equals("true")) return Boolean.TRUE;
        if (sl.equals("false")) return Boolean.FALSE;

        try {
            if (s.matches("^-?\\d+$")) return Long.parseLong(s);
            if (s.matches("^-?\\d+\\.\\d+$")) return Double.parseDouble(s);
        } catch (NumberFormatException ignored) {
        }

        // fecha simple (para inputs tipo date del frontend)
        try {
            if (s.matches("^\\d{4}-\\d{2}-\\d{2}$")) return LocalDate.parse(s);
        } catch (DateTimeParseException ignored) {
        }

        return s;
    }

    private static boolean eq(Object a, Object b) {
        if (a instanceof String sa && b instanceof String sb) {
            return sa.trim().equalsIgnoreCase(sb.trim());
        }
        if (a instanceof Number na && b instanceof Number nb) {
            return Double.compare(na.doubleValue(), nb.doubleValue()) == 0;
        }
        if (a instanceof Boolean ba && b instanceof Boolean bb) {
            return ba.equals(bb);
        }
        if (a instanceof LocalDate da && b instanceof LocalDate db) {
            return da.equals(db);
        }
        return Objects.equals(a, b);
    }

    private static boolean contains(Object a, Object b) {
        if (a == null || b == null) return false;
        String sa = String.valueOf(a).toLowerCase(Locale.ROOT);
        String sb = String.valueOf(b).toLowerCase(Locale.ROOT);
        return sa.contains(sb);
    }

    /**
     * Comparación: números o fechas (LocalDate). Si no se puede comparar, retorna 0.
     */
    private static int cmp(Object a, Object b) {
        if (a == null || b == null) return 0;
        if (a instanceof Number na && b instanceof Number nb) {
            return Double.compare(na.doubleValue(), nb.doubleValue());
        }
        if (a instanceof LocalDate da && b instanceof LocalDate db) {
            return da.compareTo(db);
        }
        // fallback: string compare case-insensitive
        String sa = String.valueOf(a).trim().toLowerCase(Locale.ROOT);
        String sb = String.valueOf(b).trim().toLowerCase(Locale.ROOT);
        return sa.compareTo(sb);
    }
}

