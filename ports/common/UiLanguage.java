package pl.kuna.bindwheel;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Mod-owned strings can use a different locale from the rest of the game. */
enum UiLanguage {
    AUTO("auto", "Auto"), ENGLISH("en_us", "English"), POLISH("pl_pl", "Polski"),
    SPANISH("es_es", "Español"), GERMAN("de_de", "Deutsch");

    final String code;
    final String nativeName;
    private final Map<String, String> strings;
    private static volatile UiLanguage game = ENGLISH;
    private static String lastLocale;

    UiLanguage(String code, String nativeName) {
        this.code = code;
        this.nativeName = nativeName;
        this.strings = code.equals("auto") ? java.util.Collections.emptyMap() : load(code);
    }

    private static Map<String,String> load(String code) {
        String path = "/assets/bindwheel/lang/" + code + ".json";
        try (java.io.InputStream in = UiLanguage.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing language resource " + path);
            Map<String,String> result = new LinkedHashMap<String,String>();
            InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
            new com.google.gson.Gson().fromJson(reader, com.google.gson.JsonObject.class).getAsJsonObject().entrySet()
                    .forEach(e -> result.put(e.getKey(), e.getValue().getAsString()));
            return java.util.Collections.unmodifiableMap(result);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }

    static void followGame(String code) {
        if (code == null || code.equals(lastLocale)) return;
        lastLocale = code;
        String base = code.toLowerCase(Locale.ROOT).split("[-_]", 2)[0];
        game = base.equals("pl") ? POLISH : base.equals("es") ? SPANISH
                : base.equals("de") ? GERMAN : ENGLISH;
    }

    static UiLanguage fromConfig(String code) {
        for (UiLanguage lang : values()) if (lang.code.equalsIgnoreCase(code)) return lang;
        return AUTO;
    }

    UiLanguage resolved() { return this == AUTO ? game : this; }
    Set<String> keys() { return strings.keySet(); }

    String text(String key) {
        String full = "bindwheel." + key;
        String result = resolved().strings.get(full);
        return result != null ? result : ENGLISH.strings.getOrDefault(full, key);
    }
}
