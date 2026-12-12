package uz.tarix.app;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import uz.tarix.core.Content;
import uz.tarix.core.TestSession;

/** Dars matni: o'qish, tinglash, o'qilgan deb belgilash. */
public class LessonActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    private static String fullText(Content.Topic t) {
        StringBuilder sb = new StringBuilder(t.title).append(".\n");
        for (Content.Section s : t.lesson) {
            if (s.h.length() > 0) sb.append(s.h).append(".\n");
            for (String p : s.p) sb.append(p).append('\n');
        }
        return sb.toString();
    }

    private static String doneLabel(boolean d) {
        return d ? "O'qilgan deb belgilangan. Belgini olib tashlash" : "Darsni o'qib bo'ldim deb belgilash";
    }

    @Override
    void build() {
        final String id = getIntent().getStringExtra("id");
        final Content.Topic t = id == null ? null : content().topic(id);
        if (t == null) {
            root.addView(ui.title("Dars topilmadi"));
            addBack();
            return;
        }
        root.addView(ui.title(t.title));
        root.addView(ui.small(bookLabel(t)));
        root.addView(ui.flat("Darsni tinglash", new View.OnClickListener() {
            public void onClick(View v) {
                Speaker.get(LessonActivity.this).speak(fullText(t));
            }
        }));
        root.addView(ui.flat("Tinglashni to'xtatish", new View.OnClickListener() {
            public void onClick(View v) {
                Speaker.get(LessonActivity.this).stop();
            }
        }));
        for (Content.Section s : t.lesson) {
            if (s.h.length() > 0) root.addView(ui.h2(s.h));
            for (String p : s.p) root.addView(ui.body(p));
        }
        root.addView(ui.small("Manba: " + t.src));

        final boolean[] done = {prefs.lessonDone(id)};
        final Button[] btn = new Button[1];
        btn[0] = ui.flat(doneLabel(done[0]), new View.OnClickListener() {
            public void onClick(View v) {
                done[0] = !done[0];
                prefs.setLessonDone(id, done[0]);
                if (done[0]) prefs.touchStudy();
                btn[0].setText(doneLabel(done[0]));
                announce(done[0] ? "O'qilgan deb belgilandi" : "Belgi olib tashlandi");
            }
        });
        root.addView(btn[0]);
        root.addView(ui.button("Mavzu testini boshlash", new View.OnClickListener() {
            public void onClick(View v) {
                go(TestActivity.class, "mode", TestSession.PRACTICE, "topic", id);
            }
        }));
        addBack();
    }
}
