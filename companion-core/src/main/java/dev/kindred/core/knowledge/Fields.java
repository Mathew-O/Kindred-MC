package dev.kindred.core.knowledge;

import java.util.ArrayList;
import java.util.List;

/**
 * A record's fields in one relation's value (F-32b1): joined by '|', each escaped so that any text survives the round
 * trip; a null kept apart from an empty text.
 */
final class Fields {
    private Fields() { }

    private static final String NULL = "%0";

    static String join(Object... fields) {
        var out = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) out.append('|');
            out.append(fields[i] == null ? NULL : escape(fields[i].toString()));
        }
        return out.toString();
    }

    static List<String> split(String value) {
        var out = new ArrayList<String>();
        int start = 0;
        for (int i = 0; i <= value.length(); i++) {
            if (i == value.length() || value.charAt(i) == '|') {
                String part = value.substring(start, i);
                out.add(part.equals(NULL) ? null : unescape(part));
                start = i + 1;
            }
        }
        return out;
    }

    private static String escape(String s) {
        return s.replace("%", "%25").replace("|", "%7C");
    }

    private static String unescape(String s) {
        return s.replace("%7C", "|").replace("%25", "%");
    }

    static long longOf(String s) { return Long.parseLong(s); }

    static int intOf(String s) { return Integer.parseInt(s); }
}
