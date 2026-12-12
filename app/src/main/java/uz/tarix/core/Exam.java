package uz.tarix.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Milliy sertifikat (tarix) sinov imtihoni tuzilmasi: 45 topshiriq, 55 ball birligi
 * (35 test: 32 bitta javobli + 3 moslashtirish; 20 yozma: 10 ochiq topshiriq x a va b qismi), 90 daqiqa.
 */
public final class Exam {
    public static final int MINUTES = 90;
    public static final int SINGLE_S = 20, SINGLE_I = 6, SINGLE_M = 6, MATCHING = 3, OPEN_S = 9, OPEN_I = 1;
    public static final int TASKS = SINGLE_S + SINGLE_I + SINGLE_M + MATCHING + OPEN_S + OPEN_I;
    public static final int ITEMS = SINGLE_S + SINGLE_I + SINGLE_M + MATCHING + 2 * (OPEN_S + OPEN_I);

    private Exam() {
    }

    /** Topshiriq raqami (1 dan) bo'yicha bo'lim nomi. */
    public static String sectionOf(int no) {
        if (no <= SINGLE_S) return "Siyosiy tarix (test)";
        if (no <= SINGLE_S + SINGLE_I) return "Ijtimoiy-iqtisodiy tarix (test)";
        if (no <= SINGLE_S + SINGLE_I + SINGLE_M) return "Madaniy hayot (test)";
        if (no <= SINGLE_S + SINGLE_I + SINGLE_M + MATCHING) return "Moslashtirish";
        if (no <= TASKS - OPEN_I) return "Siyosiy tarix (yozma)";
        return "Ijtimoiy-iqtisodiy tarix (yozma)";
    }

    public static final class Paper {
        public final List<Content.Question> tasks = new ArrayList<Content.Question>();
        /** Bazada yetmagan topshiriqlar soni (0 bo'lsa to'liq imtihon). */
        public int missing;
    }

    public static Paper build(Content c, Random rnd, Set<String> recent) {
        Paper p = new Paper();
        Set<String> used = new HashSet<String>();
        block(p, c, rnd, recent, used, Content.SINGLE, 'S', SINGLE_S);
        block(p, c, rnd, recent, used, Content.SINGLE, 'I', SINGLE_I);
        block(p, c, rnd, recent, used, Content.SINGLE, 'M', SINGLE_M);
        block(p, c, rnd, recent, used, Content.MATCH, (char) 0, MATCHING);
        block(p, c, rnd, recent, used, Content.OPEN, 'S', OPEN_S);
        block(p, c, rnd, recent, used, Content.OPEN, 'I', OPEN_I);
        return p;
    }

    private static void block(Paper p, Content c, Random rnd, Set<String> recent, Set<String> used,
                              int type, char cat, int n) {
        List<Content.Question> got = pick(c.pool(type, cat), n, rnd, recent, used);
        if (got.size() < n) got.addAll(pick(c.pool(type, (char) 0), n - got.size(), rnd, recent, used));
        Collections.sort(got, new Comparator<Content.Question>() {
            public int compare(Content.Question a, Content.Question b) {
                return a.diff - b.diff;
            }
        });
        p.missing += n - got.size();
        p.tasks.addAll(got);
    }

    /** Mavzu testi / nazorat ishi uchun tanlov (topicIds == null bo'lsa barcha mavzulardan). */
    public static List<Content.Question> select(Content c, java.util.Collection<String> topicIds,
                                                int nSingle, int nMatch, int nOpen, Random rnd, Set<String> recent) {
        List<Content.Question> s = new ArrayList<Content.Question>();
        List<Content.Question> m = new ArrayList<Content.Question>();
        List<Content.Question> o = new ArrayList<Content.Question>();
        for (Content.Topic t : c.topics) {
            if (topicIds != null && !topicIds.contains(t.id)) continue;
            for (Content.Question q : t.questions) {
                if (q.type == Content.SINGLE) s.add(q);
                else if (q.type == Content.MATCH) m.add(q);
                else o.add(q);
            }
        }
        Set<String> used = new HashSet<String>();
        List<Content.Question> out = new ArrayList<Content.Question>();
        out.addAll(byDifficulty(pick(s, nSingle, rnd, recent, used)));
        out.addAll(byDifficulty(pick(m, nMatch, rnd, recent, used)));
        out.addAll(byDifficulty(pick(o, nOpen, rnd, recent, used)));
        return out;
    }

    private static List<Content.Question> byDifficulty(List<Content.Question> l) {
        Collections.sort(l, new Comparator<Content.Question>() {
            public int compare(Content.Question a, Content.Question b) {
                return a.diff - b.diff;
            }
        });
        return l;
    }

    /** Mavzular bo'yicha navbatma-navbat tanlaydi; avval ko'rilmaganlarni afzal ko'radi. */
    static List<Content.Question> pick(List<Content.Question> pool, int n, Random rnd,
                                       Set<String> recent, Set<String> used) {
        List<Content.Question> fresh = new ArrayList<Content.Question>();
        List<Content.Question> old = new ArrayList<Content.Question>();
        List<Content.Question> sh = new ArrayList<Content.Question>(pool);
        Collections.shuffle(sh, rnd);
        for (Content.Question q : sh) {
            if (used.contains(q.id)) continue;
            if (recent != null && recent.contains(q.id)) old.add(q);
            else fresh.add(q);
        }
        List<Content.Question> out = roundRobin(fresh, n);
        if (out.size() < n) out.addAll(roundRobin(old, n - out.size()));
        for (Content.Question q : out) used.add(q.id);
        return out;
    }

    private static List<Content.Question> roundRobin(List<Content.Question> list, int n) {
        Map<String, List<Content.Question>> by = new LinkedHashMap<String, List<Content.Question>>();
        for (Content.Question q : list) {
            List<Content.Question> l = by.get(q.topicId);
            if (l == null) {
                l = new ArrayList<Content.Question>();
                by.put(q.topicId, l);
            }
            l.add(q);
        }
        List<Content.Question> out = new ArrayList<Content.Question>();
        boolean any = true;
        for (int round = 0; out.size() < n && any; round++) {
            any = false;
            for (List<Content.Question> l : by.values()) {
                if (round < l.size()) {
                    out.add(l.get(round));
                    any = true;
                    if (out.size() >= n) break;
                }
            }
        }
        return out;
    }
}
