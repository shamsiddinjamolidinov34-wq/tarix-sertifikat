package uz.tarix.app;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

/** Ko'rinish, qulaylik, ovoz va imtihon vaqti sozlamalari. */
public class SettingsActivity extends BaseActivity {
    private TextView rateView, minView, scaleView;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    private View.OnClickListener presetClick(final int kind) {
        return new View.OnClickListener() {
            public void onClick(View v) {
                preset(kind);
            }
        };
    }

    private void preset(int kind) {
        if (kind == 0) {
            // ko'zi ojizlar: ekran o'qigich asosiy, katta tugmalar
            prefs.putInt(Prefs.THEME, 0);
            prefs.putInt(Prefs.SCALE, 130);
            prefs.putBool(Prefs.BOLD, false);
            prefs.putBool(Prefs.BIG, true);
            prefs.putBool(Prefs.AUTOREAD, false);
            prefs.putBool(Prefs.READSR, false);
            prefs.putBool(Prefs.TIMERANN, true);
        } else if (kind == 1) {
            // ko'rishi zaif: yuqori kontrast, yirik qalin matn, ilova ovozi yoqilgan
            prefs.putInt(Prefs.THEME, 2);
            prefs.putInt(Prefs.SCALE, 150);
            prefs.putBool(Prefs.BOLD, true);
            prefs.putBool(Prefs.BIG, true);
            prefs.putBool(Prefs.AUTOREAD, true);
        } else {
            prefs.putInt(Prefs.THEME, 0);
            prefs.putInt(Prefs.SCALE, 100);
            prefs.putBool(Prefs.BOLD, false);
            prefs.putBool(Prefs.BIG, false);
            prefs.putBool(Prefs.AUTOREAD, false);
        }
        toast("Sozlamalar qo'llandi");
        recreate();
    }

    private void box(String label, boolean on, final String key, final boolean redraw) {
        root.addView(ui.check(label, on, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                prefs.putBool(key, checked);
                if (redraw) recreate();
            }
        }));
    }

    private void setScale(int v) {
        int n = Math.max(80, Math.min(200, v));
        if (n == prefs.textScale()) return;
        prefs.putInt(Prefs.SCALE, n);
        recreate();
    }

    private void rate(int delta) {
        int r = Math.max(50, Math.min(200, prefs.ttsRate() + delta));
        prefs.putInt(Prefs.RATE, r);
        Speaker sp = Speaker.get(this);
        sp.setRate(r);
        sp.speak("Ovoz tezligi " + r + " foiz. Matn shu tezlikda o'qiladi.");
        rateView.setText("Ovoz tezligi: " + r + "%");
    }

    private void minutes(int delta) {
        int m = Math.max(30, Math.min(180, prefs.examMinutes() + delta));
        prefs.putInt(Prefs.EXAMMIN, m);
        minView.setText("Imtihon vaqti: " + m + " daqiqa");
        announce("Imtihon vaqti: " + m + " daqiqa.");
    }

    private void system(String action, String fail) {
        try {
            startActivity(new Intent(action));
        } catch (RuntimeException e) {
            toast(fail);
        }
    }

    @Override
    void build() {
        root.addView(ui.title("Sozlamalar"));

        root.addView(ui.h2("Tayyor sozlamalar"));
        root.addView(ui.flat("Ko'zi ojizlar uchun (ekran o'qigich bilan)", presetClick(0)));
        root.addView(ui.flat("Ko'rishi zaif kishilar uchun (yuqori kontrast, yirik matn)", presetClick(1)));
        root.addView(ui.flat("Standart ko'rinish", presetClick(2)));

        root.addView(ui.h2("Ranglar"));
        RadioGroup g = new RadioGroup(this);
        for (int k = 0; k < Pal.ALL.length; k++) {
            RadioButton r = ui.option(Pal.ALL[k].name);
            g.addView(r);
            if (k == prefs.theme()) r.setChecked(true);
        }
        g.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            public void onCheckedChanged(RadioGroup grp, int id) {
                int idx = grp.indexOfChild(grp.findViewById(id));
                if (idx >= 0 && idx != prefs.theme()) {
                    prefs.putInt(Prefs.THEME, idx);
                    recreate();
                }
            }
        });
        root.addView(g);

        scaleView = ui.h2("Matn o'lchami: " + prefs.textScale() + "%");
        root.addView(scaleView);
        root.addView(ui.flat("Matnni kattalashtirish", new View.OnClickListener() {
            public void onClick(View v) {
                setScale(prefs.textScale() + 10);
            }
        }));
        root.addView(ui.flat("Matnni kichiklashtirish", new View.OnClickListener() {
            public void onClick(View v) {
                setScale(prefs.textScale() - 10);
            }
        }));
        box("Qalin shrift", prefs.bold(), Prefs.BOLD, true);
        box("Yirik tugmalar", prefs.bigButtons(), Prefs.BIG, true);

        root.addView(ui.h2("Ovoz"));
        root.addView(ui.small("Ilovaning o'z ovozi qurilmadagi nutq dvigatelidan foydalanadi. "
                + "O'zbek tilida o'qishi uchun o'zbek ovozini qo'llaydigan dvigatelni tanlang."));
        box("Savol va darslarni ilova ovozi avtomatik o'qisin", prefs.autoRead(), Prefs.AUTOREAD, false);
        box("Ekran o'qigich (TalkBack) yoqiq bo'lsa ham ilova ovozi o'qisin", prefs.readWithScreenReader(),
                Prefs.READSR, false);
        box("Imtihonda qolgan vaqtni vaqti-vaqti bilan e'lon qilish", prefs.timerAnnounce(), Prefs.TIMERANN, false);
        rateView = ui.h2("Ovoz tezligi: " + prefs.ttsRate() + "%");
        root.addView(rateView);
        root.addView(ui.flat("Sekinroq", new View.OnClickListener() {
            public void onClick(View v) {
                rate(-10);
            }
        }));
        root.addView(ui.flat("Tezroq", new View.OnClickListener() {
            public void onClick(View v) {
                rate(10);
            }
        }));
        root.addView(ui.flat("Nutq dvigateli sozlamalari", new View.OnClickListener() {
            public void onClick(View v) {
                system("com.android.settings.TTS_SETTINGS", "Sozlamalarni ochib bo'lmadi");
            }
        }));
        root.addView(ui.flat("Qulaylik (TalkBack) sozlamalari", new View.OnClickListener() {
            public void onClick(View v) {
                system(Settings.ACTION_ACCESSIBILITY_SETTINGS, "Sozlamalarni ochib bo'lmadi");
            }
        }));

        root.addView(ui.h2("Imtihon"));
        minView = ui.body("Imtihon vaqti: " + prefs.examMinutes() + " daqiqa");
        root.addView(minView);
        root.addView(ui.flat("Vaqtni 5 daqiqaga kamaytirish", new View.OnClickListener() {
            public void onClick(View v) {
                minutes(-5);
            }
        }));
        root.addView(ui.flat("Vaqtni 5 daqiqaga oshirish", new View.OnClickListener() {
            public void onClick(View v) {
                minutes(5);
            }
        }));
        root.addView(ui.small("Rasmiy imtihon 90 daqiqa. Qo'shimcha vaqt kerak bo'lsa, shu yerdan oshirishingiz mumkin."));
        addBack();
    }
}
