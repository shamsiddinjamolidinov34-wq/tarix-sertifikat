import uz.tarix.core.Answers;
import uz.tarix.core.Content;
import uz.tarix.core.Drill;
import uz.tarix.core.Exam;
import uz.tarix.core.Json;
import uz.tarix.core.Leitner;
import uz.tarix.core.TestSession;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Android'siz tekshiriladigan yadro mantiqi testlari. */
public class CoreTests {
    static int checks = 0, fails = 0;

    static void ok(String name, boolean cond) {
        checks++;
        if (!cond) {
            fails++;
            System.out.println("XATO: " + name);
        }
    }

    static String two(int n) {
        return n < 10 ? "0" + n : "" + n;
    }

    /** Sinov uchun sun'iy mavzu JSON i. */
    static String topicJson(String id, String book, int order, int s, int i, int m, int mt, int os, int oi) {
        StringBuilder b = new StringBuilder();
        b.append("{\"id\":\"").append(id).append("\",\"book\":\"").append(book)
                .append("\",\"part\":\"U\",\"period\":\"modern\",\"order\":").append(order)
                .append(",\"title\":\"Sinov ").append(id).append("\",\"src\":\"x\",")
                .append("\"lesson\":[{\"h\":\"H\",\"p\":[\"P\"]}],")
                .append("\"dates\":[{\"y\":1916,\"t\":\"Voqea bir\"},{\"y\":1917,\"t\":\"Voqea ikki\"},")
                .append("{\"y\":-329,\"t\":\"Qadimgi voqea\"},{\"y\":1991,\"t\":\"Mustaqillik\"}],")
                .append("\"people\":[{\"n\":\"Shaxs\",\"d\":\"Tavsif\"}],\"terms\":[{\"n\":\"Atama\",\"d\":\"Izoh\"}],\"q\":[");
        int n = 0;
        boolean first = true;
        String cats = "SIM";
        int[] cnt = {s, i, m};
        for (int c = 0; c < 3; c++) {
            for (int k = 0; k < cnt[c]; k++) {
                n++;
                if (!first) b.append(',');
                first = false;
                b.append("{\"id\":\"").append(id).append('-').append(two(n)).append("\",\"t\":\"s\",\"c\":\"")
                        .append(cats.charAt(c)).append("\",\"d\":").append(1 + k % 3)
                        .append(",\"q\":\"Savol ").append(n).append("?\",\"o\":[\"A\",\"B\",\"C\",\"D\"],\"a\":")
                        .append(n % 4).append(",\"e\":\"Izoh\"}");
            }
        }
        for (int k = 0; k < mt; k++) {
            n++;
            if (!first) b.append(',');
            first = false;
            b.append("{\"id\":\"").append(id).append('-').append(two(n)).append("\",\"t\":\"m\",\"c\":\"S\",\"d\":2,")
                    .append("\"q\":\"Mos keltiring ").append(n).append(".\",\"l\":[\"l1\",\"l2\",\"l3\",\"l4\"],")
                    .append("\"r\":[\"r1\",\"r2\",\"r3\",\"r4\",\"r5\",\"r6\"],\"a\":[2,0,4,1],\"e\":\"Izoh\"}");
        }
        for (int k = 0; k < os + oi; k++) {
            n++;
            if (!first) b.append(',');
            first = false;
            char cc = k < os ? 'S' : 'I';
            b.append("{\"id\":\"").append(id).append('-').append(two(n)).append("\",\"t\":\"o\",\"c\":\"").append(cc)
                    .append("\",\"d\":").append(1 + k % 3).append(",\"q\":\"Ochiq ").append(n).append(".\",")
                    .append("\"p\":[{\"q\":\"a\",\"k\":[\"1370\",\"1370-yil\"]},{\"q\":\"b\",\"k\":[\"Balx\"]}],\"e\":\"Izoh\"}");
        }
        b.append("]}");
        return b.toString();
    }

    static Content build(int topics, int s, int i, int m, int mt, int os, int oi) {
        Content c = new Content();
        for (int t = 1; t <= topics; t++) {
            c.add(Content.parseTopic(topicJson("u10-" + two(t), "u10", t, s, i, m, mt, os, oi)));
        }
        c.sort();
        return c;
    }

