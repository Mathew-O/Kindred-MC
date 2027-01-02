package dev.kindred.core.experience;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In plain terms: reads one line of a recording back, and refuses it if it is not written exactly as it should be.
 *
 * Technical: a strict JSON reader for the validator, as core has no library for it: whole numbers as {@link Long}, others
 * as {@link Double}; a repeated key, a number out of range, anything after the value and deep nesting are refused.
 */
final class JsonReader {
    private static final int MAX_DEPTH = 16;
    private final String text;
    private int at;

    private JsonReader(String text) { this.text = text; }

    /** The object a line holds; {@link IllegalArgumentException} if it holds anything else. */
    @SuppressWarnings("unchecked")
    static Map<String, Object> object(String line) {
        var reader = new JsonReader(line);
        Object value = reader.value(0);
        if (reader.at != line.length() || !(value instanceof Map)) throw reader.bad();
        return (Map<String, Object>) value;
    }

    private IllegalArgumentException bad() { return new IllegalArgumentException("not JSON at character " + at); }

    private char next() {
        if (at >= text.length()) throw bad();
        return text.charAt(at++);
    }

    private boolean took(char wanted) {
        if (at >= text.length() || text.charAt(at) != wanted) return false;
        at++;
        return true;
    }

    private Object value(int depth) {
        if (depth > MAX_DEPTH || at >= text.length()) throw bad();
        return switch (text.charAt(at)) {
            case '{' -> map(depth);
            case '[' -> list(depth);
            case '"' -> string();
            case 't' -> word("true", true);
            case 'f' -> word("false", false);
            case 'n' -> word("null", null);
            default -> number();
        };
    }

    private Object word(String word, Object value) {
        if (!text.startsWith(word, at)) throw bad();
        at += word.length();
        return value;
    }

    private Map<String, Object> map(int depth) {
        at++;
        var map = new LinkedHashMap<String, Object>();
        if (took('}')) return map;
        do {
            if (at >= text.length() || text.charAt(at) != '"') throw bad();
            String key = string();
            if (!took(':') || map.containsKey(key)) throw bad();
            map.put(key, value(depth + 1));
        } while (took(','));
        if (!took('}')) throw bad();
        return map;
    }

    private List<Object> list(int depth) {
        at++;
        var list = new ArrayList<>();
        if (took(']')) return list;
        do list.add(value(depth + 1)); while (took(','));
        if (!took(']')) throw bad();
        return list;
    }

    private String string() {
        at++;
        var out = new StringBuilder();
        for (char c = next(); c != '"'; c = next()) {
            if (c < 0x20) throw bad();
            if (c != '\\') {
                out.append(c);
                continue;
            }
            switch (next()) {
                case '"' -> out.append('"');
                case '\\' -> out.append('\\');
                case '/' -> out.append('/');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                case 't' -> out.append('\t');
                case 'u' -> {
                    int code = 0;
                    for (int i = 0; i < 4; i++) {
                        int digit = Character.digit(next(), 16);
                        if (digit < 0) throw bad();
                        code = code * 16 + digit;
                    }
                    out.append((char) code);
                }
                default -> throw bad();
            }
        }
        return out.toString();
    }

    private Object number() {
        int from = at;
        while (at < text.length() && "+-.eE0123456789".indexOf(text.charAt(at)) >= 0) at++;
        String digits = text.substring(from, at);
        if (digits.matches("-?(0|[1-9][0-9]*)")) {
            try {
                return Long.parseLong(digits);
            } catch (NumberFormatException tooLarge) {
                throw bad();
            }
        }
        if (!digits.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")) throw bad();
        double number = Double.parseDouble(digits);
        if (!Double.isFinite(number)) throw bad();
        return number;
    }
}
