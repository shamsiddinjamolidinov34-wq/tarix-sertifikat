package uz.tarix.app;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import uz.tarix.core.Content;

/** Barcha mavzulardagi sanalar: yil bo'yicha tartiblangan, qidiriladigan ro'yxat. */
public class TimelineActivity extends BaseActivity {
    private static final class Row {
        int y;
        String label, text, topic;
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
        for (Content.Topic t : content().topics) {
            for (Content.DateItem d : t.dates) {
                Row r = new Row();
                r.y = d.y;
                r.label = d.label;
                r.text = d.t;
                r.topic = t.title;
                rows.add(r);
            }
        }
        Collections.sort(rows, new Comparator<Row>() {
            public int compare(Row a, Row b) {
                return a.y - b.y;
            }
        });
        root.addView(ui.title("Xronologiya"));
        root.addView(ui.small("Barcha mavzulardagi sanalar yil bo'yicha. Qidirish uchun yil yoki so'z yozing."));
        query = ui.input("Qidirish: yil yoki so'z");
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

    private void fill() {
        String f = fold(query.getText().toString().trim());
        list.removeAllViews();
        int n = 0;
        for (Row r : rows) {
            if (f.length() > 0 && !fold(r.label).contains(f) && !fold(r.text).contains(f)) continue;
            list.addView(ui.entry(r.label, r.text + "\n(" + r.topic + ")"));
            n++;
        }
        count.setText(n + " ta natija");
    }
}
