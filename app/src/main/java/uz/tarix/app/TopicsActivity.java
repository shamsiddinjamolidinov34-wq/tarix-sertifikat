package uz.tarix.app;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import uz.tarix.core.Content;

/** Mavzular ro'yxati (kitob bo'yicha guruhlangan). */
public class TopicsActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    @Override
    boolean refreshOnResume() {
        return true;
    }

    @Override
    void build() {
        root.addView(ui.title("Mavzular"));
        String last = "";
        for (final Content.Topic t : content().topics) {
            String book = bookLabel(t);
            if (!book.equals(last)) {
                root.addView(ui.h2(book));
                last = book;
            }
            boolean done = prefs.lessonDone(t.id);
            Button btn = ui.item(t.order + ". " + t.title + (done ? "  ✓" : ""), new View.OnClickListener() {
                public void onClick(View v) {
                    go(TopicActivity.class, "id", t.id);
                }
            });
            btn.setContentDescription(t.order + ". " + t.title + (done ? ". Dars o'qilgan" : ""));
            root.addView(btn);
        }
        addBack();
    }
}
