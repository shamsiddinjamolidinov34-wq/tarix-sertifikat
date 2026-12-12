package uz.tarix.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import uz.tarix.core.Json;
import uz.tarix.core.Leitner;

/** Sozlamalar va o'quvchi ma'lumotlari (faqat qurilmada, internetsiz saqlanadi). */
final class Prefs {
    static final String THEME = "theme", SCALE = "scale", BOLD = "bold", BIG = "big", AUTOREAD = "autoread",
            READSR = "readsr", RATE = "rate", EXAMMIN = "exammin", TIMERANN = "timerann";

    private final SharedPreferences sp;

    Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("tarix", Context.MODE_PRIVATE);
    }

    // ---------- ko'rinish va qulaylik ----------
    int theme() {
        return sp.getInt(THEME, 0);
    }

    int textScale() {
        return sp.getInt(SCALE, 100);
    }

    boolean bold() {
        return sp.getBoolean(BOLD, false);
    }

    boolean bigButtons() {
        return sp.getBoolean(BIG, false);
    }

    boolean autoRead() {
        return sp.getBoolean(AUTOREAD, false);
    }

    boolean readWithScreenReader() {
        return sp.getBoolean(READSR, false);
    }

    int ttsRate() {
        return sp.getInt(RATE, 100);
    }

    int examMinutes() {
        return sp.getInt(EXAMMIN, 90);
    }

    boolean timerAnnounce() {
        return sp.getBoolean(TIMERANN, true);
    }

    void putInt(String key, int v) {
        sp.edit().putInt(key, v).apply();
    }

    void putBool(String key, boolean v) {
        sp.edit().putBoolean(key, v).apply();
    }

    // ---------- takrorlash holati ----------
    Leitner deckQ() {
        return Leitner.parse(sp.getString("deckQ", ""));
    }

    void saveDeckQ(Leitner l) {
        sp.edit().putString("deckQ", l.toJson()).apply();
    }

    Leitner deckC() {
        return Leitner.parse(sp.getString("deckC", ""));
    }

    void saveDeckC(Leitner l) {
        sp.edit().putString("deckC", l.toJson()).apply();
    }

    // ---------- tugallanmagan imtihon ----------
    String session() {
        return sp.getString("session", "");
    }

    void saveSession(String json) {
        sp.edit().putString("session", json).apply();
    }

    void clearSession() {
        sp.edit().remove("session").apply();
    }

    // ---------- natijalar tarixi ----------
    void addHistory(String mode, String title, double earned, double max, int sec) {
        List<Object> h = new ArrayList<Object>();
        try {
            h = Json.arr(Json.parse(sp.getString("hist", "[]")));
        } catch (RuntimeException e) {
            h = new ArrayList<Object>();
        }
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("t", System.currentTimeMillis());
        m.put("m", mode);
        m.put("n", title);
        m.put("e", Math.round(earned * 100) / 100.0);
        m.put("x", Math.round(max * 100) / 100.0);
        m.put("s", sec);
        h.add(m);
        while (h.size() > 60) h.remove(0);
        sp.edit().putString("hist", Json.write(h)).apply();
    }

    /** Oxirgi natija yozuvidagi ballni yangilaydi (qo'lda to'g'rilangandan keyin). */
    void updateLastHistory(double earned) {
        try {
            List<Object> h = Json.arr(Json.parse(sp.getString("hist", "[]")));
            if (h.isEmpty()) return;
            Json.obj(h.get(h.size() - 1)).put("e", Math.round(earned * 100) / 100.0);
            sp.edit().putString("hist", Json.write(h)).apply();
        } catch (RuntimeException e) {
            // buzuq yozuv: o'zgartirilmaydi
        }
    }

    List<Map<String, Object>> history() {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        try {
            for (Object o : Json.arr(Json.parse(sp.getString("hist", "[]")))) out.add(Json.obj(o));
        } catch (RuntimeException e) {
            // buzuq yozuv: bo'sh ro'yxat
        }
        return out;
    }

    // ---------- yaqinda berilgan savollar (imtihonda takrorlanmasligi uchun) ----------
    Set<String> recent() {
        Set<String> out = new LinkedHashSet<String>();
        try {
            for (Object o : Json.arr(Json.parse(sp.getString("recent", "[]")))) out.add(Json.str(o, ""));
        } catch (RuntimeException e) {
            // bo'sh
        }
        return out;
    }

    void addRecent(Collection<String> ids) {
        Set<String> all = recent();
        all.addAll(ids);
        List<Object> l = new ArrayList<Object>(all);
        while (l.size() > 300) l.remove(0);
        sp.edit().putString("recent", Json.write(l)).apply();
    }

    // ---------- darslar ----------
    boolean lessonDone(String id) {
        return ("," + sp.getString("lessons", "") + ",").contains("," + id + ",");
    }

    void setLessonDone(String id, boolean done) {
        String cur = "," + sp.getString("lessons", "") + ",";
        cur = cur.replace("," + id + ",", ",");
        if (done) cur = cur + id + ",";
        String s = cur.replaceAll("^,+|,+$", "").replaceAll(",,+", ",");
        sp.edit().putString("lessons", s).apply();
    }

    /** O'quvchi natijalarini tozalaydi (ko'rinish sozlamalari saqlanadi). */
    void resetProgress() {
        sp.edit().remove("deckQ").remove("deckC").remove("session").remove("hist").remove("recent")
                .remove("lessons").remove("lastDay").remove("streak").apply();
    }

    // ---------- ketma-ket o'qigan kunlar ----------
    void touchStudy() {
        int today = Leitner.today();
        int last = sp.getInt("lastDay", -1);
        if (last == today) return;
        int st = sp.getInt("streak", 0);
        st = (last == today - 1) ? st + 1 : 1;
        sp.edit().putInt("lastDay", today).putInt("streak", st).apply();
    }

    int streak() {
        int last = sp.getInt("lastDay", -1);
        if (last < Leitner.today() - 1) return 0;
        return sp.getInt("streak", 0);
    }
}
