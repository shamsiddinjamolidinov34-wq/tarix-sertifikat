package uz.tarix.app;

import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import uz.tarix.core.Content;
import uz.tarix.core.Leitner;
import uz.tarix.core.TestSession;

/** Natija ekrani: ball, taxminiy daraja, toifalar bo'yicha tahlil va xatolarni ko'rib chiqish. */
final class Result {
    private final TestActivity a;
    private final TestSession s;
    private boolean showAll;
    private LinearLayout list;
    private TextView sumView;
    private TextView levelView;

    Result(TestActivity a, TestSession s) {
        this.a = a;
        this.s = s;
    }

    // ---------- umumiy yordamchilar ----------

    static String letter(int k) {
        return String.valueOf((char) ('A' + k));
    }

    static String fmt(double v) {
        if (Math.abs(v - Math.round(v)) < 1e-9) return String.valueOf(Math.round(v));
        return String.format(Locale.US, "%.1f", v).replace('.', ',');
    }

    static String clock(int sec) {
        return (sec / 60) + " daqiqa " + (sec % 60) + " soniya";
    }

    static String correctText(Content.Question q) {
        if (q.type == Content.SINGLE) return letter(q.answer) + ". " + q.options.get(q.answer);
        StringBuilder sb = new StringBuilder();
        if (q.type == Content.MATCH) {
            for (int k = 0; k < q.left.size(); k++) {
                if (k > 0) sb.append('\n');
                sb.append(k + 1).append(". ").append(q.left.get(k)).append(": ")
                        .append(letter(q.pairs[k])).append(". ").append(q.right.get(q.pairs[k]));
            }
            return sb.toString();
        }
        for (int k = 0; k < q.parts.size(); k++) {
            if (k > 0) sb.append('\n');
            List<String> acc = q.parts.get(k).k;
            List<String> few = new ArrayList<String>(acc.subList(0, Math.min(2, acc.size())));
            sb.append((char) ('a' + k)).append(") ").append(BaseActivity.join(few, " yoki "));
        }
        return sb.toString();
    }

    static String userText(TestSession s, int i) {
        Content.Question q = s.qs.get(i);
        if (q.type == Content.SINGLE) {
            int v = s.single[i];
            return v < 0 ? "javob berilmagan" : letter(v) + ". " + q.options.get(v);
        }
        StringBuilder sb = new StringBuilder();
        if (q.type == Content.MATCH) {
            for (int k = 0; k < q.left.size(); k++) {
                int m = s.match[i][k];
                if (k > 0) sb.append('\n');
                sb.append(k + 1).append(". ").append(q.left.get(k)).append(": ")
                        .append(m < 0 ? "tanlanmagan" : letter(m) + ". " + q.right.get(m));
            }
            return sb.toString();
        }
        for (int k = 0; k < q.parts.size(); k++) {
            if (k > 0) sb.append('\n');
            String v = s.open[i][k] == null ? "" : s.open[i][k].trim();
            sb.append((char) ('a' + k)).append(") ").append(v.length() == 0 ? "bo'sh" : v);
            if (s.forced[i][k]) sb.append(" (qo'lda to'g'ri deb hisoblangan)");
        }
        return sb.toString();
    }

    private static void line(StringBuilder sb, String name, double[] r) {
        if (r[1] <= 0) return;
        if (sb.length() > 0) sb.append('\n');
        sb.append(name).append(": ").append(fmt(r[0])).append(" / ").append(fmt(r[1]));
    }

    private String summaryText() {
        double tot = s.total(), mx = s.maxTotal();
        double pct = mx > 0 ? tot * 100.0 / mx : 0;
        return "Ball: " + fmt(tot) + " / " + fmt(mx) + " (" + Math.round(pct) + "%)";
    }

    private String levelText() {
        double tot = s.total(), mx = s.maxTotal();
        double pct = mx > 0 ? tot * 100.0 / mx : 0;
        return "Taxminiy daraja: " + TestSession.level(pct) + ". Bu rasmiy natija emas: rasmiy ball "
                + "topshiriqlar murakkabligiga qarab boshqa usulda hisoblanadi.";
    }

    // ---------- ekran ----------

