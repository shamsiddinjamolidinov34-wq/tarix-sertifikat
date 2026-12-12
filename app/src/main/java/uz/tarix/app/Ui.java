package uz.tarix.app;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

/** Dasturiy ravishda ko'rinishlar yasaydi: katta tugmalar, yuqori kontrast, TalkBack uchun to'g'ri belgilar. */
final class Ui {
    final Activity a;
    final Pal p;
    final float scale;
    final boolean bold;
    final boolean big;
    private final float density;

    Ui(Activity a, Prefs prefs) {
        this.a = a;
        this.p = Pal.of(prefs.theme());
        this.scale = prefs.textScale() / 100f;
        this.bold = prefs.bold();
        this.big = prefs.bigButtons();
        this.density = a.getResources().getDisplayMetrics().density;
    }

    int dp(float v) {
        return Math.round(v * density);
    }

    // ---------- matnlar ----------
    private TextView tv(String s, float sp, boolean strong, int color) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * scale);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.25f);
        if (strong || bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    void heading(View v) {
        if (Build.VERSION.SDK_INT >= 28) v.setAccessibilityHeading(true);
    }

    TextView title(String s) {
        TextView t = tv(s, 26, true, p.text);
        heading(t);
        t.setPadding(0, dp(8), 0, dp(8));
        return t;
    }

    TextView h2(String s) {
        TextView t = tv(s, 20, true, p.text);
        heading(t);
        t.setPadding(0, dp(14), 0, dp(4));
        return t;
    }

    TextView body(String s) {
        TextView t = tv(s, 17, false, p.text);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    TextView small(String s) {
        TextView t = tv(s, 14, false, p.sub);
        t.setPadding(0, dp(2), 0, dp(2));
        return t;
    }

    /** O'zgarganda ekran o'qigich avtomatik e'lon qiladigan matn. */
    TextView live(String s) {
        TextView t = tv(s, 17, true, p.text);
        t.setPadding(0, dp(8), 0, dp(8));
        t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        return t;
    }

    /** Birinchi qatori qalin, qolgani oddiy: bitta kartochka ko'rinishida. */
    TextView entry(String head, String body) {
        SpannableStringBuilder sb = new SpannableStringBuilder(head);
        sb.setSpan(new StyleSpan(Typeface.BOLD), 0, head.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (body != null && body.length() > 0) sb.append('\n').append(body);
        TextView t = tv("", 17, false, p.text);
        t.setText(sb);
        t.setPadding(dp(14), dp(12), dp(14), dp(12));
        t.setBackground(shape(p.surface, p.line, dp(1)));
        t.setLayoutParams(lp());
        return t;
    }

    // ---------- tugmalar ----------
    private GradientDrawable shape(int fill, int stroke, int sw) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(12));
        g.setStroke(sw, stroke);
        return g;
    }

    static int mix(int x, int y, float t) {
        int r = Math.round(Color.red(x) * (1 - t) + Color.red(y) * t);
        int g = Math.round(Color.green(x) * (1 - t) + Color.green(y) * t);
        int b = Math.round(Color.blue(x) * (1 - t) + Color.blue(y) * t);
        return Color.rgb(r, g, b);
    }

    private Drawable states(int fill, int stroke) {
        StateListDrawable sl = new StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_focused}, shape(fill, p.text, dp(4)));
        sl.addState(new int[]{android.R.attr.state_pressed}, shape(mix(fill, p.text, 0.18f), stroke, dp(2)));
        sl.addState(new int[]{}, shape(fill, stroke, dp(2)));
        return sl;
    }

    /** Ko'rinishning fon va chegara rangini o'zgartiradi (tanlangan / to'g'ri / xato holatlari uchun). */
    void paint(View v, int fill, int stroke) {
        v.setBackground(states(fill, stroke));
    }

    LinearLayout.LayoutParams lp() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        l.topMargin = dp(8);
        return l;
    }

    private Button styled(String label, View.OnClickListener l, int fill, int fg, int stroke, int gravity) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17 * scale);
        b.setTextColor(fg);
        b.setGravity(gravity);
        b.setMinHeight(dp(big ? 76 : 56));
        b.setMinimumHeight(dp(big ? 76 : 56));
        b.setPadding(dp(16), dp(10), dp(16), dp(10));
        b.setBackground(states(fill, stroke));
        b.setStateListAnimator(null);
        if (bold) b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setOnClickListener(l);
        b.setLayoutParams(lp());
        return b;
    }

    /** Asosiy amal tugmasi. */
    Button button(String label, View.OnClickListener l) {
        return styled(label, l, p.accent, p.onAccent, p.accent, Gravity.CENTER);
    }

    /** Ikkinchi darajali amal tugmasi. */
    Button flat(String label, View.OnClickListener l) {
        return styled(label, l, p.surface, p.text, p.line, Gravity.CENTER);
    }

    /** Ro'yxat bandi: chapga tekislangan, ko'p qatorli matn. */
    Button item(String label, View.OnClickListener l) {
        return styled(label, l, p.surface, p.text, p.line, Gravity.CENTER_VERTICAL | Gravity.START);
    }

    /** Test varianti (RadioGroup ichida ishlatiladi). */
    RadioButton option(String s) {
        RadioButton r = new RadioButton(a);
        r.setId(View.generateViewId());
        r.setText(s);
        r.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17 * scale);
        r.setTextColor(p.text);
        r.setMinHeight(dp(big ? 76 : 56));
        r.setPadding(dp(12), dp(10), dp(12), dp(10));
        r.setBackground(states(p.surface, p.line));
        r.setButtonTintList(ColorStateList.valueOf(p.accent));
        if (bold) r.setTypeface(Typeface.DEFAULT_BOLD);
        RadioGroup.LayoutParams l = new RadioGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        l.topMargin = dp(8);
        r.setLayoutParams(l);
        return r;
    }

    /** Katta belgi qutisi (sozlamalar uchun). */
    CheckBox check(String label, boolean on, CompoundButton.OnCheckedChangeListener l) {
        CheckBox c = new CheckBox(a);
        c.setText(label);
        c.setChecked(on);
        c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17 * scale);
        c.setTextColor(p.text);
        c.setMinHeight(dp(big ? 76 : 56));
        c.setPadding(dp(12), dp(10), dp(12), dp(10));
        c.setBackground(states(p.surface, p.line));
        c.setButtonTintList(ColorStateList.valueOf(p.accent));
        if (bold) c.setTypeface(Typeface.DEFAULT_BOLD);
        c.setOnCheckedChangeListener(l);
        c.setLayoutParams(lp());
        return c;
    }

    EditText input(String hint) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setHintTextColor(p.sub);
        e.setTextColor(p.text);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18 * scale);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setMinHeight(dp(56));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        e.setBackground(shape(p.bg, p.text, dp(2)));
        e.setLayoutParams(lp());
        return e;
    }

    // ---------- joylashuv ----------
    LinearLayout column() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    LinearLayout card() {
        LinearLayout l = column();
        l.setPadding(dp(14), dp(12), dp(14), dp(12));
        l.setBackground(shape(p.surface, p.line, dp(1)));
        l.setLayoutParams(lp());
        return l;
    }

    View gap(int h) {
        View v = new View(a);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(h)));
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    View divider() {
        View v = new View(a);
        v.setBackgroundColor(p.line);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        l.topMargin = dp(10);
        l.bottomMargin = dp(10);
        v.setLayoutParams(l);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    /** Ekran o'qigich fokusini shu ko'rinishga o'tkazadi (masalan, yangi savol sarlavhasiga). */
    static void focus(final View v) {
        v.post(new Runnable() {
            public void run() {
                v.requestFocus();
                v.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null);
            }
        });
    }
}
