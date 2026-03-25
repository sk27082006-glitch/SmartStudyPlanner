package com.studyplanner.util;

import javax.sound.sampled.*;

/**
 * Generates notification sounds programmatically using Java's AudioSystem.
 * No external audio files needed — pure sine-wave synthesis.
 */
public class SoundPlayer {

    public enum SoundType {
        ALERT,      // 3 rising beeps  — study task due
        REMINDER,   // soft double chime — health reminder
        SUCCESS,    // ascending chord — task completed
        WARNING     // low urgent pulse — overdue
    }

    /**
     * Play a sound on a background thread so UI never blocks.
     */
    public static void play(SoundType type) {
        new Thread(() -> {
            try {
                switch (type) {
                    case ALERT:    playAlert();    break;
                    case REMINDER: playReminder(); break;
                    case SUCCESS:  playSuccess();  break;
                    case WARNING:  playWarning();  break;
                }
            } catch (Exception e) {
                // Audio may not be available in headless env — fail silently
            }
        }, "sound-thread").start();
    }

    // ── Alert — three rising beeps ────────────────────────────────────────────
    private static void playAlert() throws Exception {
        tone(880, 120, 0.6f);
        Thread.sleep(50);
        tone(1046, 120, 0.6f);
        Thread.sleep(50);
        tone(1318, 200, 0.7f);
    }

    // ── Reminder — soft double chime ─────────────────────────────────────────
    private static void playReminder() throws Exception {
        tone(1046, 180, 0.45f);
        Thread.sleep(80);
        tone(1318, 250, 0.4f);
    }

    // ── Success — ascending triad ─────────────────────────────────────────────
    private static void playSuccess() throws Exception {
        tone(523, 100, 0.5f);
        Thread.sleep(30);
        tone(659, 100, 0.5f);
        Thread.sleep(30);
        tone(784, 180, 0.55f);
    }

    // ── Warning — low urgent double pulse ────────────────────────────────────
    private static void playWarning() throws Exception {
        tone(440, 200, 0.7f);
        Thread.sleep(100);
        tone(440, 200, 0.7f);
    }

    // ── Core sine-wave tone generator ────────────────────────────────────────
    /**
     * @param hz        frequency in Hertz
     * @param ms        duration in milliseconds
     * @param volume    amplitude 0.0 – 1.0
     */
    private static void tone(int hz, int ms, float volume) throws Exception {
        final int SAMPLE_RATE = 44100;
        int samples = (int) (SAMPLE_RATE * ms / 1000.0);
        byte[] buf = new byte[samples * 2]; // 16-bit PCM

        for (int i = 0; i < samples; i++) {
            double angle = 2.0 * Math.PI * i * hz / SAMPLE_RATE;
            double raw   = Math.sin(angle);

            // Apply fade-in (5ms) and fade-out (10ms) to avoid clicks
            double fade = 1.0;
            int fadeInSamples  = (int)(SAMPLE_RATE * 0.005);
            int fadeOutSamples = (int)(SAMPLE_RATE * 0.010);
            if (i < fadeInSamples)
                fade = (double) i / fadeInSamples;
            else if (i > samples - fadeOutSamples)
                fade = (double)(samples - i) / fadeOutSamples;

            short val = (short)(raw * fade * volume * Short.MAX_VALUE);
            buf[i * 2]     = (byte)(val & 0xFF);
            buf[i * 2 + 1] = (byte)((val >> 8) & 0xFF);
        }

        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, buf.length);
            line.start();
            line.write(buf, 0, buf.length);
            line.drain();
        }
    }
}
