package uz.tarix.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Darslik asosidagi kontent modeli (mavzular, sanalar, shaxslar, atamalar, savollar). */
public final class Content {
    public static final int SINGLE = 0, MATCH = 1, OPEN = 2;

    public static final class DateItem {
        public int y;
        public String t = "";
        public String label = "";
    }

    public static final class Person {
        public String n = "", d = "";
    }

    public static final class Term {
        public String n = "", d = "";
    }

    public static final class Section {
        public String h = "";
        public final List<String> p = new ArrayList<String>();
    }

    public static final class Part {
        public String q = "";
        public final List<String> k = new ArrayList<String>();
    }

    public static final class Question {
        public String id = "", topicId = "", text = "", expl = "";
        public int type;
        public char cat = 'S';
        public int diff = 2;
        public int pg;
        public final List<String> options = new ArrayList<String>();
        public int answer;
        public final List<String> left = new ArrayList<String>();
        public final List<String> right = new ArrayList<String>();
        public int[] pairs = new int[0];
        public final List<Part> parts = new ArrayList<Part>();

        /** Ball birliklari: yozma topshiriqda har bir qism 1 ball, qolganida 1. */
        public int items() {
            return type == OPEN ? parts.size() : 1;
        }
    }

    public static final class Topic {
        public String id = "", book = "", part = "U", period = "modern", title = "", src = "";
        public int order;
        public final List<Section> lesson = new ArrayList<Section>();
        public final List<DateItem> dates = new ArrayList<DateItem>();
        public final List<Person> people = new ArrayList<Person>();
        public final List<Term> terms = new ArrayList<Term>();
        public final List<Question> questions = new ArrayList<Question>();

        public int grade() {
            return gradeOf(book);
        }
    }

    public final List<Topic> topics = new ArrayList<Topic>();
    private final Map<String, Topic> topicById = new HashMap<String, Topic>();
    private final Map<String, Question> questionById = new HashMap<String, Question>();

    public void add(Topic t) {
        topics.add(t);
        topicById.put(t.id, t);
        for (Question q : t.questions) questionById.put(q.id, q);
    }

    public void sort() {
        Collections.sort(topics, new Comparator<Topic>() {
            public int compare(Topic a, Topic b) {
                int c = partRank(a.part) - partRank(b.part);
                if (c != 0) return c;
                c = a.grade() - b.grade();
                if (c != 0) return c;
                return a.order - b.order;
            }
        });
    }

    public Topic topic(String id) {
        return topicById.get(id);
    }

    public Question question(String id) {
        return questionById.get(id);
    }

    /** cat == 0 bo'lsa istalgan toifa. */
    public List<Question> pool(int type, char cat) {
        List<Question> out = new ArrayList<Question>();
        for (Topic t : topics)
            for (Question q : t.questions)
                if (q.type == type && (cat == 0 || q.cat == cat)) out.add(q);
        return out;
    }

    public List<Question> all() {
        List<Question> out = new ArrayList<Question>();
        for (Topic t : topics) out.addAll(t.questions);
        return out;
    }

    // ---------- yordamchilar ----------

    public static int partRank(String part) {
        if ("U".equals(part)) return 0;
        if ("W".equals(part)) return 1;
        return 2;
    }

    public static int gradeOf(String book) {
        int v = 0;
        boolean any = false;
        for (int i = 0; i < book.length(); i++) {
            char c = book.charAt(i);
            if (c >= '0' && c <= '9') {
                v = v * 10 + (c - '0');
                any = true;
            }
        }
        return any ? v : 0;
    }

    public static String yearLabel(int y) {
        return y < 0 ? "e.a. " + (-y) + "-yil" : y + "-yil";
    }

    // ---------- JSON dan o'qish ----------

