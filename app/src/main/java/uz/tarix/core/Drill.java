package uz.tarix.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;

/** Kartochkalar (sana, shaxs, atama) va sanalar bo'yicha avtomatik test savollari. */
public final class Drill {
    private Drill() {
    }

    public static final class Card {
        public String key = "", topicId = "", front = "", back = "";
        public char kind = 'd';
    }

    public static List<Card> cards(Content c) {
        List<Card> out = new ArrayList<Card>();
        for (Content.Topic t : c.topics) {
            for (int i = 0; i < t.dates.size(); i++) {
                Content.DateItem d = t.dates.get(i);
                out.add(card('d', t, i, "Qaysi yilda sodir bo'lgan: " + clean(d.t) + "?", d.label));
            }
            for (int i = 0; i < t.people.size(); i++) {
                Content.Person p = t.people.get(i);
                out.add(card('p', t, i, p.n + " kim?", p.d));
            }
            for (int i = 0; i < t.terms.size(); i++) {
                Content.Term e = t.terms.get(i);
                out.add(card('t', t, i, e.n + " nima?", e.d));
            }
        }
        return out;
    }

    private static Card card(char kind, Content.Topic t, int i, String front, String back) {
        Card c = new Card();
        c.kind = kind;
        c.topicId = t.id;
        c.key = kind + ":" + t.id + ":" + i;
        c.front = front;
        c.back = back;
        return c;
    }

    static String clean(String s) {
        String t = s.trim();
        while (t.length() > 0) {
            char c = t.charAt(t.length() - 1);
            if (c == '.' || c == '?' || c == '!' || c == ' ') t = t.substring(0, t.length() - 1);
            else break;
        }
        return t;
    }

    /** Sanalar bo'yicha test savollari (topicIds == null bo'lsa barcha mavzulardan). */
    public static List<Content.Question> dateQuestions(Content c, Collection<String> topicIds, int n, Random rnd) {
        List<int[]> pairs = new ArrayList<int[]>();
        for (int ti = 0; ti < c.topics.size(); ti++) {
            Content.Topic t = c.topics.get(ti);
            if (topicIds != null && !topicIds.contains(t.id)) continue;
            for (int di = 0; di < t.dates.size(); di++) pairs.add(new int[]{ti, di});
        }
        Collections.shuffle(pairs, rnd);
        List<Content.Question> out = new ArrayList<Content.Question>();
        for (int[] p : pairs) {
            if (out.size() >= n) break;
            Content.Question q = dateQuestion(c.topics.get(p[0]), p[1], rnd);
            if (q != null) out.add(q);
        }
        return out;
    }

    static Content.Question dateQuestion(Content.Topic t, int idx, Random rnd) {
        Content.DateItem d = t.dates.get(idx);
        List<String> dis = distractors(t, d, rnd);
        if (dis.size() < 3) return null;
        List<String> opts = new ArrayList<String>(dis.subList(0, 3));
        int pos = rnd.nextInt(4);
        opts.add(pos, d.label);
        Content.Question q = new Content.Question();
        q.id = "auto:" + t.id + ":" + idx;
        q.topicId = t.id;
        q.type = Content.SINGLE;
        q.cat = 'S';
        q.diff = 1;
        q.text = "«" + clean(d.t) + "» voqeasi qaysi yilda sodir bo'lgan?";
        q.options.addAll(opts);
        q.answer = pos;
        q.expl = "To'g'ri javob: " + d.label + ".";
        return q;
    }

    private static List<String> distractors(Content.Topic t, Content.DateItem d, Random rnd) {
        LinkedHashSet<String> set = new LinkedHashSet<String>();
        List<Content.DateItem> others = new ArrayList<Content.DateItem>(t.dates);
        Collections.shuffle(others, rnd);
        for (Content.DateItem o : others) {
            if (o.y != d.y && !o.label.equals(d.label)) set.add(o.label);
            if (set.size() >= 3) break;
        }
        int[] deltas = {1, 2, 3, 5, 8, 10, 15, 20, 30, 50};
        int guard = 0;
        while (set.size() < 3 && guard++ < 300) {
            int dl = deltas[rnd.nextInt(deltas.length)] * (rnd.nextBoolean() ? 1 : -1);
            int y = d.y + dl;
            if (y == 0 || (d.y > 0 && y < 0) || (d.y < 0 && y > 0)) continue;
            String lab = Content.yearLabel(y);
            if (!lab.equals(d.label)) set.add(lab);
        }
        return new ArrayList<String>(set);
    }
}
