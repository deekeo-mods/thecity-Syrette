package syrette;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 작은 JSON 파서(thecity_compat 0.5.0에서 가져옴, 같은 저자·MIT). // 주석·끝 쉼표를 느슨하게 읽음.
 * 결과: 객체 = Map, 배열 = List, 문자열 = String, 숫자 = Double, true/false = Boolean, null = null.
 * (Gson을 안 쓰는 이유: 컴파일 환경에 Gson jar가 없어서. 읽기만 하면 돼서 직접 만듦)
 */
public final class JsonLite {
    private final String s;
    private int i;

    private JsonLite(String s) { this.s = s; }

    /** 읽다가 틀린 곳이 있으면 null */
    public static Object parse(String text) {
        try {
            JsonLite p = new JsonLite(text);
            p.skip();
            return p.value();
        } catch (RuntimeException e) {
            return null;
        }
    }

    // 공백과 주석(// … , /* … */) 건너뛰기
    private void skip() {
        while (i < s.length()) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c) || c == '﻿') { i++; continue; }
            if (c == '/' && i + 1 < s.length() && s.charAt(i + 1) == '/') {
                while (i < s.length() && s.charAt(i) != '\n') i++;
                continue;
            }
            if (c == '/' && i + 1 < s.length() && s.charAt(i + 1) == '*') {
                int e = s.indexOf("*/", i + 2);
                i = e < 0 ? s.length() : e + 2;
                continue;
            }
            break;
        }
    }

    private Object value() {
        char c = s.charAt(i);
        if (c == '{') return object();
        if (c == '[') return array();
        if (c == '"') return string();
        if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
        if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
        if (s.startsWith("null", i)) { i += 4; return null; }
        return number();
    }

    private Map<String, Object> object() {
        Map<String, Object> m = new LinkedHashMap<>();
        i++;
        skip();
        while (s.charAt(i) != '}') {
            String k = string();
            skip();
            if (s.charAt(i) != ':') throw new RuntimeException("':' 없음");
            i++;
            skip();
            m.put(k, value());
            skip();
            if (s.charAt(i) == ',') { i++; skip(); }
        }
        i++;
        return m;
    }

    private List<Object> array() {
        List<Object> l = new ArrayList<>();
        i++;
        skip();
        while (s.charAt(i) != ']') {
            l.add(value());
            skip();
            if (s.charAt(i) == ',') { i++; skip(); }
        }
        i++;
        return l;
    }

    private String string() {
        if (s.charAt(i) != '"') throw new RuntimeException("문자열 아님");
        StringBuilder b = new StringBuilder();
        i++;
        while (true) {
            char c = s.charAt(i++);
            if (c == '"') break;
            if (c == '\\') {
                char n = s.charAt(i++);
                switch (n) {
                    case 'n' -> b.append('\n');
                    case 't' -> b.append('\t');
                    case 'r' -> b.append('\r');
                    case 'b' -> b.append('\b');
                    case 'f' -> b.append('\f');
                    case 'u' -> { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                    default -> b.append(n);
                }
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }

    private Double number() {
        int st = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        if (st == i) throw new RuntimeException("알 수 없는 값");
        return Double.parseDouble(s.substring(st, i));
    }

    // ---- 꺼내 쓰기 도우미 ----

    @SuppressWarnings("unchecked")
    public static Map<String, Object> obj(Object o, String key) {
        if (!(o instanceof Map)) return null;
        Object v = ((Map<String, Object>) o).get(key);
        return v instanceof Map ? (Map<String, Object>) v : null;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> arr(Object o, String key) {
        if (!(o instanceof Map)) return null;
        Object v = ((Map<String, Object>) o).get(key);
        return v instanceof List ? (List<Object>) v : null;
    }

    @SuppressWarnings("unchecked")
    public static String str(Object o, String key) {
        if (!(o instanceof Map)) return null;
        Object v = ((Map<String, Object>) o).get(key);
        return v == null ? null : String.valueOf(v);
    }

    /** 숫자. "1.15"처럼 따옴표로 적힌 숫자도 읽음. "infinite"는 아주 큰 수 */
    @SuppressWarnings("unchecked")
    public static Float num(Object o, String key) {
        if (!(o instanceof Map)) return null;
        Object v = ((Map<String, Object>) o).get(key);
        if (v instanceof Double d) return d.floatValue();
        if (v instanceof String t) {
            if (t.equalsIgnoreCase("infinite")) return Float.MAX_VALUE;
            try { return Float.parseFloat(t.trim()); } catch (NumberFormatException e) { return null; }
        }
        return null;
    }

    /** 참/거짓. "true" 문자열도 참 */
    @SuppressWarnings("unchecked")
    public static Boolean bool(Object o, String key) {
        if (!(o instanceof Map)) return null;
        Object v = ((Map<String, Object>) o).get(key);
        if (v instanceof Boolean b) return b;
        if (v instanceof String t) return Boolean.parseBoolean(t.trim());
        return null;
    }

    /** 0.5.4: 읽은 값을 다시 JSON 글자로(TaCZ 부착물 수치 읽기 readJson에 넘기려고) */
    @SuppressWarnings("unchecked")
    public static String toJson(Object o) {
        StringBuilder b = new StringBuilder();
        write(b, o);
        return b.toString();
    }

    @SuppressWarnings("unchecked")
    private static void write(StringBuilder b, Object o) {
        if (o == null) { b.append("null"); return; }
        if (o instanceof Map<?, ?> m) {
            b.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!first) b.append(',');
                first = false;
                quote(b, String.valueOf(e.getKey()));
                b.append(':');
                write(b, e.getValue());
            }
            b.append('}');
        } else if (o instanceof List<?> l) {
            b.append('[');
            for (int k = 0; k < l.size(); k++) { if (k > 0) b.append(','); write(b, l.get(k)); }
            b.append(']');
        } else if (o instanceof Double d) {
            if (d == Math.rint(d) && Math.abs(d) < 1e15) b.append((long) (double) d); else b.append(d);
        } else if (o instanceof Boolean) {
            b.append(o);
        } else {
            quote(b, String.valueOf(o));
        }
    }

    private static void quote(StringBuilder b, String t) {
        b.append('"');
        for (char c : t.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> b.append(c);
            }
        }
        b.append('"');
    }
}
