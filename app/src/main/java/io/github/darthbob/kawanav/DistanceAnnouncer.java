package io.github.darthbob.kawanav;

import android.content.Context;
import android.media.AudioAttributes;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/** Says the distance left to the destination in the helmet every 5 km, and once more at 1 km. */
final class DistanceAnnouncer {
    static final int STEP_M = 5000;
    static final int FINAL_M = 1000;

    private final Context context;
    private TextToSpeech tts;
    private boolean ready;
    private String pending;
    private int lastBucket = -1;
    private boolean finalSaid;

    DistanceAnnouncer(Context c) {
        context = c.getApplicationContext();
    }

    /** remainingM: distance to the destination from Maps' notification, or -1 when it has none. */
    void update(int remainingM) {
        if (remainingM < 0 || !Hub.serviceRunning
                || !Hub.prefs(context).getBoolean(Hub.KEY_DISTANCE_VOICE, false)) return;
        int bucket = remainingM / STEP_M;
        String say = null;
        if (lastBucket >= 0 && bucket < lastBucket) say = phrase(bucket * STEP_M + (remainingM % STEP_M == 0 ? 0 : STEP_M));
        if (remainingM <= FINAL_M && !finalSaid) {
            finalSaid = true;
            say = phrase(remainingM);
        }
        if (remainingM > FINAL_M) finalSaid = false; // a reroute took us further away again
        lastBucket = bucket; // also follows a longer reroute silently
        if (say != null && CurveSound.headsetConnected(context)) speak(say);
    }

    /** Navigation ended: the next route starts fresh. */
    void reset() {
        lastBucket = -1;
        finalSaid = false;
        if (ready) tts.stop();
    }

    void shutdown() {
        reset();
        if (tts != null) tts.shutdown();
        tts = null;
        ready = false;
    }

    private void speak(String text) {
        pending = text;
        if (tts == null) {
            tts = new TextToSpeech(context, status -> {
                ready = status == TextToSpeech.SUCCESS;
                if (!ready) {
                    Logger.log("Distance voice: no text-to-speech on this phone");
                    return;
                }
                tts.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build());
                flush();
            });
        } else if (ready) {
            flush();
        }
    }

    private void flush() {
        if (pending != null) tts.speak(pending, TextToSpeech.QUEUE_ADD, null, "distance");
        pending = null;
    }

    static String phrase(int meters) {
        if (meters < 1000) return Math.max(100, Math.round(meters / 100f) * 100) + " metres to go";
        int km = Math.round(meters / 1000f);
        return km + (km == 1 ? " kilometre" : " kilometres") + " to go";
    }
}