    public static Topic parseTopic(String json) {
        Map<String, Object> m = Json.obj(Json.parse(json));
        Topic t = new Topic();
        t.id = Json.str(m.get("id"), "");
        t.book = Json.str(m.get("book"), "");
        t.part = Json.str(m.get("part"), "U");
        t.period = Json.str(m.get("period"), "modern");
        t.title = Json.str(m.get("title"), t.id);
        t.src = Json.str(m.get("src"), "");
        t.order = Json.num(m.get("order"), 0);
        for (Object so : Json.arr(m.get("lesson"))) {
            Map<String, Object> sm = Json.obj(so);
            Section s = new Section();
            s.h = Json.str(sm.get("h"), "");
            for (Object p : Json.arr(sm.get("p"))) s.p.add(Json.str(p, ""));
            t.lesson.add(s);
        }
        for (Object o : Json.arr(m.get("dates"))) {
            Map<String, Object> dm = Json.obj(o);
            DateItem d = new DateItem();
            d.y = Json.num(dm.get("y"), 0);
            d.t = Json.str(dm.get("t"), "");
            d.label = Json.str(dm.get("l"), yearLabel(d.y));
            t.dates.add(d);
        }
        for (Object o : Json.arr(m.get("people"))) {
            Map<String, Object> pm = Json.obj(o);
            Person p = new Person();
            p.n = Json.str(pm.get("n"), "");
            p.d = Json.str(pm.get("d"), "");
            t.people.add(p);
        }
        for (Object o : Json.arr(m.get("terms"))) {
            Map<String, Object> tm = Json.obj(o);
            Term e = new Term();
            e.n = Json.str(tm.get("n"), "");
            e.d = Json.str(tm.get("d"), "");
            t.terms.add(e);
        }
        for (Object o : Json.arr(m.get("q"))) {
            Question q = parseQuestion(Json.obj(o), t.id);
            if (q != null) t.questions.add(q);
        }
        return t;
    }

    private static Question parseQuestion(Map<String, Object> m, String topicId) {
        Question q = new Question();
        q.id = Json.str(m.get("id"), "");
        q.topicId = topicId;
        q.text = Json.str(m.get("q"), "");
        q.expl = Json.str(m.get("e"), "");
        String c = Json.str(m.get("c"), "S");
        q.cat = c.length() > 0 ? c.charAt(0) : 'S';
        q.diff = Json.num(m.get("d"), 2);
        q.pg = Json.num(m.get("pg"), 0);
        String t = Json.str(m.get("t"), "s");
        if (q.id.length() == 0 || q.text.length() == 0) return null;
        if (t.equals("s")) {
            q.type = SINGLE;
            for (Object o : Json.arr(m.get("o"))) q.options.add(Json.str(o, ""));
            q.answer = Json.num(m.get("a"), -1);
            if (q.options.size() < 2 || q.answer < 0 || q.answer >= q.options.size()) return null;
        } else if (t.equals("m")) {
            q.type = MATCH;
            for (Object o : Json.arr(m.get("l"))) q.left.add(Json.str(o, ""));
            for (Object o : Json.arr(m.get("r"))) q.right.add(Json.str(o, ""));
            List<Object> a = Json.arr(m.get("a"));
            q.pairs = new int[a.size()];
            for (int i = 0; i < a.size(); i++) q.pairs[i] = Json.num(a.get(i), -1);
            if (q.left.size() < 2 || q.pairs.length != q.left.size()) return null;
            for (int v : q.pairs) if (v < 0 || v >= q.right.size()) return null;
        } else if (t.equals("o")) {
            q.type = OPEN;
            for (Object o : Json.arr(m.get("p"))) {
                Map<String, Object> pm = Json.obj(o);
                Part p = new Part();
                p.q = Json.str(pm.get("q"), "");
                for (Object k : Json.arr(pm.get("k"))) p.k.add(Json.str(k, ""));
                if (p.k.isEmpty()) return null;
                q.parts.add(p);
            }
            if (q.parts.isEmpty()) return null;
        } else {
            return null;
        }
        return q;
    }
}
