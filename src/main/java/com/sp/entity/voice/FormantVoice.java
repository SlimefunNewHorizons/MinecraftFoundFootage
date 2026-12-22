package com.sp.entity.voice;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Robotic text to speech: a flat pitched buzz through vocal tract resonators (formant synthesis), with filtered noise
 * for the consonants. Letters are read with Spanish rules, so other languages get a Spanish accent.
 * Output is 48 kHz mono, what Simple Voice Chat plays.
 */
public final class FormantVoice {
    public static final int SAMPLE_RATE = 48000;
    private static final double[] BANDWIDTHS = {90, 110, 170, 250};
    private static final double F4 = 3500;
    /** How fast the formants glide from one sound to the next, and how fast the voice and noise fade in and out. */
    private static final double FORMANT_GLIDE_MS = 10;
    private static final double AMPLITUDE_GLIDE_MS = 4;
    /** RMS of the noise at amplitude 1, next to a voice that peaks at 1. */
    private static final double NOISE_RMS = 0.3;

    /**
     * One sound: how long it lasts, how loud the voice and the noise are, the formants the voice glides to (f1 = 0
     * keeps the previous ones) and the band the noise goes through.
     */
    private record Sound(double ms, double voice, double noise, double f1, double f2, double f3, double noiseHz, double noiseBw) {
        static Sound voiced(double ms, double voice, double f1, double f2, double f3) {
            return new Sound(ms, voice, 0, f1, f2, f3, 1000, 1000);
        }

        static Sound silence(double ms) {
            return new Sound(ms, 0, 0, 0, 0, 0, 1000, 1000);
        }
    }

    // Formant targets while the mouth is closed, so the next vowel glides out of the right place.
    private static final double LABIAL = 900, ALVEOLAR = 1700, VELAR = 1900;

    private static final Sound[] M = {Sound.voiced(70, 0.45, 260, 1000, 2300)};
    private static final Sound[] N = {Sound.voiced(65, 0.45, 260, 1600, 2500)};
    private static final Sound[] NY = {Sound.voiced(90, 0.45, 260, 2100, 2800)};
    private static final Sound[] L = {Sound.voiced(60, 0.65, 360, 1350, 2700)};
    private static final Sound[] R = {Sound.voiced(30, 0.35, 400, 1400, 1800)};
    private static final Sound[] RR = {R[0], Sound.voiced(25, 0.1, 400, 1400, 1800), R[0], Sound.voiced(25, 0.1, 400, 1400, 1800), R[0]};
    private static final Sound[] Y = {new Sound(60, 0.75, 0.05, 280, 2150, 2900, 3000, 2000)};
    private static final Sound[] S = {new Sound(110, 0, 0.6, 300, ALVEOLAR, 2600, 5500, 2000)};
    private static final Sound[] F = {new Sound(100, 0, 0.25, 280, LABIAL, 2300, 4500, 5000)};
    private static final Sound[] X = {new Sound(100, 0, 0.45, 300, VELAR, 2500, 1900, 1500)};
    private static final Sound[] CH = {new Sound(50, 0, 0, 250, 1800, 2600, 3300, 1800), new Sound(70, 0, 0.55, 250, 1800, 2600, 3300, 1800)};
    private static final Sound[] P = plosive(false, LABIAL, 0.4, 1200, 2500);
    private static final Sound[] T = plosive(false, ALVEOLAR, 0.5, 4200, 3000);
    private static final Sound[] K = plosive(false, VELAR, 0.5, 2200, 1500);
    private static final Sound[] B = plosive(true, LABIAL, 0.15, 1200, 2500);
    private static final Sound[] D = plosive(true, ALVEOLAR, 0.2, 4000, 3000);
    private static final Sound[] G = plosive(true, VELAR, 0.2, 2200, 1500);
    private static final Sound[] WORD_GAP = {Sound.silence(35)};
    private static final Sound[] COMMA = {Sound.silence(180)};
    private static final Sound[] STOP = {Sound.silence(280)};

    private FormantVoice() {}

    /** A closure (silent, or a low hum if voiced) and then a short burst of noise. */
    private static Sound[] plosive(boolean voiced, double locus, double burst, double burstHz, double burstBw) {
        return new Sound[]{
                new Sound(voiced ? 45 : 58, voiced ? 0.12 : 0, 0, 250, locus, 2500, burstHz, burstBw),
                new Sound(voiced ? 8 : 14, voiced ? 0.3 : 0, burst, 250, locus, 2500, burstHz, burstBw)
        };
    }

    private static Sound vowel(char c) {
        return switch (c) {
            case 'a' -> Sound.voiced(100, 1, 750, 1300, 2500);
            case 'e' -> Sound.voiced(100, 1, 480, 1850, 2550);
            case 'i' -> Sound.voiced(100, 1, 300, 2250, 2950);
            case 'o' -> Sound.voiced(100, 1, 500, 950, 2450);
            default -> Sound.voiced(100, 1, 330, 750, 2350);
        };
    }

    private static boolean isVowel(char c) {
        return "aeiou".indexOf(c) >= 0;
    }

