package uz.tarix.app;

import android.os.Bundle;

import java.util.LinkedHashSet;
import java.util.Set;

import uz.tarix.core.Content;

/** Ilova, manbalar, qulaylik va maxfiylik haqida. */
public class AboutActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    @Override
    void build() {
        root.addView(ui.title("Ilova haqida"));
        root.addView(ui.body("Bu ilova tarix fanidan milliy sertifikat imtihoniga tayyorlanish uchun yaratilgan: "
                + "darslar, mavzu testlari, nazorat ishlari, imtihon mashqi, sanalar va kartochkalar. "
                + "Dars matnlari, savollar va izohlar O'zbekiston Respublikasi umumiy o'rta ta'lim maktablari "
                + "tarix darsliklariga tayanadi."));

        root.addView(ui.h2("Imtihon tuzilishi"));
        root.addView(ui.body("Namunaviy imtihon: 45 topshiriq, 90 daqiqa. Ulardan 32 tasi bitta javobli test, "
                + "3 tasi moslashtirish (jami 35 ta test) va 10 tasi a va b qismli yozma topshiriq (20 ta yozma). "
                + "Jami 55 ball. Noto'g'ri javob uchun ball ayirilmaydi."));
        root.addView(ui.body("Natijadagi daraja (A+, A, B+, B, C+, C) taxminiy: foizni 75 ballik shkalaga "
                + "o'tkazib hisoblanadi. Rasmiy ball topshiriqlar murakkabligini hisobga oluvchi usulda "
                + "chiqariladi, shuning uchun ilovadagi daraja rasmiy natija emas."));

        root.addView(ui.h2("Manbalar"));
        Set<String> srcs = new LinkedHashSet<String>();
        for (Content.Topic t : content().topics) if (t.src.length() > 0) srcs.add(t.src);
        for (String s : srcs) root.addView(ui.body("• " + s));
        root.addView(ui.body("Har bir savol izohida darslikdagi taxminiy bet ko'rsatiladi. "
                + "O'qituvchi yoki o'quvchi matnni bosma darslik bilan solishtirib tekshirishi mumkin. "
                + "Aniq farq topsangiz, darslikdagi variant to'g'ri hisoblanadi."));

        root.addView(ui.h2("Qulaylik"));
        root.addView(ui.body("Ilova ekran o'qigichlar (TalkBack) bilan ishlash uchun mo'ljallangan: sarlavhalar "
                + "belgilangan, test variantlari alohida tanlanadi, vaqt faqat so'ralganda va muhim paytlarda "
                + "e'lon qilinadi. Ko'rishi zaiflar uchun 5 ta rang rejimi (yorug', qorong'i, ikki xil "
                + "yuqori kontrast va sepiya), matn o'lchamini kattalashtirish, qalin shrift va "
                + "yirik tugmalar bor. Ilovaning o'z ovozi qurilmadagi nutq dvigatelidan foydalanadi."));

        root.addView(ui.h2("Maxfiylik"));
        root.addView(ui.body("Ilova internetga ulanmaydi va hech qanday ruxsat so'ramaydi. "
                + "Natijalar va sozlamalar faqat shu qurilmada saqlanadi."));
        addBack();
    }
}
