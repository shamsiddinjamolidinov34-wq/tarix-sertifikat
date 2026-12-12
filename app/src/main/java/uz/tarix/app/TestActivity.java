package uz.tarix.app;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import uz.tarix.core.Content;
import uz.tarix.core.Drill;
import uz.tarix.core.Exam;
import uz.tarix.core.Leitner;
import uz.tarix.core.TestSession;

/** Imtihon, nazorat ishi va mashqlar: savollar, vaqt, tekshirish va natija. */
public class TestActivity extends BaseActivity {
    TestSession s;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean ticking;
    private boolean recreated;
    private boolean justChecked;
    private TextView timerView;
    private String notice = "";

    private final Runnable tick = new Runnable() {
        public void run() {
            if (s == null || s.finished) {
                ticking = false;
                return;
            }
            s.usedSec++;
            updateTimer();
            if (s.totalSec > 0) {
                int left = s.totalSec - s.usedSec;
                if (left <= 0) {
                    ticking = false;
                    announce("Vaqt tugadi.");
                    finishTest();
                    return;
                }
                if (prefs.timerAnnounce() && (left == 3600 || left == 1800 || left == 900
                        || left == 600 || left == 300 || left == 60)) {
                    announce("Qolgan vaqt: " + (left / 60) + " daqiqa.");
                }
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        recreated = b != null;
        build();
    }

    @Override
    boolean recreateOnLookChange() {
        return false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        startTicker();
    }

    @Override
    protected void onPause() {
        stopTicker();
        persist();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (s != null && !s.finished) leave();
        else finish();
    }

    private void startTicker() {
        if (ticking || s == null || s.finished) return;
        ticking = true;
        handler.postDelayed(tick, 1000);
    }

    private void stopTicker() {
        ticking = false;
        handler.removeCallbacks(tick);
    }

    private void persist() {
        if (s != null && !s.finished && !s.instant()) prefs.saveSession(s.toJson());
    }

    // ---------- sessiyani tuzish ----------

    private void init() {
        Content c = content();
        String mode = getIntent().getStringExtra("mode");
        String topic = getIntent().getStringExtra("topic");
        boolean resume = "1".equals(getIntent().getStringExtra("resume"))
                || (recreated && prefs.session().length() > 0);
        if (resume) {
            s = TestSession.fromJson(prefs.session(), c);
            if (s == null) {
                prefs.clearSession();
                notice = "Saqlangan imtihonni tiklab bo'lmadi.";
            }
            return;
        }
        Random rnd = new Random();
        Content.Topic t = topic == null ? null : c.topic(topic);
        List<Content.Question> qs = new ArrayList<Content.Question>();
        String title;
        int sec = 0;
        if (TestSession.EXAM.equals(mode)) {
            Exam.Paper p = Exam.build(c, rnd, prefs.recent());
            qs.addAll(p.tasks);
            if (p.missing > 0) notice = "Bazada savol yetarli emas: " + p.missing + " ta topshiriq kam.";
            title = "Imtihon";
            sec = prefs.examMinutes() * 60;
        } else if (TestSession.CONTROL.equals(mode)) {
            if (t != null) {
                qs.addAll(Exam.select(c, Collections.singleton(t.id), 8, 1, 2, rnd, prefs.recent()));
                title = "Nazorat ishi: " + t.title;
            } else {
                qs.addAll(Exam.select(c, null, 20, 2, 4, rnd, prefs.recent()));
                title = "Nazorat ishi";
            }
            sec = qs.size() * 100;
        } else if (TestSession.MISTAKES.equals(mode)) {
            for (String id : prefs.deckQ().mistakes(allIds())) {
                Content.Question q = c.question(id);
                if (q != null) qs.add(q);
            }
            Collections.shuffle(qs, rnd);
            while (qs.size() > 30) qs.remove(qs.size() - 1);
            title = "Xatolar ustida ishlash";
        } else if (TestSession.DATES.equals(mode)) {
            Collection<String> ids = new ArrayList<String>();
            if (t != null) ids.add(t.id);
            else for (Content.Topic x : c.topics) ids.add(x.id);
            qs.addAll(Drill.dateQuestions(c, ids, 15, rnd));
            title = t != null ? "Sanalar mashqi: " + t.title : "Sanalar mashqi";
        } else {
            mode = TestSession.PRACTICE;
            if (t != null) {
                qs.addAll(t.questions);
                Collections.shuffle(qs, rnd);
                title = "Mavzu testi: " + t.title;
            } else {
                qs.addAll(Exam.select(c, null, 15, 1, 1, rnd, Collections.<String>emptySet()));
                title = "Mashq";
            }
        }
        if (qs.isEmpty()) return;
        s = new TestSession(mode, title, qs, sec);
        if (!s.instant()) {
            prefs.clearSession();
            persist();
        }
    }

    @Override
    void build() {
        if (s == null) init();
        if (s == null) {
            root.addView(ui.title("Test"));
            root.addView(ui.body(notice.length() > 0 ? notice
                    : "Bu rejim uchun savollar topilmadi. Avval mavzular bo'yicha mashq qilib ko'ring."));
            addBack();
            return;
        }
        if (s.finished) new Result(this, s).show();
        else showQuestion();
    }

    // ---------- savol ekrani ----------

    private void showQuestion() {
        root.removeAllViews();
        final int i = s.index;
        final Content.Question q = s.qs.get(i);
        final boolean locked = s.instant() && s.checked[i];
        if (i == 0 && notice.length() > 0) root.addView(ui.small(notice));
        root.addView(ui.small(s.title));
        if (TestSession.EXAM.equals(s.mode)) root.addView(ui.small(Exam.sectionOf(i + 1)));
        timerView = null;
        if (s.totalSec > 0) {
            timerView = ui.small("");
            timerView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            root.addView(timerView);
            updateTimer();
        }
        TextView head = ui.h2("Savol " + (i + 1) + " / " + s.size() + (s.flagged[i] ? "  (belgilangan)" : ""));
        head.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(head);
        TextView qv = ui.body(q.text);
        qv.setContentDescription((i + 1) + "-savol, jami " + s.size() + " ta"
                + (s.flagged[i] ? ", belgilangan" : "") + ". " + q.text);
        ui.heading(qv);
        root.addView(qv);

        if (q.type == Content.SINGLE) singleView(i, q, locked);
        else if (q.type == Content.MATCH) matchView(i, q, locked);
        else openView(i, q, locked);

        View focusTarget = qv;
        if (locked) focusTarget = feedback(i, q);
        final boolean last = i == s.size() - 1;
        if (s.instant()) {
            if (!locked) {
                root.addView(ui.button("Tekshirish", new View.OnClickListener() {
                    public void onClick(View v) {
                        check(i);
                    }
                }));
            }
            root.addView(nextButton(i, last, locked));
        } else {
            root.addView(nextButton(i, last, true));
        }
        root.addView(ui.flat("Savolni tinglash", new View.OnClickListener() {
            public void onClick(View v) {
                Speaker.get(TestActivity.this).speak(speakText(q, i));
            }
        }));
        if (i > 0) {
            root.addView(ui.flat("Oldingi savol", new View.OnClickListener() {
                public void onClick(View v) {
                    goTo(i - 1);
                }
            }));
        }
        root.addView(ui.flat("Boshqa amallar", new View.OnClickListener() {
            public void onClick(View v) {
                more();
            }
        }));
        if (justChecked) {
            justChecked = false;
        } else if (!locked) {
            say(speakText(q, i));
        }
        Ui.focus(focusTarget);
    }

    private Button nextButton(final int i, final boolean last, boolean primary) {
        String label = last ? (s.instant() ? "Natijani ko'rish" : "Tugatish va natijani ko'rish")
                : (primary ? "Keyingi savol" : "Keyingi savol (o'tkazib yuborish)");
        View.OnClickListener l = new View.OnClickListener() {
            public void onClick(View v) {
                if (last) {
                    if (s.instant()) finishTest();
                    else confirmFinish();
                } else {
                    goTo(i + 1);
                }
            }
        };
        return primary ? ui.button(label, l) : ui.flat(label, l);
    }

    private void singleView(final int i, final Content.Question q, boolean locked) {
        RadioGroup g = new RadioGroup(this);
        final List<RadioButton> rbs = new ArrayList<RadioButton>();
        for (int k = 0; k < q.options.size(); k++) {
            String label = Result.letter(k) + ". " + q.options.get(k);
            if (locked && k == q.answer) label = "To'g'ri javob: " + label;
            else if (locked && k == s.single[i]) label = "Sizning javobingiz (noto'g'ri): " + label;
            RadioButton r = ui.option(label);
            g.addView(r);
            rbs.add(r);
            if (locked) {
                r.setEnabled(false);
                if (k == q.answer) ui.paint(r, Ui.mix(ui.p.surface, ui.p.ok, 0.3f), ui.p.ok);
                else if (k == s.single[i]) ui.paint(r, Ui.mix(ui.p.surface, ui.p.bad, 0.3f), ui.p.bad);
            }
            if (s.single[i] == k) r.setChecked(true);
        }
        if (!locked) {
            g.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
                public void onCheckedChanged(RadioGroup group, int id) {
                    for (int k = 0; k < rbs.size(); k++) if (rbs.get(k).getId() == id) s.single[i] = k;
                }
            });
        }
        root.addView(g);
    }

