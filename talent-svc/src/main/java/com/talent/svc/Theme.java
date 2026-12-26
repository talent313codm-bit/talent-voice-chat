package com.talent.svc;

/** The looks you can switch between. NORMAL keeps Simple Voice Chat's own menu. */
enum Theme {
    // saved choices use the position in this list: keep the first four in place
    NORMAL("Normal", 0xF0C6C6C6, 0xF0B4B4B4, 0xFF8B8B8B, 0xFF3F7F3F, 0xFFFFFFFF, 0xFF303030, Effect.NONE),
    VAPE("Vape", 0xF0161618, 0xF00E0E10, 0xFF26262B, 0xFF05A88A, 0xFFE8E8E8, 0xFFE8E8E8, Effect.NONE),
    CHRISTMAS("Christmas", 0xF0123A26, 0xF0081A10, 0xFF7A1620, 0xFF1F8A45, 0xFFFFFFFF, 0xFFFFE9A8, Effect.SNOW),
    MIDNIGHT("Midnight Sky", 0xF0060A24, 0xF0182050, 0xFF1F2860, 0xFF4F6BFF, 0xFFFFFFFF, 0xFFBFCBFF, Effect.STARS),
    MILKY_WAY("Milky Way", 0xF0070714, 0xF01B1430, 0xFF262040, 0xFF8E7CC3, 0xFFFFFFFF, 0xFFE6DCFF, Effect.MILKY_WAY),
    GALAXY("Galaxy", 0xF01A0636, 0xF0050316, 0xFF34155C, 0xFFB44CFF, 0xFFFFFFFF, 0xFFF0C8FF, Effect.GALAXY),
    SUNSET("Sunset", 0xF02D1B4E, 0xF0C2543C, 0xFF6E2F55, 0xFFFF8A3D, 0xFFFFFFFF, 0xFFFFE0B0, Effect.SUN),
    SUN_BLOOM("Sun Bloom", 0xF05A3410, 0xF08A4B12, 0xFF9A5B14, 0xFFE8A400, 0xFFFFFFFF, 0xFFFFF0A0, Effect.BLOOM),
    SAKURA("Sakura", 0xF04A1E36, 0xF02A1020, 0xFF7A3358, 0xFFE8609A, 0xFFFFFFFF, 0xFFFFD0E4, Effect.PETALS),
    OCEAN("Ocean", 0xF0043A52, 0xF0021624, 0xFF0A5270, 0xFF12A5C4, 0xFFFFFFFF, 0xFFB8F2FF, Effect.BUBBLES),
    FOREST("Forest", 0xF0102B16, 0xF0071208, 0xFF1E4626, 0xFF4E9A3A, 0xFFFFFFFF, 0xFFD6F5C0, Effect.FIREFLIES),
    NEON("Neon", 0xF0080010, 0xF0001018, 0xFF1A1030, 0xFFE010A0, 0xFF7CFFF4, 0xFF7CFFF4, Effect.NONE),
    CUSTOM("My Theme", 0, 0, 0, 0, 0, 0, Effect.NONE),
    LIQUID("Liquid", 0xE60A2C4C, 0xE6271752, 0x38FFFFFF, 0xFF2FB8EE, 0xFFFFFFFF, 0xFFD4F4FF, Effect.LIQUID),
    AURORA("Aurora", 0xF0041420, 0xF00A3038, 0xFF12404A, 0xFF2BD69A, 0xFFFFFFFF, 0xFFB8FFE4, Effect.AURORA),
    SYNTHWAVE("Synthwave", 0xF0180838, 0xF04A0E52, 0xFF3A1562, 0xFFFF3CAC, 0xFFFFFFFF, 0xFF4DF3FF, Effect.SYNTH),
    CYBERPUNK("Cyberpunk", 0xF0121018, 0xF01C1826, 0xFF2C2838, 0xFFD8B800, 0xFFFFFFFF, 0xFFFCEE0A, Effect.RAIN),
    MATRIX("Matrix", 0xF0010801, 0xF0021404, 0xFF0A2A10, 0xFF12883A, 0xFFD8FFE0, 0xFF4DFF7A, Effect.RAIN),
    DRACULA("Dracula", 0xF0282A36, 0xF0212230, 0xFF44475A, 0xFF9D6FE8, 0xFFF8F8F2, 0xFFFF79C6, Effect.NONE),
    NORD("Nord", 0xF02E3440, 0xF0272C36, 0xFF434C5E, 0xFF5E81AC, 0xFFECEFF4, 0xFF88C0D0, Effect.SNOW),
    TOKYO("Tokyo Night", 0xF01A1B26, 0xF016161E, 0xFF2F3348, 0xFF5A7BD8, 0xFFC0CAF5, 0xFF7DCFFF, Effect.STARS),
    CATPPUCCIN("Catppuccin", 0xF01E1E2E, 0xF0181825, 0xFF313244, 0xFF8A6FC4, 0xFFCDD6F4, 0xFFF5C2E7, Effect.NONE),
    GRUVBOX("Gruvbox", 0xF0282828, 0xF01D2021, 0xFF3C3836, 0xFFB8651A, 0xFFEBDBB2, 0xFFFABD2F, Effect.NONE),
    AMOLED("Pure Black", 0xFF000000, 0xFF000000, 0xFF18181C, 0xFF4A4AE0, 0xFFFFFFFF, 0xFFFFFFFF, Effect.NONE),
    SNOW_WHITE("Light", 0xF5F4F6FA, 0xF5E2E7F0, 0xFFCDD4E0, 0xFF8EC5FF, 0xFF151A24, 0xFF20304A, Effect.NONE),
    BLOOD_MOON("Blood Moon", 0xF0200406, 0xF0060002, 0xFF3C0C10, 0xFFC0202C, 0xFFFFFFFF, 0xFFFF9090, Effect.EMBERS),
    LAVA("Lava", 0xF0180502, 0xF0661A04, 0xFF52190A, 0xFFE85A10, 0xFFFFFFFF, 0xFFFFC070, Effect.EMBERS),
    ICE("Ice", 0xF0123450, 0xF02A6A8C, 0xFF2C6080, 0xFF48B8E0, 0xFFFFFFFF, 0xFFE0FAFF, Effect.SNOW),
    CANDY("Candy", 0xF0582070, 0xF0205080, 0xFF7A3C90, 0xFFFF5FA8, 0xFFFFFFFF, 0xFFBFFFF0, Effect.BUBBLES),
    GOLD("Gold", 0xF01A1408, 0xF00C0904, 0xFF352A10, 0xFFA88018, 0xFFFFF4D0, 0xFFFFD75A, Effect.STARS),
    HALLOWEEN("Halloween", 0xF0140820, 0xF02A1004, 0xFF3C1C48, 0xFFE0700C, 0xFFFFFFFF, 0xFFFFA030, Effect.FIREFLIES),
    ROSE_GOLD("Rose Gold", 0xF03C2428, 0xF0241418, 0xFF5E3A40, 0xFFC0787C, 0xFFFFFFFF, 0xFFFFD0C4, Effect.PETALS),
    EMERALD("Emerald", 0xF0042C20, 0xF001140E, 0xFF0A4634, 0xFF10A870, 0xFFFFFFFF, 0xFFA8FFD8, Effect.BUBBLES);

