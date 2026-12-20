package com.tommyapps.glowcore;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

/** Microphone listener producing smoothed bass / overall / treble levels (0..1). */
final class MusicEngine {
    volatile float level, bass, high;
    volatile boolean run;
    volatile float sens = .6f;
    AudioRecord rec;
    Thread th;

    boolean start() {
        try {
            final int sr = 22050;
            int min = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (min <= 0) return false;
            rec = new AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 4096));
            if (rec.getState() != AudioRecord.STATE_INITIALIZED) { rec.release(); rec = null; return false; }
            rec.startRecording();
            run = true;
            th = new Thread(new Runnable() {
                @Override public void run() { loop(); }
            }, "glow-audio");
            th.start();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    void loop() {
        short[] buf = new short[1024];
        float lp = 0, pk = .05f;
        while (run) {
            int n;
            try { n = rec.read(buf, 0, buf.length); } catch (Exception e) { break; }
            if (n <= 0) continue;
            double sum = 0, sb = 0, sh = 0;
            for (int i = 0; i < n; i++) {
                float x = buf[i] / 32768f;
                lp += 0.07f * (x - lp);
                float hi = x - lp;
                sum += x * x; sb += lp * lp; sh += hi * hi;
            }
            float rms = (float) Math.sqrt(sum / n), b = (float) Math.sqrt(sb / n), hh = (float) Math.sqrt(sh / n);
            pk = Math.max(Math.max(rms, .035f), pk * .996f);
            float g = (.45f + sens * 1.3f) / pk;
            float lv = Math.min(1f, (float) Math.pow(Math.min(1f, rms * g), 1.4));
            float bv = Math.min(1f, (float) Math.pow(Math.min(1f, b * g * 1.3f), 1.4));
            float hv = Math.min(1f, (float) Math.pow(Math.min(1f, hh * g * 1.6f), 1.4));
            level = level * .35f + lv * .65f;
            bass = bass * .35f + bv * .65f;
            high = high * .35f + hv * .65f;
        }
    }

    void stop() {
        run = false;
        try { if (rec != null) { rec.stop(); rec.release(); } } catch (Exception e) { }
        rec = null;
        level = bass = high = 0;
    }
}
