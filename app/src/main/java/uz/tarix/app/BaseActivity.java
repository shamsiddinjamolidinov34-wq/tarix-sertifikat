package uz.tarix.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.accessibility.AccessibilityManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import uz.tarix.core.Content;

/** Barcha ekranlar uchun umumiy asos: ranglar, sarlavha, ovoz va qulaylik yordamchilari. */
abstract class BaseActivity extends Activity {
    Prefs prefs;
    Ui ui;
    ScrollView scroll;
    LinearLayout root;
    private boolean resumedBefore;
    private String look = "";

    /** Ekran tarkibini root ichiga quradi. */
    abstract void build();

    /** Boshqa ekrandan qaytilganda yangilansinmi. */
    boolean refreshOnResume() {
        return false;
    }

    /** Ko'rinish sozlamalari o'zgarganda ekran qayta yaratilsinmi (test paytida yo'q). */
    boolean recreateOnLookChange() {
        return true;
    }

    private String lookNow() {
        return prefs.theme() + "|" + prefs.textScale() + "|" + prefs.bold() + "|" + prefs.bigButtons();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        ui = new Ui(this, prefs);
        look = lookNow();
        Speaker.get(this).setRate(prefs.ttsRate());
        getWindow().getDecorView().setBackgroundColor(ui.p.bg);
        styleBars();
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(ui.p.bg);
        root = ui.column();
        root.setPadding(ui.dp(16), ui.dp(16), ui.dp(16), ui.dp(40));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (resumedBefore && recreateOnLookChange() && !look.equals(lookNow())) {
            recreate();
            return;
        }
        if (resumedBefore && refreshOnResume()) rebuild();
        resumedBefore = true;
    }

    @Override
    protected void onPause() {
        Speaker.get(this).stop();
        super.onPause();
    }

    void rebuild() {
        root.removeAllViews();
        build();
    }

    private void styleBars() {
        Window w = getWindow();
        w.setStatusBarColor(ui.p.bg);
        w.setNavigationBarColor(ui.p.bg);
        if (Build.VERSION.SDK_INT >= 23) {
            View d = w.getDecorView();
            int f = d.getSystemUiVisibility();
            if (ui.p.dark) f &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            else f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) {
                if (ui.p.dark) f &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                else f |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            d.setSystemUiVisibility(f);
        }
    }

    Content content() {
        return Repo.get(this);
    }

    /** TalkBack yoki shunga o'xshash ekran o'qigich (teginib o'rganish) yoqilganmi. */
    boolean screenReaderOn() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        return am != null && am.isEnabled() && am.isTouchExplorationEnabled();
    }

    /** Ilovaning o'z ovozi avtomatik ishlaydimi (ekran o'qigich bilan ikki marta gapirmaslik uchun). */
    boolean autoSpeak() {
        return prefs.autoRead() && (!screenReaderOn() || prefs.readWithScreenReader());
    }

    void say(String s) {
        if (autoSpeak()) Speaker.get(this).speak(s);
    }

    /** Muhim xabar: ekran o'qigich yoqiq bo'lsa u e'lon qiladi, bo'lmasa ilova ovozi (yoqilgan bo'lsa). */
    void announce(String s) {
        if (screenReaderOn()) scroll.announceForAccessibility(s);
        else say(s);
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    void go(Class<?> c, String... kv) {
        Intent i = new Intent(this, c);
        for (int k = 0; k + 1 < kv.length; k += 2) i.putExtra(kv[k], kv[k + 1]);
        startActivity(i);
    }

    void addBack() {
        root.addView(ui.flat("Orqaga", new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        }));
    }

    /** Barcha savollar identifikatorlari. */
    List<String> allIds() {
        List<String> ids = new ArrayList<String>();
        for (Content.Question q : content().all()) ids.add(q.id);
        return ids;
    }

    static String bookLabel(Content.Topic t) {
        String name = "U".equals(t.part) ? "O'zbekiston tarixi"
                : "W".equals(t.part) ? "Jahon tarixi" : "Dunyo dinlari tarixi";
        int g = t.grade();
        return (g > 0 ? g + "-sinf. " : "") + name;
    }

    /** Qidiruv uchun: kichik harfga o'tkazadi va turli apostrof belgilarini bitta ko'rinishga keltiradi. */
    static String fold(String s) {
        return s.toLowerCase(java.util.Locale.ROOT).replace('‘', '\'').replace('’', '\'')
                .replace('ʻ', '\'').replace('ʼ', '\'').replace('`', '\'');
    }

    /** Matn o'zgarganda r ni ishga tushiradi. */
    static void watch(android.widget.EditText e, final Runnable r) {
        e.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence c, int a, int b, int d) {
            }

            public void onTextChanged(CharSequence c, int a, int b, int d) {
            }

            public void afterTextChanged(android.text.Editable ed) {
                r.run();
            }
        });
    }

    static String join(List<String> l, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(l.get(i));
        }
        return sb.toString();
    }
}