    static void testJson() {
        Object o = Json.parse("{\"a\":[1,2,{\"b\":\"x\\\"y\\u00e9\"}],\"c\":true,\"d\":null,\"e\":-3.5}");
        Map<String, Object> m = Json.obj(o);
        ok("json a", Json.arr(m.get("a")).size() == 3);
        ok("json num", Json.num(Json.arr(m.get("a")).get(1), 0) == 2);
        ok("json str", Json.str(Json.obj(Json.arr(m.get("a")).get(2)).get("b"), "").equals("x\"yé"));
        ok("json bool", Boolean.TRUE.equals(m.get("c")));
        ok("json null", m.get("d") == null && m.containsKey("d"));
        String again = Json.write(o);
        ok("json roundtrip", Json.write(Json.parse(again)).equals(again));
        boolean threw = false;
        try {
            Json.parse("{\"a\":}");
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        ok("json xato", threw);
    }

    static void testAnswers() {
        ok("norm apostrof", Answers.norm("O'zbek").equals(Answers.norm("oʻzbek")));
        ok("norm yil", Answers.norm("1370-yil").equals("1370"));
        List<String> k1370 = Arrays.asList("1370", "1370-yil");
        ok("yil mos", Answers.matches("1370-yilda", k1370));
        ok("yil xato", !Answers.matches("1371", k1370));
        ok("ism ichida", Answers.matches("Amir Temur", Arrays.asList("Temur")));
        ok("noto'g'ri", !Answers.matches("Samarqand", Arrays.asList("Balx")));
        ok("bitta harf xatosi", Answers.matches("Shahrisabs", Arrays.asList("Shahrisabz")));
        ok("bo'sh", !Answers.matches("  ", k1370));
        ok("kichik so'z xatosi yo'q", !Answers.matches("Bals", Arrays.asList("Balx")));
    }

    static void testContent() {
        Content c = build(3, 4, 2, 2, 1, 2, 1);
        ok("mavzular", c.topics.size() == 3);
        ok("tartib", c.topics.get(0).id.equals("u10-01") && c.topics.get(2).id.equals("u10-03"));
        ok("grade", c.topics.get(0).grade() == 10);
        ok("savollar", c.topics.get(0).questions.size() == 4 + 2 + 2 + 1 + 3);
        ok("pool S", c.pool(Content.SINGLE, 'S').size() == 12);
        ok("pool hammasi", c.pool(Content.SINGLE, (char) 0).size() == 24);
        Content.Question q = c.question("u10-01-01");
        ok("savol topildi", q != null && q.type == Content.SINGLE && q.cat == 'S');
        Content.Question o = c.question("u10-01-11");
        ok("ochiq", o != null && o.type == Content.OPEN && o.items() == 2);
        ok("sana yorlig'i", c.topics.get(0).dates.get(2).label.equals("e.a. 329-yil"));
        Content.Topic bad = Content.parseTopic("{\"id\":\"x-01\",\"q\":[{\"id\":\"x-01-01\",\"t\":\"s\",\"q\":\"?\",\"o\":[\"a\"],\"a\":0}]}");
        ok("buzuq savol tashlanadi", bad.questions.isEmpty());
    }

    static void testExam() {
        Content c = build(4, 12, 5, 5, 2, 3, 2);
        Exam.Paper p = Exam.build(c, new Random(1), null);
        ok("45 topshiriq", p.tasks.size() == Exam.TASKS && p.missing == 0);
        int items = 0;
        Set<String> ids = new HashSet<String>();
        for (Content.Question q : p.tasks) {
            items += q.items();
            ids.add(q.id);
        }
        ok("55 ball birligi", items == Exam.ITEMS);
        ok("takror yo'q", ids.size() == p.tasks.size());
        boolean shape = true;
        for (int i = 0; i < p.tasks.size(); i++) {
            Content.Question q = p.tasks.get(i);
            if (i < 20) shape &= q.type == Content.SINGLE && q.cat == 'S';
            else if (i < 26) shape &= q.type == Content.SINGLE && q.cat == 'I';
            else if (i < 32) shape &= q.type == Content.SINGLE && q.cat == 'M';
            else if (i < 35) shape &= q.type == Content.MATCH;
            else if (i < 44) shape &= q.type == Content.OPEN && q.cat == 'S';
            else shape &= q.type == Content.OPEN && q.cat == 'I';
        }
        ok("bo'limlar tuzilishi", shape);
        ok("bo'lim nomi", Exam.sectionOf(1).startsWith("Siyosiy") && Exam.sectionOf(33).equals("Moslashtirish")
                && Exam.sectionOf(45).contains("yozma"));
        Set<String> recent = ids;
        Exam.Paper p2 = Exam.build(c, new Random(2), recent);
        int same = 0;
        for (Content.Question q : p2.tasks) if (recent.contains(q.id)) same++;
        ok("yangi savollar afzal", same < p2.tasks.size());

        Content small = build(1, 3, 1, 1, 1, 1, 0);
        Exam.Paper ps = Exam.build(small, new Random(3), null);
        Set<String> sid = new HashSet<String>();
        for (Content.Question q : ps.tasks) sid.add(q.id);
        ok("kam bazada takror yo'q", sid.size() == ps.tasks.size() && ps.missing > 0);
        List<Content.Question> sel = Exam.select(c, null, 10, 2, 4, new Random(4), null);
        ok("select soni", sel.size() == 16);
    }

    static void testSession() {
        Content c = build(4, 12, 5, 5, 2, 3, 2);
        Exam.Paper p = Exam.build(c, new Random(5), null);
        TestSession s = new TestSession(TestSession.EXAM, "Sinov", p.tasks, 5400);
        ok("bo'sh ball 0", s.total() == 0 && s.answeredCount() == 0);
        for (int i = 0; i < s.size(); i++) {
            Content.Question q = s.qs.get(i);
            if (q.type == Content.SINGLE) s.single[i] = q.answer;
            else if (q.type == Content.MATCH) s.match[i] = q.pairs.clone();
            else {
                s.open[i][0] = "1370-yilda";
                s.open[i][1] = "balx";
            }
        }
        ok("hammasi to'g'ri", Math.abs(s.total() - Exam.ITEMS) < 1e-9 && Math.abs(s.maxTotal() - Exam.ITEMS) < 1e-9);
        ok("javoblar soni", s.answeredCount() == Exam.TASKS);
        s.single[0] = (s.qs.get(0).answer + 1) % 4;
        ok("bitta xato", Math.abs(s.total() - (Exam.ITEMS - 1)) < 1e-9);
        s.match[32][0] = (s.match[32][0] + 1) % 6;
        ok("moslashtirish qisman", Math.abs(s.total() - (Exam.ITEMS - 1.25)) < 1e-9);
        s.open[35][1] = "Samarqand";
        ok("yozma qism xato", Math.abs(s.total() - (Exam.ITEMS - 2.25)) < 1e-9);
        s.forced[35][1] = true;
        ok("qo'lda to'g'ri", Math.abs(s.total() - (Exam.ITEMS - 1.25)) < 1e-9);
        double[] cat = s.byCat('I');
        ok("toifa bo'yicha", cat[1] == 6 + 2);
        s.index = 7;
        s.usedSec = 123;
        s.flagged[3] = true;
        TestSession r = TestSession.fromJson(s.toJson(), c);
        ok("saqlash/tiklash", r != null && Math.abs(r.total() - s.total()) < 1e-9 && r.index == 7
                && r.usedSec == 123 && r.flagged[3] && r.forced[35][1] && r.mode.equals(TestSession.EXAM));
        ok("buzuq json", TestSession.fromJson("{}", c) == null && TestSession.fromJson("xx", c) == null);
        ok("daraja", TestSession.level(100).equals("A+") && TestSession.level(50).equals("daraja yo'q")
                && TestSession.level(80).equals("B+"));
    }

    static void testLeitner() {
        Leitner l = new Leitner();
        l.record("a", true, 100);
        ok("quti 2", l.get("a").box == 2 && l.get("a").due == 101);
        l.record("a", false, 101);
        ok("xato quti 1", l.get("a").box == 1 && l.get("a").wrong == 1 && l.get("a").due == 101);
        ok("xatolar ro'yxati", l.mistakes(Arrays.asList("a", "b")).equals(Arrays.asList("a")));
        List<String> due = l.due(Arrays.asList("a", "b", "c"), 101, 10, 1, new Random(1));
        ok("muddati kelganlar", due.size() == 2 && due.get(0).equals("a"));
        ok("kelmagan", l.due(Arrays.asList("a"), 100, 10, 5, new Random(1)).isEmpty());
        Leitner l2 = Leitner.parse(l.toJson());
        ok("json tiklash", l2.get("a").seen == 2 && l2.get("a").wrong == 1 && l2.size() == 1);
        l2.record("a", true, 101);
        l2.record("a", true, 102);
        ok("quti oshadi", l2.get("a").box == 3 && l2.mistakes(Arrays.asList("a")).isEmpty());
        ok("bo'sh json", Leitner.parse("").size() == 0 && Leitner.parse("nonsense").size() == 0);
        int[] t = l2.totals(Arrays.asList("a", "zzz"));
        ok("jami", t[0] == 4 && t[1] == 1);
    }

    static void testDrill() {
        Content c = build(4, 3, 1, 1, 1, 1, 0);
        List<Drill.Card> cards = Drill.cards(c);
        ok("kartochkalar soni", cards.size() == 4 * (4 + 1 + 1));
        Set<String> keys = new HashSet<String>();
        for (Drill.Card k : cards) keys.add(k.key);
        ok("kartochka kalitlari noyob", keys.size() == cards.size());
        List<Content.Question> qs = Drill.dateQuestions(c, null, 8, new Random(7));
        ok("sana savollari", qs.size() == 8);
        boolean good = true;
        for (Content.Question q : qs) {
            good &= q.options.size() == 4 && new HashSet<String>(q.options).size() == 4;
            good &= q.answer >= 0 && q.answer < 4 && q.expl.contains(q.options.get(q.answer));
        }
        ok("variantlar noyob va to'g'ri javob joyida", good);
        List<String> only = Arrays.asList("u10-02");
        List<Content.Question> qs2 = Drill.dateQuestions(c, only, 10, new Random(8));
        boolean all = !qs2.isEmpty();
        for (Content.Question q : qs2) all &= q.topicId.equals("u10-02");
        ok("mavzu bo'yicha filtr", all && qs2.size() == 4);
    }

    public static void main(String[] a) {
        testJson();
        testAnswers();
        testContent();
        testExam();
        testSession();
        testLeitner();
        testDrill();
        System.out.println(checks + " tekshiruv, " + fails + " xato");
        System.exit(fails == 0 ? 0 : 1);
    }
}
