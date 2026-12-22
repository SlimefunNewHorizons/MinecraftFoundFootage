package com.sp.sounds.voicechat;

/**
 * The robotic touch the client gives to every voice it plays (players and SkinWalkers alike), so the SkinWalker can
 * not be told apart by its voice.
 */
public final class RoboticEffect {
    /**
     * The voice is pulsed at 50 Hz (a "Dalek" voice). One period is 960 samples at 48 kHz, the size of a voice chat
     * packet, so every packet can start the wave at 0 without a click.
     */
    private static final double MODULATION_HZ = 50;
    private static final double DEPTH = 0.4;
    /** OpenAL pitch of every voice: a bit deeper and slower. Much lower (it was 0.78) and words can not be understood. */
    public static final float PITCH = 0.9f;

    private RoboticEffect() {}

    public static short[] apply(short[] audio) {
        short[] processed = new short[audio.length];
        for (int i = 0; i < audio.length; i++) {
            double wave = Math.sin(2 * Math.PI * MODULATION_HZ * i / 48000);
            processed[i] = (short) (audio[i] * (1 - DEPTH + DEPTH * wave));
        }
        return processed;
    }
}
