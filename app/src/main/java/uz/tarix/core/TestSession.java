package uz.tarix.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Test/imtihon holati: javoblar, belgilar, vaqt, baholash va saqlash (JSON). */
public final class TestSession {
    public static final String EXAM = "exam", CONTROL = "control", PRACTICE = "practice",
            MISTAKES = "mistakes", DATES = "dates";

    public final String mode;
    public String title;
    public final List<Content.Question> qs;
    public final int[] single;
    public final int[][] match;
    public final String[][] open;
    /** Yozma qismni qo'lda "to'g'ri" deb hisoblash. */
    public final boolean[][] forced;
    public final boolean[] flagged;
    public final boolean[] checked;
    public int index;
    /** 0 = vaqt cheklanmagan. */
    public int totalSec;
    public int usedSec;
    public long startedAt;
    public boolean finished;

    public TestSession(String mode, String title, List<Content.Question> qs, int totalSec) {
        this.mode = mode;
        this.title = title;
        this.qs = qs;
        this.totalSec = totalSec;
        int n = qs.size();
        single = new int[n];
        match = new int[n][];
        open = new String[n][];
        forced = new boolean[n][];
        flagged = new boolean[n];
        checked = new boolean[n];
        for (int i = 0; i < n; i++) {
            Content.Question q = qs.get(i);
            single[i] = -1;
            if (q.type == Content.MATCH) {
                match[i] = new int[q.left.size()];
                Arrays.fill(match[i], -1);
            }
            if (q.type == Content.OPEN) {
                open[i] = new String[q.parts.size()];
                Arrays.fill(open[i], "");
                forced[i] = new boolean[q.parts.size()];
            }
        }
        startedAt = System.currentTimeMillis();
    }

    /** Imtihon va nazorat ishida natija oxirida; boshqalarida har savoldan keyin ko'rsatiladi. */
    public boolean instant() {
        return !(mode.equals(EXAM) || mode.equals(CONTROL));
    }

    public int size() {
        return qs.size();
    }

    public boolean answered(int i) {
        Content.Question q = qs.get(i);
        if (q.type == Content.SINGLE) return single[i] >= 0;
        if (q.type == Content.MATCH) {
            for (int v : match[i]) if (v >= 0) return true;
            return false;
        }
        for (String s : open[i]) if (s != null && s.trim().length() > 0) return true;
        return false;
    }

    public int answeredCount() {
        int n = 0;
        for (int i = 0; i < qs.size(); i++) if (answered(i)) n++;
        return n;
    }

    public boolean partOk(int i, int k) {
        Content.Question q = qs.get(i);
        return forced[i][k] || Answers.matches(open[i][k], q.parts.get(k).k);
    }

    public double score(int i) {
        Content.Question q = qs.get(i);
        if (q.type == Content.SINGLE) return single[i] == q.answer ? 1 : 0;
        if (q.type == Content.MATCH) {
            int ok = 0;
            for (int k = 0; k < q.pairs.length; k++) if (match[i][k] == q.pairs[k]) ok++;
            return (double) ok / q.pairs.length;
        }
        double s = 0;
        for (int k = 0; k < q.parts.size(); k++) if (partOk(i, k)) s += 1;
        return s;
    }

    public double max(int i) {
        return qs.get(i).items();
    }

    public boolean fullyCorrect(int i) {
        return score(i) >= max(i) - 1e-9;
    }

    public double total() {
        double s = 0;
        for (int i = 0; i < qs.size(); i++) s += score(i);
        return s;
    }

    public double maxTotal() {
        double s = 0;
        for (int i = 0; i < qs.size(); i++) s += max(i);
        return s;
    }

    /** {olingan, maksimal} berilgan toifa (S/I/M) bo'yicha. */
    public double[] byCat(char cat) {
        double e = 0, m = 0;
        for (int i = 0; i < qs.size(); i++) {
            if (qs.get(i).cat != cat) continue;
            e += score(i);
            m += max(i);
        }
        return new double[]{e, m};
    }

    /** {olingan, maksimal} berilgan tur (SINGLE/MATCH/OPEN) bo'yicha. */
    public double[] byType(int type) {
        double e = 0, m = 0;
        for (int i = 0; i < qs.size(); i++) {
            if (qs.get(i).type != type) continue;
            e += score(i);
            m += max(i);
        }
        return new double[]{e, m};
    }

