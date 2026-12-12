package uz.tarix.app;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Qurilmada tanlangan TTS dvigateli (masalan, O'zbegim) orqali o'qib berish. */
final class Speaker implements TextToSpeech.OnInitListener {
    private static Speaker inst;
    private final TextToSpeech tts;
    private boolean ready;
    private float rate = 1f;
    private final List<String> pending = new ArrayList<String>();

    static synchronized Speaker get(Context c) {
        if (inst == null) inst = new Speaker(c.getApplicationContext());
        return inst;
    }

    private Speaker(Context c) {
        tts = new TextToSpeech(c, this);
    }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) return;
        Locale uz = new Locale("uz", "UZ");
        if (tts.isLanguageAvailable(uz) >= TextToSpeech.LANG_AVAILABLE) {
            tts.setLanguage(uz);
        } else {
            Locale uz2 = new Locale("uz");
            if (tts.isLanguageAvailable(uz2) >= TextToSpeech.LANG_AVAILABLE) tts.setLanguage(uz2);
        }
        tts.setSpeechRate(rate);
        ready = true;
        List<String> p = new ArrayList<String>(pending);
        pending.clear();
        for (int i = 0; i < p.size(); i++) enqueue(p.get(i), i == 0);
    }

    void setRate(int percent) {
        rate = Math.max(0.3f, Math.min(3f, percent / 100f));
        if (ready) tts.setSpeechRate(rate);
    }

    void speak(String text) {
        if (text == null || text.trim().length() == 0) return;
        List<String> parts = split(text, 3000);
        if (!ready) {
            pending.clear();
            pending.addAll(parts);
            return;
        }
        for (int i = 0; i < parts.size(); i++) enqueue(parts.get(i), i == 0);
    }

    private void enqueue(String s, boolean flush) {
        tts.speak(s, flush ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, "t" + System.nanoTime());
    }

    void stop() {
        pending.clear();
        if (ready) tts.stop();
    }

    boolean isSpeaking() {
        return ready && tts.isSpeaking();
    }

    static List<String> split(String text, int max) {
        List<String> out = new ArrayList<String>();
        String t = text.trim();
        while (t.length() > max) {
            int cut = t.lastIndexOf(". ", max);
            if (cut < max / 2) cut = t.lastIndexOf(' ', max);
            if (cut <= 0) cut = max;
            out.add(t.substring(0, cut + 1).trim());
            t = t.substring(cut + 1).trim();
        }
        if (t.length() > 0) out.add(t);
        return out;
    }
}
