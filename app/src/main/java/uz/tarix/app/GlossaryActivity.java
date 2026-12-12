package uz.tarix.app;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import uz.tarix.core.Content;

/** Lug'at: atamalar va shaxslar (alifbo tartibida, qidiriladigan). */
public class GlossaryActivity extends BaseActivity {
    private static final class Row {
        String name, desc;
        boolean person;
    }

    private final List<Row> rows = new ArrayList<Row>();
    private LinearLayout list;
    private TextView count;
    private EditText query;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    @Override
    void build() {
        rows.clear();
        Set<String> seen = new HashSet<String>();
        for (Content.Topic t : content().topics) {
            for (Content.Term x : t.terms) add(seen, x.n, x.d, false);
            for (Content.Person p : t.people) add(seen, p.n, p.d, true);
        }
        Collections.sort(rows, new Comparator<Row>() {
            public int compare(Row a, Row b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        root.addView(ui.title("Lug'at"));
        root.addView(ui.small("Atamalar va shaxslar. Qidirish uchun so'z yozing."));
        query = ui.input("Qidirish");
        root.addView(query);
        count = ui.small("");
        root.addView(count);
        list = ui.column();
        root.addView(list);
        watch(query, new Runnable() {
            public void run() {
                fill();
            }
        });
        fill();
        addBack();
    }

    private void add(Set<String> seen, String n, String d, boolean person) {
        if (!seen.add(person + "|" + fold(n) + "|" + fold(d))) return;
        Row r = new Row();
        r.name = n;
        r.desc = d;
        r.person = person;
        rows.add(r);
    }

    private void fill() {
        String f = fold(query.getText().toString().trim());
        list.removeAllViews();
        int n = 0;
        for (Row r : rows) {
            if (f.length() > 0 && !fold(r.name).contains(f) && !fold(r.desc).contains(f)) continue;
            list.addView(ui.entry(r.person ? r.name + " (shaxs)" : r.name, r.desc));
            n++;
        }
        count.setText(n + " ta natija");
    }
}
