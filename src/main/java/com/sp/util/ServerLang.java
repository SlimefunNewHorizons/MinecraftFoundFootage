package com.sp.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sp.SPBRevamped;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Translates the mod's lang keys on the server, so a line can be sent in the language the server owner chose instead
 * of each player's game language.
 */
public final class ServerLang {
    // Mod language code -> lang file
    private static final Map<String, String> FILES = Map.of("en", "en_us", "es", "es_es");
    private static final Map<String, JsonObject> CACHE = new ConcurrentHashMap<>();

    private ServerLang() {}

    /**
     * The key in the given language ("en", "es"), or a normal translatable text (the player's game language) when
     * the language is "auto" or unknown, or the key is missing.
     */
    public static MutableText text(String language, String key, Object... args) {
        String file = language == null ? null : FILES.get(language);
        if (file == null) return Text.translatable(key, args);

        JsonObject lang = CACHE.computeIfAbsent(file, ServerLang::load);
        if (!lang.has(key)) return Text.translatable(key, args);
        String value = lang.get(key).getAsString();
        try {
            return Text.literal(String.format(Locale.ROOT, value, args));
        } catch (RuntimeException e) {
            return Text.literal(value);
        }
    }

    private static JsonObject load(String file) {
        try (InputStream in = ServerLang.class.getResourceAsStream("/assets/" + SPBRevamped.MOD_ID + "/lang/" + file + ".json")) {
            if (in != null) {
                return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } catch (Exception e) {
            SPBRevamped.LOGGER.error("Could not read lang file {}", file, e);
        }
        return new JsonObject();
    }
}