    void show() {
        final Ui ui = a.ui;
        a.root.removeAllViews();
        a.root.addView(ui.title("Natija"));
        sumView = ui.live(summaryText());
        a.root.addView(sumView);
        levelView = null;
        if (TestSession.EXAM.equals(s.mode)) {
            levelView = ui.body(levelText());
            a.root.addView(levelView);
        }
        a.root.addView(ui.small("Javob berilgan: " + s.answeredCount() + " / " + s.size()
                + ". Sarflangan vaqt: " + clock(s.usedSec) + "."));

        StringBuilder sb = new StringBuilder();
        line(sb, "Siyosiy tarix", s.byCat('S'));
        line(sb, "Ijtimoiy-iqtisodiy tarix", s.byCat('I'));
        line(sb, "Madaniy hayot", s.byCat('M'));
        if (sb.length() > 0) a.root.addView(ui.entry("Mavzu turlari bo'yicha", sb.toString()));
        sb = new StringBuilder();
        line(sb, "Bitta javobli testlar", s.byType(Content.SINGLE));
        line(sb, "Moslashtirish", s.byType(Content.MATCH));
        line(sb, "Yozma (ochiq) topshiriqlar", s.byType(Content.OPEN));
        if (sb.length() > 0) a.root.addView(ui.entry("Topshiriq turlari bo'yicha", sb.toString()));

        a.root.addView(ui.h2("Savollar tahlili"));
        a.root.addView(ui.small("Yozma javoblar matn bo'yicha avtomatik taqqoslanadi. Imlo farqi tufayli "
                + "noto'g'ri hisoblangan bo'lsa, o'zingiz to'g'ri deb belgilashingiz mumkin."));
        list = ui.column();
        a.root.addView(list);
        fill();

        final Button[] tg = new Button[1];
        tg[0] = ui.flat("Barcha savollarni ko'rsatish", new View.OnClickListener() {
            public void onClick(View v) {
                showAll = !showAll;
                tg[0].setText(showAll ? "Faqat xato savollarni ko'rsatish" : "Barcha savollarni ko'rsatish");
                fill();
            }
        });
        a.root.addView(tg[0]);
        if (!a.prefs.deckQ().mistakes(a.allIds()).isEmpty()) {
            a.root.addView(ui.button("Xatolar ustida ishlash", new View.OnClickListener() {
                public void onClick(View v) {
                    a.go(TestActivity.class, "mode", TestSession.MISTAKES);
                    a.finish();
                }
            }));
        }
        a.root.addView(ui.flat("Bosh sahifa", new View.OnClickListener() {
            public void onClick(View v) {
                a.finish();
            }
        }));
        a.scroll.scrollTo(0, 0);
        Ui.focus(sumView);
    }

    private void fill() {
        final Ui ui = a.ui;
        list.removeAllViews();
        int shown = 0;
        for (int i = 0; i < s.size(); i++) {
            final int qi = i;
            Content.Question q = s.qs.get(i);
            boolean full = s.fullyCorrect(i);
            if (full && !showAll) continue;
            shown++;
            String st = full ? "to'g'ri" : !s.answered(i) ? "javob berilmagan"
                    : s.score(i) > 0 ? "qisman to'g'ri" : "noto'g'ri";
            list.addView(ui.h2((i + 1) + "-savol: " + st));
            list.addView(ui.body(q.text));
            list.addView(ui.entry("Sizning javobingiz", userText(s, i)));
            if (!full) list.addView(ui.entry("To'g'ri javob", correctText(q)));
            if (q.expl.length() > 0) {
                list.addView(ui.small("Izoh: " + q.expl
                        + (q.pg > 0 ? " (darslikda taxminan " + q.pg + "-bet)" : "")));
            }
            if (q.type == Content.OPEN) {
                for (int k = 0; k < q.parts.size(); k++) {
                    final int kk = k;
                    boolean forced = s.forced[i][k];
                    if (!forced && s.partOk(i, k)) continue;
                    String tag = String.valueOf((char) ('a' + k));
                    list.addView(ui.flat(forced ? tag + ") qismdagi qo'lda belgini bekor qilish"
                            : tag + ") qismni qo'lda to'g'ri deb hisoblash", new View.OnClickListener() {
                        public void onClick(View v) {
                            manual(qi, kk);
                        }
                    }));
                }
            }
        }
        if (shown == 0) list.addView(ui.body("Barcha savollarga to'g'ri javob berildi. Barakalla!"));
    }

    private void manual(int i, int k) {
        s.forced[i][k] = !s.forced[i][k];
        Content.Question q = s.qs.get(i);
        if (s.fullyCorrect(i) && a.content().question(q.id) != null) {
            Leitner d = a.prefs.deckQ();
            d.record(q.id, true, Leitner.today());
            a.prefs.saveDeckQ(d);
        }
        if (s.answeredCount() > 0) a.prefs.updateLastHistory(s.total());
        sumView.setText(summaryText());
        if (levelView != null) levelView.setText(levelText());
        fill();
        a.announce("Yangilandi. " + summaryText());
    }
}