    static List<Sound> toSounds(String text) {
        // ñ is kept apart: stripping the accents would turn it into n.
        String s = Normalizer.normalize(text.toLowerCase(Locale.ROOT).replace('ñ', '\u0001'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        List<Sound> out = new ArrayList<>();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            char next = i + 1 < s.length() ? s.charAt(i + 1) : ' ';
            char after = i + 2 < s.length() ? s.charAt(i + 2) : ' ';
            boolean front = next == 'e' || next == 'i';
            boolean wordStart = i == 0 || !Character.isLetter(s.charAt(i - 1));
            Sound[] sound = switch (c) {
                case 'a', 'e', 'i', 'o', 'u' -> new Sound[]{vowel(c)};
                case 'y' -> isVowel(next) ? Y : new Sound[]{vowel('i')};
                case 'w' -> new Sound[]{vowel('u')};
                case 'h' -> null;
                case 'c' -> {
                    if (next == 'h') {
                        i++;
                        yield CH;
                    }
                    yield front ? S : K;
                }
                case 'q' -> {
                    if (next == 'u') i++;
                    yield K;
                }
                case 'g' -> {
                    if (next == 'u' && (after == 'e' || after == 'i')) {
                        i++;
                        yield G;
                    }
                    yield front ? X : G;
                }
                case 'l' -> {
                    if (next == 'l') {
                        i++;
                        yield Y;
                    }
                    yield L;
                }
                case 'r' -> {
                    if (next == 'r') {
                        i++;
                        yield RR;
                    }
                    yield wordStart ? RR : R;
                }
                case 'x' -> new Sound[]{K[0], K[1], S[0]};
                case 'j' -> X;
                case 's', 'z' -> S;
                case 'b', 'v' -> B;
                case 'p' -> P;
                case 't' -> T;
                case 'd' -> D;
                case 'k' -> K;
                case 'f' -> F;
                case 'm' -> M;
                case 'n' -> N;
                case '\u0001' -> NY;
                case ',', ';', ':' -> COMMA;
                case '.', '!', '?' -> STOP;
                default -> Character.isWhitespace(c) ? WORD_GAP : null;
            };
            if (sound != null) Collections.addAll(out, sound);
        }
        return out;
    }

    /**
     * @param pitchHz the flat pitch of the voice, around 100-140 Hz.
     */
    public static short[] speak(String text, double pitchHz) {
        List<Sound> sounds = toSounds(text);
        int total = 0;
        for (Sound sound : sounds) total += samples(sound);
        if (total == 0) return new short[0];

        double[] voiced = new double[total];
        double[] noise = new double[total];
        Resonator[] tract = {new Resonator(), new Resonator(), new Resonator(), new Resonator()};
        Resonator band = new Resonator();
        Random random = new Random(text.hashCode());
        double formantGlide = 1 - Math.exp(-1000.0 / (FORMANT_GLIDE_MS * SAMPLE_RATE));
        double amplitudeGlide = 1 - Math.exp(-1000.0 / (AMPLITUDE_GLIDE_MS * SAMPLE_RATE));

        double[] formants = {500, 1500, 2500, F4};
        double[] target = formants.clone();
        double voice = 0, noiseAmp = 0, phase = 0, lastPulse = 0, noiseEnergy = 0;
        int noiseSamples = 0;
        int index = 0;
        for (Sound sound : sounds) {
            if (sound.f1 > 0) {
                target[0] = sound.f1;
                target[1] = sound.f2;
                target[2] = sound.f3;
            }
            for (int n = samples(sound); n > 0; n--, index++) {
                for (int f = 0; f < 3; f++) formants[f] += (target[f] - formants[f]) * formantGlide;
                voice += (sound.voice - voice) * amplitudeGlide;
                noiseAmp += (sound.noise - noiseAmp) * amplitudeGlide;

                phase += pitchHz / SAMPLE_RATE;
                if (phase >= 1) phase -= 1;
                // The slope of the glottal pulse is what the vocal tract hears.
                double pulse = glottalPulse(phase);
                double sample = (pulse - lastPulse) * voice;
                lastPulse = pulse;
                for (int f = 0; f < tract.length; f++) sample = tract[f].step(sample, formants[f], BANDWIDTHS[f]);
                voiced[index] = sample;

                double filtered = band.step(random.nextGaussian(), sound.noiseHz, sound.noiseBw);
                if (sound.noise > 0) {
                    noiseEnergy += filtered * filtered;
                    noiseSamples++;
                }
                noise[index] = filtered * noiseAmp;
            }
        }

        double voicedPeak = 1e-9;
        for (double v : voiced) voicedPeak = Math.max(voicedPeak, Math.abs(v));
        double noiseScale = noiseSamples == 0 ? 0 : NOISE_RMS / Math.sqrt(noiseEnergy / noiseSamples);
        double[] mixed = new double[total];
        double peak = 1e-9;
        for (int i = 0; i < total; i++) {
            mixed[i] = voiced[i] / voicedPeak + noise[i] * noiseScale;
            peak = Math.max(peak, Math.abs(mixed[i]));
        }

        short[] out = new short[total];
        double gain = 0.85 / peak;
        for (int i = 0; i < total; i++) out[i] = (short) Math.round(mixed[i] * gain * 32767);
        return out;
    }

    private static int samples(Sound sound) {
        return (int) (sound.ms * SAMPLE_RATE / 1000);
    }

    /** Rosenberg glottal pulse over one pitch period, phase in [0, 1). */
    private static double glottalPulse(double phase) {
        if (phase < 0.4) return 0.5 * (1 - Math.cos(Math.PI * phase / 0.4));
        if (phase < 0.56) return Math.cos(Math.PI * (phase - 0.4) / 0.32);
        return 0;
    }

    /** Two pole resonator (Klatt), unit gain at 0 Hz. */
    private static final class Resonator {
        private double y1, y2;

        double step(double x, double hz, double bandwidth) {
            double r = Math.exp(-Math.PI * bandwidth / SAMPLE_RATE);
            double c = -r * r;
            double b = 2 * r * Math.cos(2 * Math.PI * hz / SAMPLE_RATE);
            double y = (1 - b - c) * x + b * y1 + c * y2;
            y2 = y1;
            y1 = y;
            return y;
        }
    }
}
