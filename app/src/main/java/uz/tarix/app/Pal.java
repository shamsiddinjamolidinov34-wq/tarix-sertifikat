package uz.tarix.app;

/** Rang sxemalari. Holat (to'g'ri/xato) faqat rangga tayanmaydi: matn va belgi ham ishlatiladi. */
final class Pal {
    final String name;
    final boolean dark;
    final int bg, surface, text, sub, accent, onAccent, ok, bad, line;

    private Pal(String name, boolean dark, int bg, int surface, int text, int sub, int accent,
                int onAccent, int ok, int bad, int line) {
        this.name = name;
        this.dark = dark;
        this.bg = bg;
        this.surface = surface;
        this.text = text;
        this.sub = sub;
        this.accent = accent;
        this.onAccent = onAccent;
        this.ok = ok;
        this.bad = bad;
        this.line = line;
    }

    static final Pal LIGHT = new Pal("Yorug'", false,
            0xFFFFFFFF, 0xFFEEF2F7, 0xFF111111, 0xFF3F4650, 0xFF0B4F9E, 0xFFFFFFFF, 0xFF0B5394, 0xFFA84300, 0xFF8A94A3);
    static final Pal DARK = new Pal("Qorong'i", true,
            0xFF121212, 0xFF1F2430, 0xFFF2F2F2, 0xFFC3C9D3, 0xFF8AB4F8, 0xFF0A1A33, 0xFF8AB4F8, 0xFFFFB070, 0xFF6B7585);
    static final Pal HC_YELLOW = new Pal("Yuqori kontrast: sariq-qora", true,
            0xFF000000, 0xFF000000, 0xFFFFFF00, 0xFFFFFFFF, 0xFFFFFF00, 0xFF000000, 0xFF00FFFF, 0xFFFF9900, 0xFFFFFF00);
    static final Pal HC_WHITE = new Pal("Yuqori kontrast: qora-oq", false,
            0xFFFFFFFF, 0xFFFFFFFF, 0xFF000000, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFF003C8F, 0xFF8A2E00, 0xFF000000);
    static final Pal SEPIA = new Pal("Qog'oz (sepiya)", false,
            0xFFF4ECD8, 0xFFEADFC4, 0xFF2B2118, 0xFF54463A, 0xFF7A3E00, 0xFFFFFFFF, 0xFF1B4F72, 0xFF8E3200, 0xFF8C7A57);

    static final Pal[] ALL = {LIGHT, DARK, HC_YELLOW, HC_WHITE, SEPIA};

    static Pal of(int i) {
        return (i >= 0 && i < ALL.length) ? ALL[i] : LIGHT;
    }
}
