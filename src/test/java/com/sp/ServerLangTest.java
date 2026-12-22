package com.sp;

import com.sp.util.ServerLang;
import net.minecraft.text.TranslatableTextContent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerLangTest {
    @Test
    @DisplayName("The Neighbor talks in the server owner's language")
    void neighborInOwnerLanguage() {
        assertEquals("Hola, vecino.", ServerLang.text("es", "spb-revamped.level94.neighbor.hello").getString());
        assertEquals("Hello, neighbor.", ServerLang.text("en", "spb-revamped.level94.neighbor.hello").getString());
        assertEquals("Bienvenido al vecindario, Steve.", ServerLang.text("es", "spb-revamped.level94.phrase.welcome_name", "Steve").getString());
    }

    @Test
    @DisplayName("With auto, or a missing key, each player's own game language is used")
    void autoFallsBackToTranslatable() {
        assertInstanceOf(TranslatableTextContent.class, ServerLang.text("auto", "spb-revamped.level94.neighbor.hello").getContent());
        assertInstanceOf(TranslatableTextContent.class, ServerLang.text("es", "spb-revamped.missing.key").getContent());
    }

    @Test
    @DisplayName("The walkie-talkie is translated in English and Spanish")
    void walkieTalkieTranslated() {
        for (String lang : new String[]{"en", "es"}) {
            assertFalse(ServerLang.text(lang, "item.spb-revamped.walkie_talkie").getContent() instanceof TranslatableTextContent, lang);
            assertFalse(ServerLang.text(lang, "item.spb-revamped.walkie_talkie.tooltip").getContent() instanceof TranslatableTextContent, lang);
        }
    }
}