    enum Effect {
        NONE("None"), STARS("Stars"), MILKY_WAY("Milky Way"), GALAXY("Galaxy"), SUN("Sun"), BLOOM("Flowers"),
        PETALS("Petals"), SNOW("Snow"), BUBBLES("Bubbles"), FIREFLIES("Fireflies"), LIQUID("Liquid"), AURORA("Aurora"), RAIN("Code Rain"), EMBERS("Embers"), SYNTH("Retro Grid");

        final String label;

        Effect(String label) {
            this.label = label;
        }
    }

    record Palette(int top, int bottom, int button, int accent, int text, int title, Effect effect,
            int menuLine, int blockLine, int lineSize) {
        boolean liquid() {
            return effect == Effect.LIQUID;
        }

        int hover() {
            return Draw.mix(button, 0xFFFFFFFF, 0.18f);
        }
    }

    // the parts of "My Theme" you can colour
    static final String[] PARTS = {"Top", "Bottom", "Buttons", "Highlight", "Text", "Title", "Menu outline", "Block outline"};
    static final int[] DEFAULTS = {0x1B1B3A, 0x3A1B4E, 0x2E2E55, 0x7A5CFF, 0xFFFFFF, 0xFFD966, 0x7A5CFF, 0xB9A8FF};

    final String label;
    private final Palette palette;

    Theme(String label, int top, int bottom, int button, int accent, int text, int title, Effect effect) {
        this.label = label;
        int blockLine = effect == Effect.LIQUID ? 0x55FFFFFF : 0;
        this.palette = new Palette(top, bottom, button, accent, text, title, effect, accent, blockLine, 1);
    }

    static int custom(int part) {
        return Settings.whole("custom." + part, DEFAULTS[part]) & 0xFFFFFF;
    }

    static int lineSize() {
        return Math.floorMod(Settings.whole("custom.line", 1), 3);
    }

    Palette palette() {
        if (this != CUSTOM) return palette;
        int alpha = (int) (Math.max(0.4, Math.min(1.0, Settings.number("custom.solid", 0.94))) * 255) << 24;
        Effect[] effects = Effect.values();
        return new Palette(alpha | custom(0), alpha | custom(1), 0xFF000000 | custom(2), 0xFF000000 | custom(3),
                0xFF000000 | custom(4), 0xFF000000 | custom(5),
                effects[Math.floorMod(Settings.whole("custom.effect", 1), effects.length)],
                lineSize() == 0 ? 0 : 0xFF000000 | custom(6), lineSize() == 0 ? 0 : 0xFF000000 | custom(7),
                lineSize());
    }

    static Theme current() {
        int i = Settings.whole("theme", VAPE.ordinal());
        return values()[Math.floorMod(i, values().length)];
    }
}
