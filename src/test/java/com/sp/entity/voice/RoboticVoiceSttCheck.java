package com.sp.entity.voice;

import com.sp.sounds.voicechat.RoboticEffect;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.function.UnaryOperator;

/**
 * Manual check that the SkinWalker's robotic voice can be understood: speaks some answers, runs them through what
 * the client does to it, and lets the Spanish Vosk model transcribe them. Also writes the clips as WAV files.
 * Not part of ModTestRunner: it needs the Vosk model on disk.
 * Args: vosk-model-dir out-dir
 */
public class RoboticVoiceSttCheck {
    private static final String[] PHRASES = {
            "te escucho", "sigue hablando", "puedo oírte", "tu voz suena familiar", "no pares de hablar",
            "me gusta tu voz", "habla más fuerte", "no te escucho bien", "quédate ahí",
            "ven aquí, no me dejes solo", "dónde estás", "tengo miedo"
    };

    public static void main(String[] args) throws IOException {
        LibVosk.setLogLevel(LogLevel.WARNINGS);
        Path out = Path.of(args[1]);
        Files.createDirectories(out);
        try (Model model = new Model(args[0])) {
            run(model, out, "raw", audio -> audio);
            run(model, out, "client", RoboticVoiceSttCheck::clientEffect);
        }
    }

    private static void run(Model model, Path out, String name, UnaryOperator<short[]> effect) throws IOException {
        int heard = 0, words = 0;
        for (int i = 0; i < PHRASES.length; i++) {
            String expected = plain(PHRASES[i]);
            short[] audio = effect.apply(FormantVoice.speak(PHRASES[i], 120));
            writeWav(out.resolve(name + "_" + i + ".wav"), audio);
            String got = plain(transcribe(model, audio));
            heard += Arrays.stream(expected.split(" ")).filter(w -> (" " + got + " ").contains(" " + w + " ")).count();
            words += expected.split(" ").length;
            System.out.printf("[%s] %-28s -> %s%n", name, expected, got);
        }
        System.out.printf("[%s] words understood: %d/%d%n", name, heard, words);
    }

    private static String plain(String text) {
        return Normalizer.normalize(text.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^a-z ]", "").trim();
    }

    /** What the client does to every voice: the effect on the samples, then OpenAL's pitch (slower and lower). */
    private static short[] clientEffect(short[] audio) {
        short[] processed = RoboticEffect.apply(audio);
        double pitch = RoboticEffect.PITCH;
        short[] slowed = new short[(int) (processed.length / pitch)];
        for (int i = 0; i < slowed.length; i++) {
            double position = i * pitch;
            int index = (int) position;
            double fraction = position - index;
            short a = processed[Math.min(index, processed.length - 1)];
            short b = processed[Math.min(index + 1, processed.length - 1)];
            slowed[i] = (short) Math.round(a + (b - a) * fraction);
        }
        return slowed;
    }

    private static String transcribe(Model model, short[] audio48k) throws IOException {
        // Vosk wants 16 kHz: average every 3 samples.
        byte[] pcm = new byte[audio48k.length / 3 * 2 + 32000];
        for (int i = 0; i + 2 < audio48k.length; i += 3) {
            int s = (audio48k[i] + audio48k[i + 1] + audio48k[i + 2]) / 3;
            pcm[i / 3 * 2] = (byte) s;
            pcm[i / 3 * 2 + 1] = (byte) (s >> 8);
        }
        try (Recognizer recognizer = new Recognizer(model, 16000)) {
            recognizer.acceptWaveForm(pcm, pcm.length);
            return recognizer.getFinalResult().replaceAll("(?s).*\"text\"\\s*:\\s*\"([^\"]*)\".*", "$1");
        }
    }

    private static void writeWav(Path path, short[] audio) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(44 + audio.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put("RIFF".getBytes()).putInt(36 + audio.length * 2).put("WAVE".getBytes())
                .put("fmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(48000).putInt(96000).putShort((short) 2).putShort((short) 16)
                .put("data".getBytes()).putInt(audio.length * 2);
        for (short s : audio) buffer.putShort(s);
        Files.write(path, buffer.array());
    }
}
