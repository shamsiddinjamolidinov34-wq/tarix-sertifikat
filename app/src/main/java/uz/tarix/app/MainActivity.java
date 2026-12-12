package uz.tarix.app;

import android.os.Bundle;
import android.view.View;

import uz.tarix.core.Content;
import uz.tarix.core.TestSession;

/** Bosh sahifa. */
public class MainActivity extends BaseActivity {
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
        Content c = content();
        root.addView(ui.title("Tarix: milliy sertifikatga tayyorgarlik"));
        if (c.topics.isEmpty()) {
            root.addView(ui.body("Dars materiallari topilmadi. Ilovani qayta o'rnating."));
            root.addView(ui.flat("Ilova haqida", open(AboutActivity.class)));
            return;
        }
        root.addView(ui.small(c.topics.size() + " ta mavzu, " + c.all().size()
                + " ta savol. Internet talab qilinmaydi."));
        int streak = prefs.streak();
        if (streak > 0) root.addView(ui.small("Ketma-ket o'qigan kunlaringiz: " + streak));

        if (prefs.session().length() > 0) {
            root.addView(ui.button("Tugallanmagan imtihonni davom ettirish",
                    open(TestActivity.class, "resume", "1")));
        }
        root.addView(ui.button("Mavzular va darslar", open(TopicsActivity.class)));
        root.addView(ui.button("Imtihonni boshlash: 35 test va 20 yozma, " + prefs.examMinutes() + " daqiqa",
                open(TestActivity.class, "mode", TestSession.EXAM)));
        root.addView(ui.flat("Nazorat ishi", open(TestActivity.class, "mode", TestSession.CONTROL)));
        root.addView(ui.flat("Mashq: tezkor testlar", open(TestActivity.class, "mode", TestSession.PRACTICE)));
        int wrong = prefs.deckQ().mistakes(allIds()).size();
        root.addView(ui.flat("Xatolar ustida ishlash" + (wrong > 0 ? " (" + wrong + " ta)" : ""),
                open(TestActivity.class, "mode", TestSession.MISTAKES)));
        root.addView(ui.flat("Sanalar mashqi", open(TestActivity.class, "mode", TestSession.DATES)));
        root.addView(ui.flat("Kartochkalar: sana, shaxs, atama", open(CardsActivity.class)));
        root.addView(ui.flat("Xronologiya", open(TimelineActivity.class)));
        root.addView(ui.flat("Lug'at: atamalar va shaxslar", open(GlossaryActivity.class)));
        root.addView(ui.flat("Natijalar va statistika", open(StatsActivity.class)));
        root.addView(ui.flat("Sozlamalar: ko'rinish va ovoz", open(SettingsActivity.class)));
        root.addView(ui.flat("Ilova haqida", open(AboutActivity.class)));
    }
}