    /** Taxminiy daraja: foizni 75 ballik shkalaga o'tkazib. Rasmiy natija Rasch modeli bilan hisoblanadi. */
    public static String level(double percent) {
        double sc = percent / 100.0 * 75.0;
        if (sc >= 70) return "A+";
        if (sc >= 65) return "A";
        if (sc >= 60) return "B+";
        if (sc >= 55) return "B";
        if (sc >= 50) return "C+";
        if (sc >= 46) return "C";
        return "daraja yo'q";
    }

    // ---------- saqlash ----------

    private static int[] bits(boolean[] a) {
        int[] r = new int[a.length];
        for (int i = 0; i < a.length; i++) r[i] = a[i] ? 1 : 0;
        return r;
    }

    public String toJson() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("m", mode);
        m.put("t", title);
        List<Object> ids = new ArrayList<Object>();
        for (Content.Question q : qs) ids.add(q.id);
        m.put("ids", ids);
        m.put("s", single);
        List<Object> mt = new ArrayList<Object>();
        List<Object> op = new ArrayList<Object>();
        List<Object> fo = new ArrayList<Object>();
        for (int i = 0; i < qs.size(); i++) {
            mt.add(match[i] == null ? new int[0] : match[i]);
            op.add(open[i] == null ? new String[0] : open[i]);
            fo.add(forced[i] == null ? new int[0] : bits(forced[i]));
        }
        m.put("mt", mt);
        m.put("o", op);
        m.put("fo", fo);
        m.put("fl", bits(flagged));
        m.put("ck", bits(checked));
        m.put("i", index);
        m.put("tot", totalSec);
        m.put("u", usedSec);
        m.put("st", startedAt);
        m.put("fin", finished ? 1 : 0);
        return Json.write(m);
    }

    /** Kontent o'zgargan (savol topilmasa) yoki ma'lumot buzuq bo'lsa null qaytaradi. */
    public static TestSession fromJson(String json, Content c) {
        try {
            Map<String, Object> m = Json.obj(Json.parse(json));
            List<Content.Question> qs = new ArrayList<Content.Question>();
            for (Object o : Json.arr(m.get("ids"))) {
                Content.Question q = c.question(Json.str(o, ""));
                if (q == null) return null;
                qs.add(q);
            }
            if (qs.isEmpty()) return null;
            TestSession s = new TestSession(Json.str(m.get("m"), PRACTICE), Json.str(m.get("t"), ""),
                    qs, Json.num(m.get("tot"), 0));
            List<Object> sa = Json.arr(m.get("s"));
            List<Object> mt = Json.arr(m.get("mt"));
            List<Object> op = Json.arr(m.get("o"));
            List<Object> fo = Json.arr(m.get("fo"));
            List<Object> fl = Json.arr(m.get("fl"));
            List<Object> ck = Json.arr(m.get("ck"));
            for (int i = 0; i < qs.size(); i++) {
                if (i < sa.size()) s.single[i] = Json.num(sa.get(i), -1);
                if (s.match[i] != null && i < mt.size()) {
                    List<Object> row = Json.arr(mt.get(i));
                    for (int k = 0; k < s.match[i].length && k < row.size(); k++)
                        s.match[i][k] = Json.num(row.get(k), -1);
                }
                if (s.open[i] != null && i < op.size()) {
                    List<Object> row = Json.arr(op.get(i));
                    for (int k = 0; k < s.open[i].length && k < row.size(); k++)
                        s.open[i][k] = Json.str(row.get(k), "");
                }
                if (s.forced[i] != null && i < fo.size()) {
                    List<Object> row = Json.arr(fo.get(i));
                    for (int k = 0; k < s.forced[i].length && k < row.size(); k++)
                        s.forced[i][k] = Json.num(row.get(k), 0) == 1;
                }
                if (i < fl.size()) s.flagged[i] = Json.num(fl.get(i), 0) == 1;
                if (i < ck.size()) s.checked[i] = Json.num(ck.get(i), 0) == 1;
            }
            s.index = Math.max(0, Math.min(qs.size() - 1, Json.num(m.get("i"), 0)));
            s.usedSec = Json.num(m.get("u"), 0);
            Object st = m.get("st");
            if (st instanceof Number) s.startedAt = ((Number) st).longValue();
            s.finished = Json.num(m.get("fin"), 0) == 1;
            return s;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
