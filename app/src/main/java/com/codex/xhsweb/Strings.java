package com.codex.xhsweb;

/**
 * Runtime table for sealed string literals injected by tools/stringseal/SealStrings.java.
 * The sealed blob lives in StringTable (rewritten at build time after R8 input is compiled).
 */
final class Strings {
    private static String[] table;

    private Strings() {
    }

    static String get(int id) {
        String[] t = table;
        if (t == null) t = load();
        return t[id];
    }

    private static synchronized String[] load() {
        if (table != null) return table;
        String raw = Armor.recover(StringTable.blob(), 97);
        String[] lines = raw.split("\n", -1);
        String[] out = new String[lines.length];
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            out[i] = line.isEmpty() ? ""
                    : new String(android.util.Base64.decode(line, android.util.Base64.NO_WRAP),
                    java.nio.charset.StandardCharsets.UTF_8);
        }
        table = out;
        return out;
    }
}
