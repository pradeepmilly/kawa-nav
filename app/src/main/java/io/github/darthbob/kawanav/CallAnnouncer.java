package io.github.darthbob.kawanav;

import android.app.Notification;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.StatusBarNotification;
import android.speech.tts.TextToSpeech;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Says who is calling in the helmet, from the incoming-call notification. The name is only spoken:
 * never logged, stored or sent to the bike.
 */
final class CallAnnouncer {
    private static final Set<String> PACKAGES = new HashSet<>(Arrays.asList(
            "com.google.android.dialer", "com.samsung.android.dialer", "com.samsung.android.incallui",
            "com.android.dialer", "com.android.incallui", "com.android.server.telecom",
            "com.sonymobile.android.dialer", "com.whatsapp", "com.whatsapp.w4b"));
    /** Time for the headset to switch over before speaking. */
    private static final long DELAY_MS = 1200;

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean ready;
    private String key;
    private String pending;

    CallAnnouncer(Context c) {
        context = c.getApplicationContext();
    }

    void posted(StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        if (!Hub.serviceRunning || !Hub.prefs(context).getBoolean(Hub.KEY_CALL_VOICE, false)) return;
        if (!PACKAGES.contains(sbn.getPackageName()) || !Notification.CATEGORY_CALL.equals(n.category)) return;
        AudioManager audio = context.getSystemService(AudioManager.class);
        if (!isIncoming(n.extras.getInt("android.callType", 0), audio.getMode() == AudioManager.MODE_RINGTONE)) return;
        if (sbn.getKey().equals(key) || !CurveSound.headsetConnected(context)) return;
        CharSequence title = n.extras.getCharSequence(Notification.EXTRA_TITLE);
        key = sbn.getKey();
        pending = phrase(title == null ? null : title.toString());
        if (tts == null) {
            tts = new TextToSpeech(context, status -> {
                ready = status == TextToSpeech.SUCCESS;
                if (!ready) {
                    Logger.log("Caller voice: no text-to-speech on this phone");
                    return;
                }
                tts.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build());
                schedule();
            });
        } else if (ready) {
            schedule();
        }
    }

    private void schedule() {
        main.removeCallbacksAndMessages(null);
        main.postDelayed(() -> {
            if (pending != null) tts.speak(pending, TextToSpeech.QUEUE_FLUSH, null, "caller");
        }, DELAY_MS);
    }

    /** The call was answered, declined or missed: stop talking. */
    void removed(StatusBarNotification sbn) {
        if (!sbn.getKey().equals(key)) return;
        stop();
    }

    private void stop() {
        key = null;
        pending = null;
        main.removeCallbacksAndMessages(null);
        if (ready) tts.stop();
    }

    void shutdown() {
        stop();
        if (tts != null) tts.shutdown();
        tts = null;
        ready = false;
    }

    /** callType as in Notification.CallStyle: 1 incoming, 2 ongoing, 3 screening, 0 not given. */
    static boolean isIncoming(int callType, boolean ringing) {
        return callType == 1 || (callType == 0 && ringing);
    }

    static String phrase(String title) {
        String t = title == null ? "" : title.trim();
        if (t.isEmpty()) return "Incoming call";
        // a bare number: reading out the digits helps nobody at speed
        if (t.matches("[+\\d\\s()\\-\\u00a0\\u200e\\u202a\\u202c]+")) return "Call from an unsaved number";
        return "Call from " + t;
    }
}
