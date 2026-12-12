package uz.tarix.app;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import uz.tarix.core.Content;
import uz.tarix.core.Json;
import uz.tarix.core.Leitner;
import uz.tarix.core.TestSession;

/** O'quv natijalari: ketma-ket kunlar, darslar, savollar va oxirgi urinishlar. */
public class StatsActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    private static String modeName(String m) {
        if (TestSession.EXAM.equals(m)) return "Imtihon";
        if (TestSession.CONTROL.equals(m)) return "Nazorat ishi";
        if (TestSession.PRACTICE.equals(m)) return "Mashq";
        if (TestSession.MISTAKES.equals(m)) return "Xatolar ustida ishlash";
        if (TestSession.DATES.equals(m)) return "Sanalar mashqi";
        return m;
    }

    private static double num(Object o) {
        return o instanceof Number ? ((Number) o).doubleValue() : 0;
    }

    @Override
    void build() {
        Content c = content();
        root.addView(ui.title("Natijalar va statistika"));
        int done = 0;
        for (Content.Topic t : c.topics) if (prefs.lessonDone(t.id)) done++;
        List<String> ids = allIds();
        Leitner d = prefs.deckQ();
        int[] tot = d.totals(ids);
        int wrong = d.mistakes(ids).size();
        root.addView(ui.entry("Umumiy holat",
                "Ketma-ket o'qigan kunlar: " + prefs.streak()
                        + "\nO'qilgan darslar: " + done + " / " + c.topics.size()
                        + "\nKo'rilgan savollar: " + tot[0] + " / " + ids.size()
                        + "\nHozir xato deb turgan savollar: " + wrong));
        if (wrong > 0) {
            root.addView(ui.button("Xatolar ustida ishlash", new View.OnClickListener() {
                public void onClick(View v) {
                    go(TestActivity.class, "mode", TestSession.MISTAKES);
                }
            }));
        }

        root.addView(ui.h2("Oxirgi natijalar"));
        List<Map<String, Object>> h = prefs.history();
        if (h.isEmpty()) {
            root.addView(ui.body("Hozircha natijalar yo'q. Imtihon yoki mashq ishlang."));
        }
        SimpleDateFormat fmt = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US);
        int shown = 0;
        for (int k = h.size() - 1; k >= 0 && shown < 10; k--, shown++) {
            Map<String, Object> m = h.get(k);
            double e = num(m.get("e")), x = num(m.get("x"));
            long when = (long) num(m.get("t"));
            int pct = x > 0 ? (int) Math.round(e * 100.0 / x) : 0;
            root.addView(ui.entry(fmt.format(new Date(when)) + ", " + modeName(Json.str(m.get("m"), "")),
                    Json.str(m.get("n"), "") + "\nBall: " + Result.fmt(e) + " / " + Result.fmt(x)
                            + " (" + pct + "%). Vaqt: " + Result.clock((int) num(m.get("s"))) + "."));
        }

        root.addView(ui.gap(12));
        root.addView(ui.flat("O'qish natijalarini o'chirish", new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(StatsActivity.this)
                        .setTitle("Natijalarni o'chirish")
                        .setMessage("Barcha natijalar, kartochkalar holati va o'qilgan darslar belgilari o'chadi. "
                                + "Sozlamalar saqlanadi. Davom etilsinmi?")
                        .setPositiveButton("Ha, o'chirish", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dlg, int which) {
                                prefs.resetProgress();
                                rebuild();
                                announce("Natijalar o'chirildi.");
                            }
                        })
                        .setNegativeButton("Yo'q", null)
                        .show();
            }
        }));
        addBack();
    }
}
