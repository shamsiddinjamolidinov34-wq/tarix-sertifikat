package uz.tarix.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TimeZone;

/** Oraliq takrorlash (Leitner) tizimi. Quti 1 = xato qilingan, qayta ko'rish kerak. */
public final class Leitner {
    public static final int MAX_BOX = 6;
    private static final int[] DAYS = {0, 0, 1, 3, 7, 14, 30};

    public static final class Card {
        public int box, due, seen, wrong;
    }

    private final Map<String, Card> map = new LinkedHashMap<String, Card>();

    /** Mahalliy vaqt bo'yicha kun raqami. */
    public static int today() {
        long now = System.currentTimeMillis();
        return (int) ((now + TimeZone.getDefault().getOffset(now)) / 86400000L);
    }

    public Card get(String key) {
        return map.get(key);
    }

    public int size() {
        return map.size();
    }

    public void record(String key, boolean correct, int today) {
        Card c = map.get(key);
        if (c == null) {
            c = new Card();
            map.put(key, c);
        }
        c.seen++;
        if (correct) {
            c.box = Math.min(MAX_BOX, Math.max(1, c.box) + 1);
        } else {
            c.box = 1;
            c.wrong++;
        }
        c.due = today + DAYS[c.box];
    }

    /** Takrorlash muddati kelganlar (eng eskisi birinchi), so'ng yangilar (maxNew tagacha). */
    public List<String> due(Collection<String> keys, int today, int limit, int maxNew, Random rnd) {
        final Map<String, Card> m = map;
        List<String> overdue = new ArrayList<String>();
        List<String> fresh = new ArrayList<String>();
        for (String k : keys) {
            Card c = m.get(k);
            if (c == null) fresh.add(k);
            else if (c.due <= today) overdue.add(k);
        }
        Collections.sort(overdue, new Comparator<String>() {
            public int compare(String a, String b) {
                return m.get(a).due - m.get(b).due;
            }
        });
        Collections.shuffle(fresh, rnd);
        if (maxNew >= 0 && fresh.size() > maxNew) fresh = new ArrayList<String>(fresh.subList(0, maxNew));
        List<String> out = new ArrayList<String>(overdue);
        out.addAll(fresh);
        if (limit > 0 && out.size() > limit) out = new ArrayList<String>(out.subList(0, limit));
        return out;
    }

    public int dueCount(Collection<String> keys, int today) {
        int n = 0;
        for (String k : keys) {
            Card c = map.get(k);
            if (c != null && c.due <= today) n++;
        }
        return n;
    }

    /** Hozir xato holatda (quti 1) turgan kalitlar. */
    public List<String> mistakes(Collection<String> validKeys) {
        List<String> out = new ArrayList<String>();
        for (String k : validKeys) {
            Card c = map.get(k);
            if (c != null && c.box == 1) out.add(k);
        }
        return out;
    }

    /** {urinishlar, xatolar} yig'indisi. */
    public int[] totals(Collection<String> keys) {
        int seen = 0, wrong = 0;
        for (String k : keys) {
            Card c = map.get(k);
            if (c != null) {
                seen += c.seen;
                wrong += c.wrong;
            }
        }
        return new int[]{seen, wrong};
    }

    public String toJson() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        for (Map.Entry<String, Card> e : map.entrySet()) {
            Card c = e.getValue();
            m.put(e.getKey(), new int[]{c.box, c.due, c.seen, c.wrong});
        }
        return Json.write(m);
    }

    public static Leitner parse(String json) {
        Leitner l = new Leitner();
        if (json == null || json.length() == 0) return l;
        try {
            Map<String, Object> m = Json.obj(Json.parse(json));
            for (Map.Entry<String, Object> e : m.entrySet()) {
                List<Object> a = Json.arr(e.getValue());
                if (a.size() < 4) continue;
                Card c = new Card();
                c.box = Json.num(a.get(0), 0);
                c.due = Json.num(a.get(1), 0);
                c.seen = Json.num(a.get(2), 0);
                c.wrong = Json.num(a.get(3), 0);
                l.map.put(e.getKey(), c);
            }
        } catch (RuntimeException ex) {
            // buzilgan ma'lumot: bo'sh holatdan boshlanadi
        }
        return l;
    }
}