    private void matchView(final int i, final Content.Question q, final boolean locked) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < q.right.size(); k++) {
            if (k > 0) sb.append('\n');
            sb.append(Result.letter(k)).append(". ").append(q.right.get(k));
        }
        root.addView(ui.entry("Variantlar", sb.toString()));
        if (!locked) root.addView(ui.small("Har bir band uchun tugmani bosib, mos variantni tanlang."));
        for (int k = 0; k < q.left.size(); k++) {
            final int kk = k;
            final Button b = ui.item("", null);
            matchText(b, i, q, kk, locked);
            if (locked) {
                boolean ok = s.match[i][kk] == q.pairs[kk];
                ui.paint(b, Ui.mix(ui.p.surface, ok ? ui.p.ok : ui.p.bad, 0.3f), ok ? ui.p.ok : ui.p.bad);
            } else {
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        chooseMatch(i, q, kk, b);
                    }
                });
            }
            root.addView(b);
        }
    }

    private void matchText(Button b, int i, Content.Question q, int k, boolean locked) {
        int m = s.match[i][k];
        String pick = m >= 0 ? Result.letter(m) + ". " + q.right.get(m) : "tanlanmagan";
        String t = (k + 1) + ". " + q.left.get(k) + ":  " + pick;
        if (locked) {
            if (m == q.pairs[k]) t += "\nTo'g'ri";
            else t += "\nNoto'g'ri. To'g'ri javob: " + Result.letter(q.pairs[k]) + ". " + q.right.get(q.pairs[k]);
        }
        b.setText(t);
        b.setContentDescription((k + 1) + "-band: " + q.left.get(k) + ". Tanlangan variant: " + pick
                + (locked ? (m == q.pairs[k] ? ". To'g'ri." : ". Noto'g'ri. To'g'ri javob: "
                + Result.letter(q.pairs[k]) + ". " + q.right.get(q.pairs[k])) : ""));
    }

    private void chooseMatch(final int i, final Content.Question q, final int k, final Button b) {
        String[] items = new String[q.right.size()];
        for (int r = 0; r < items.length; r++) items[r] = Result.letter(r) + ". " + q.right.get(r);
        new AlertDialog.Builder(this)
                .setTitle((k + 1) + "-band: " + q.left.get(k))
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        s.match[i][k] = which;
                        matchText(b, i, q, k, false);
                    }
                })
                .setNeutralButton("Tozalash", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        s.match[i][k] = -1;
                        matchText(b, i, q, k, false);
                    }
                })
                .setNegativeButton("Bekor qilish", null)
                .show();
    }

    private void openView(final int i, final Content.Question q, boolean locked) {
        for (int k = 0; k < q.parts.size(); k++) {
            final int kk = k;
            TextView label = ui.body(((char) ('a' + k)) + ") " + q.parts.get(k).q);
            root.addView(label);
            EditText e = ui.input("Javobingizni yozing");
            e.setId(View.generateViewId());
            label.setLabelFor(e.getId());
            e.setText(s.open[i][k]);
            if (locked) {
                e.setEnabled(false);
            } else {
                e.addTextChangedListener(new TextWatcher() {
                    public void beforeTextChanged(CharSequence c, int st, int cnt, int after) {
                    }

                    public void onTextChanged(CharSequence c, int st, int before, int cnt) {
                    }

                    public void afterTextChanged(Editable ed) {
                        s.open[i][kk] = ed.toString();
                    }
                });
            }
            root.addView(e);
        }
    }

    /** Tekshirilgan savol uchun natija va izoh; fokus uchun birinchi ko'rinishni qaytaradi. */
    private View feedback(int i, Content.Question q) {
        boolean ok = s.fullyCorrect(i);
        double sc = s.score(i);
        String head = ok ? "To'g'ri!" : (sc > 0 ? "Qisman to'g'ri: " + Result.fmt(sc) + " / " + Result.fmt(s.max(i))
                : "Noto'g'ri.");
        TextView h = ui.live(head);
        ui.paint(h, Ui.mix(ui.p.surface, ok ? ui.p.ok : ui.p.bad, 0.3f), ok ? ui.p.ok : ui.p.bad);
        h.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        h.setLayoutParams(ui.lp());
        root.addView(h);
        if (!ok) root.addView(ui.entry("To'g'ri javob", Result.correctText(q)));
        String pg = q.pg > 0 ? " (darslikda taxminan " + q.pg + "-bet)" : "";
        if (q.expl.length() > 0 || pg.length() > 0) root.addView(ui.body("Izoh: " + q.expl + pg));
        return h;
    }

    private void check(int i) {
        Content.Question q = s.qs.get(i);
        if (!s.answered(i)) {
            toast("Avval javob bering");
            announce("Avval javob bering.");
            return;
        }
        s.checked[i] = true;
        if (content().question(q.id) != null) {
            Leitner d = prefs.deckQ();
            d.record(q.id, s.fullyCorrect(i), Leitner.today());
            prefs.saveDeckQ(d);
        }
        prefs.touchStudy();
        justChecked = true;
        showQuestion();
    }

    private void goTo(int n) {
        if (n < 0 || n >= s.size()) return;
        s.index = n;
        persist();
        showQuestion();
        scroll.scrollTo(0, 0);
    }

    // ---------- qo'shimcha amallar ----------

    private void more() {
        final int i = s.index;
        final List<String> labels = new ArrayList<String>();
        final List<Runnable> acts = new ArrayList<Runnable>();
        if (!s.instant()) {
            labels.add(s.flagged[i] ? "Belgini olib tashlash" : "Savolni belgilash (keyinroq qaytish uchun)");
            acts.add(new Runnable() {
                public void run() {
                    s.flagged[i] = !s.flagged[i];
                    announce(s.flagged[i] ? "Savol belgilandi." : "Belgi olib tashlandi.");
                    showQuestion();
                }
            });
        }
        labels.add("Savollar ro'yxati");
        acts.add(new Runnable() {
            public void run() {
                listDialog();
            }
        });
        if (s.totalSec > 0) {
            labels.add("Qolgan vaqtni aytish");
            acts.add(new Runnable() {
                public void run() {
                    announce(timeLeftText());
                }
            });
        }
        labels.add(s.instant() ? "Mashqni tugatish" : "Tugatish va natijani ko'rish");
        acts.add(new Runnable() {
            public void run() {
                confirmFinish();
            }
        });
        labels.add(s.instant() ? "Chiqish" : "Chiqish (keyinroq davom ettirish)");
        acts.add(new Runnable() {
            public void run() {
                leave();
            }
        });
        new AlertDialog.Builder(this)
                .setTitle("Boshqa amallar")
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        acts.get(which).run();
                    }
                })
                .setNegativeButton("Yopish", null)
                .show();
    }

    private void listDialog() {
        String[] items = new String[s.size()];
        for (int k = 0; k < items.length; k++) {
            items[k] = (k + 1) + "-savol: " + (s.answered(k) ? "javob berilgan" : "javob berilmagan")
                    + (s.flagged[k] ? ", belgilangan" : "");
        }
        new AlertDialog.Builder(this)
                .setTitle("Savollar ro'yxati")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        goTo(which);
                    }
                })
                .setNegativeButton("Yopish", null)
                .show();
    }

    private void confirmFinish() {
        int left = s.size() - s.answeredCount();
        new AlertDialog.Builder(this)
                .setTitle("Tugatamizmi?")
                .setMessage(left > 0 ? "Javob berilmagan savollar: " + left + " ta. Baribir tugatilsinmi?"
                        : "Barcha savollarga javob berilgan. Tugatilsinmi?")
                .setPositiveButton("Ha, tugatish", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        finishTest();
                    }
                })
                .setNegativeButton("Yo'q", null)
                .show();
    }

    private void leave() {
        if (!s.instant()) {
            persist();
            toast("Imtihon saqlandi. Bosh sahifadan davom ettirishingiz mumkin.");
        }
        finish();
    }

    void finishTest() {
        if (s == null || s.finished) return;
        stopTicker();
        s.finished = true;
        prefs.clearSession();
        Content c = content();
        if (!s.instant()) {
            Leitner d = prefs.deckQ();
            List<String> ids = new ArrayList<String>();
            for (int i = 0; i < s.size(); i++) {
                Content.Question q = s.qs.get(i);
                ids.add(q.id);
                if (s.answered(i) && c.question(q.id) != null) d.record(q.id, s.fullyCorrect(i), Leitner.today());
            }
            prefs.saveDeckQ(d);
            prefs.addRecent(ids);
        }
        prefs.touchStudy();
        if (s.answeredCount() > 0) prefs.addHistory(s.mode, s.title, s.total(), s.maxTotal(), s.usedSec);
        new Result(this, s).show();
        announce("Test tugadi. Natija: " + Result.fmt(s.total()) + " / " + Result.fmt(s.maxTotal()) + " ball.");
    }

    // ---------- vaqt va matn ----------

    private void updateTimer() {
        if (timerView == null || s == null || s.totalSec <= 0) return;
        int left = Math.max(0, s.totalSec - s.usedSec);
        timerView.setText("Qolgan vaqt: " + String.format(Locale.US, "%d:%02d", left / 60, left % 60));
    }

    private String timeLeftText() {
        int left = Math.max(0, s.totalSec - s.usedSec);
        return "Qolgan vaqt: " + (left / 60) + " daqiqa " + (left % 60) + " soniya.";
    }

    private String speakText(Content.Question q, int i) {
        StringBuilder sb = new StringBuilder();
        sb.append(i + 1).append("-savol. ").append(q.text).append('\n');
        if (q.type == Content.SINGLE) {
            for (int k = 0; k < q.options.size(); k++) {
                sb.append(Result.letter(k)).append(". ").append(q.options.get(k)).append(".\n");
            }
        } else if (q.type == Content.MATCH) {
            sb.append("Band raqamlari:\n");
            for (int k = 0; k < q.left.size(); k++) sb.append(k + 1).append(". ").append(q.left.get(k)).append(".\n");
            sb.append("Variantlar:\n");
            for (int k = 0; k < q.right.size(); k++) {
                sb.append(Result.letter(k)).append(". ").append(q.right.get(k)).append(".\n");
            }
        } else {
            for (int k = 0; k < q.parts.size(); k++) {
                sb.append((char) ('a' + k)).append(") ").append(q.parts.get(k).q).append('\n');
            }
        }
        return sb.toString();
    }
}
