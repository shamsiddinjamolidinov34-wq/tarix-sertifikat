package uz.tarix.app;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import uz.tarix.core.Drill;
import uz.tarix.core.Leitner;

/** Sana, shaxs va atamalar kartochkalari (oraliq takrorlash usuli). */
public class CardsActivity extends BaseActivity {
    private final Random rnd = new Random();
    private List<Drill.Card> queue;
    private Leitner deck;
    private int pos, good, bad;
    private boolean revealed;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    private void start() {
        Map<String, Drill.Card> byKey = new HashMap<String, Drill.Card>();
        List<String> keys = new ArrayList<String>();
        for (Drill.Card c : Drill.cards(content())) {
            byKey.put(c.key, c);
            keys.add(c.key);
        }
        deck = prefs.deckC();
        queue = new ArrayList<Drill.Card>();
        for (String k : deck.due(keys, Leitner.today(), 20, 10, rnd)) {
            Drill.Card c = byKey.get(k);
            if (c != null) queue.add(c);
        }
        pos = 0;
        good = 0;
        bad = 0;
        revealed = false;
    }

    @Override
    void build() {
        if (queue == null) start();
        show();
    }

    private static String kind(char k) {
        return k == 'd' ? "Sana" : k == 'p' ? "Shaxs" : "Atama";
    }

    private void show() {
        root.removeAllViews();
        root.addView(ui.title("Kartochkalar"));
        if (queue.isEmpty()) {
            root.addView(ui.body("Hozircha takrorlash uchun kartochka yo'q. Keyinroq qaytib keling "
                    + "yoki avval mavzularni o'qing."));
            addBack();
            return;
        }
        if (pos >= queue.size()) {
            summary();
            return;
        }
        final Drill.Card c = queue.get(pos);
        root.addView(ui.small("Kartochka " + (pos + 1) + " / " + queue.size() + ". Turi: " + kind(c.kind)));
        TextView front = ui.h2(c.front);
        root.addView(front);
        View focus = front;
        if (!revealed) {
            root.addView(ui.button("Javobni ko'rsatish", new View.OnClickListener() {
                public void onClick(View v) {
                    revealed = true;
                    show();
                }
            }));
            say(c.front);
        } else {
            TextView ans = ui.live("Javob: " + c.back);
            root.addView(ans);
            focus = ans;
            root.addView(ui.button("Esladim", answer(c, true)));
            root.addView(ui.flat("Eslay olmadim", answer(c, false)));
        }
        root.addView(ui.flat(revealed ? "Javobni tinglash" : "Savolni tinglash", new View.OnClickListener() {
            public void onClick(View v) {
                Speaker.get(CardsActivity.this).speak(revealed ? c.back : c.front);
            }
        }));
        root.addView(ui.flat("Mashqni tugatish", new View.OnClickListener() {
            public void onClick(View v) {
                pos = queue.size();
                show();
            }
        }));
        Ui.focus(focus);
    }

    private View.OnClickListener answer(final Drill.Card c, final boolean ok) {
        return new View.OnClickListener() {
            public void onClick(View v) {
                deck.record(c.key, ok, Leitner.today());
                prefs.saveDeckC(deck);
                prefs.touchStudy();
                if (ok) good++;
                else bad++;
                pos++;
                revealed = false;
                show();
            }
        };
    }

    private void summary() {
        root.addView(ui.live("Mashq tugadi. Esladim: " + good + ". Eslay olmadim: " + bad + "."));
        root.addView(ui.body("Eslay olmagan kartochkalar tez-tez, esladiganlari esa kamroq qaytadi."));
        root.addView(ui.button("Yana kartochkalar", new View.OnClickListener() {
            public void onClick(View v) {
                start();
                show();
            }
        }));
        addBack();
    }
}
