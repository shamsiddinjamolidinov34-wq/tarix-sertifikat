package uz.tarix.app;

import android.os.Bundle;
import android.view.View;

import uz.tarix.core.Content;
import uz.tarix.core.TestSession;

/** Bitta mavzu: dars, testlar, sanalar, shaxslar va atamalar. */
public class TopicActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    @Override
    boolean refreshOnResume() {
        return true;
    }

    private View.OnClickListener open(final Class<?> c, final String... kv) {
        return new View.OnClickListener() {
            public void onClick(View v) {
                go(c, kv);
            }
        };
    }

    @Override
    void build() {
        final String id = getIntent().getStringExtra("id");
        Content.Topic t = id == null ? null : content().topic(id);
        if (t == null) {
            root.addView(ui.title("Mavzu topilmadi"));
            addBack();
            return;
        }
        root.addView(ui.title(t.title));
        root.addView(ui.small(bookLabel(t)));
        root.addView(ui.button("Darsni o'qish" + (prefs.lessonDone(id) ? " (o'qilgan)" : ""),
                open(LessonActivity.class, "id", id)));
        root.addView(ui.flat("Mavzu testi: " + t.questions.size() + " ta savol",
                open(TestActivity.class, "mode", TestSession.PRACTICE, "topic", id)));
        root.addView(ui.flat("Mavzu bo'yicha nazorat ishi",
                open(TestActivity.class, "mode", TestSession.CONTROL, "topic", id)));
        root.addView(ui.flat("Sanalar mashqi",
                open(TestActivity.class, "mode", TestSession.DATES, "topic", id)));
        if (!t.dates.isEmpty()) {
            root.addView(ui.h2("Muhim sanalar"));
            for (Content.DateItem d : t.dates) root.addView(ui.entry(d.label, d.t));
        }
        if (!t.people.isEmpty()) {
            root.addView(ui.h2("Shaxslar"));
            for (Content.Person p : t.people) root.addView(ui.entry(p.n, p.d));
        }
        if (!t.terms.isEmpty()) {
            root.addView(ui.h2("Atamalar"));
            for (Content.Term x : t.terms) root.addView(ui.entry(x.n, x.d));
        }
        root.addView(ui.small("Manba: " + t.src));
        addBack();
    }
}
