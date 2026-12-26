package com.talent.svc;

/** The looks you can switch between. NORMAL keeps Simple Voice Chat's own menu. */
enum Theme {
    NORMAL("Normal", 0xF0C6C6C6, 0xFF8B8B8B, 0xFF6F6F6F, 0xFF3F7F3F, 0xFFFFFFFF, 0xFF303030),
    VAPE("Vape", 0xF0141416, 0xFF222226, 0xFF2E2E34, 0xFF05A88A, 0xFFE8E8E8, 0xFFE8E8E8),
    CHRISTMAS("Christmas", 0xF00F2A1C, 0xFF7A1620, 0xFF9C2230, 0xFF1F8A45, 0xFFFFFFFF, 0xFFFFE9A8),
    MIDNIGHT("Midnight", 0xF0100C28, 0xFF231C4A, 0xFF322A66, 0xFF6B5CFF, 0xFFFFFFFF, 0xFFB9B0FF);

    final String label;
    final int panel;
    final int button;
    final int hover;
    final int accent;
    final int text;
    final int title;

    Theme(String label, int panel, int button, int hover, int accent, int text, int title) {
        this.label = label;
        this.panel = panel;
        this.button = button;
        this.hover = hover;
        this.accent = accent;
        this.text = text;
        this.title = title;
    }

    static Theme current() {
        int i = Settings.whole("theme", VAPE.ordinal());
        return values()[Math.floorMod(i, values().length)];
    }
}
