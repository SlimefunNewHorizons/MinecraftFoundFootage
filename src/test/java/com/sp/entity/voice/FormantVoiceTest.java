package com.sp.entity.voice;

import com.sp.sounds.voicechat.RoboticEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks the SkinWalker's robotic voice and the effect the client puts on every voice.
 * How well it can be understood is checked by hand with {@link RoboticVoiceSttCheck}.
 */
public class FormantVoiceTest {

    @Test
    @DisplayName("Speech is loud but never clips, and empty text is silent")
    void speaks() {
        short[] audio = FormantVoice.speak("¿Dónde estás? Ven aquí, no me dejes solo.", 120);
        int peak = 0;
        for (short s : audio) peak = Math.max(peak, Math.abs(s));
        assertTrue(audio.length > FormantVoice.SAMPLE_RATE, "about two seconds of speech");
        assertTrue(peak > 20000 && peak <= 0.86 * 32767, "peak " + peak);
        assertEquals(0, FormantVoice.speak("", 120).length);
    }

    @Test
    @DisplayName("ñ is not read as n")
    void readsEnye() {
        assertEquals(FormantVoice.toSounds("ano").size(), FormantVoice.toSounds("año").size());
        assertNotEquals(FormantVoice.toSounds("ano"), FormantVoice.toSounds("año"));
    }

    @Test
    @DisplayName("The client effect is never louder and joins 20 ms voice chat packets without a click")
    void clientEffect() {
        short[] audio = FormantVoice.speak("te escucho", 120);
        short[] whole = RoboticEffect.apply(Arrays.copyOf(audio, 1920));
        short[] first = RoboticEffect.apply(Arrays.copyOfRange(audio, 0, 960));
        short[] second = RoboticEffect.apply(Arrays.copyOfRange(audio, 960, 1920));
        for (int i = 0; i < 960; i++) {
            assertEquals(whole[i], first[i]);
            assertEquals(whole[960 + i], second[i], 1, "sample " + i + " of the second packet");
        }
        for (int i = 0; i < whole.length; i++) assertTrue(Math.abs(whole[i]) <= Math.abs(audio[i]));
    }
}
