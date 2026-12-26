package com.talent.svc;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.maxhenkel.voicechat.voice.client.ClientManager;
import de.maxhenkel.voicechat.voice.client.ClientVoicechat;
import de.maxhenkel.voicechat.voice.common.PlayerState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** The "who is talking" list on your screen. */
final class Overlay {
    static final String[] COLOR_NAMES = {"White", "Green", "Sky", "Pink", "Gold", "Red", "Purple", "Orange",
            "Yellow", "Lime", "Mint", "Teal", "Blue", "Lavender", "Magenta", "Coral", "Silver", "Peach",
            "Rainbow", "Custom"};
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF5CE68A, 0xFF6FC3FF, 0xFFFF7EC8, 0xFFFFC940, 0xFFFF5C5C,
            0xFFB38CFF, 0xFFFF9640, 0xFFFFF25C, 0xFFB6FF3D, 0xFF9CFFD6, 0xFF2FD6C3, 0xFF4F7CFF, 0xFFD6C4FF,
            0xFFFF4FE0, 0xFFFF7F66, 0xFFC0C8D2, 0xFFFFC9A3};
    static final int RAINBOW = 18;
    static final int CUSTOM = 19;

    static double scale() {
        return Math.max(0.5, Math.min(2.0, Settings.number("overlay.scale", 1.0)));
    }

    static int index() {
        return Math.floorMod(Settings.whole("overlay.color", 1), COLOR_NAMES.length);
    }

    static int custom() {
        return Settings.whole("overlay.custom", 0x00E5FF) & 0xFFFFFF;
    }

    static int colorOf(int i) {
        if (i == CUSTOM) return 0xFF000000 | custom();
        if (i == RAINBOW) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000f;
            return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.65f, 1f);
        }
        return COLORS[i];
    }

    static int color() {
        return colorOf(index());
    }

    static List<String> talking() {
        List<String> names = new ArrayList<>();
        ClientVoicechat client = ClientManager.getClient();
        if (client == null) return names;
        boolean self = Settings.flag("overlay.self", true);
        for (PlayerState state : ClientManager.getPlayerStateManager().getPlayerStates(self)) {
            if (names.size() < 10 && client.getTalkCache().isTalking(state.getUuid())) {
                names.add(state.getName());
            }
        }
        return names;
    }

    static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof MoveScreen) return;
        if (!Settings.flag("overlay.on", true)) return;
        if (!Theme.current().palette().liquid()) {
            fades.clear();
            drawList(g, talking());
            return;
        }
        long now = System.nanoTime();
        float step = 1 - (float) Math.exp(-Math.min(0.1, (now - lastFrame) / 1e9) * 12);
        lastFrame = now;
        List<String> names = talking();
        for (String name : names) fades.putIfAbsent(name, 0f);
        fades.replaceAll((name, fade) -> fade + ((names.contains(name) ? 1 : 0) - fade) * step);
        fades.entrySet().removeIf(e -> e.getValue() < 0.05f && !names.contains(e.getKey()));
        drawList(g, new ArrayList<>(fades.keySet()));
    }

    private static final Map<String, Float> fades = new LinkedHashMap<>();
    private static long lastFrame;

    static void drawList(GuiGraphics g, List<String> names) {
        Minecraft mc = Minecraft.getInstance();
        float s = (float) scale();
        g.pose().pushMatrix();
        g.pose().translate(Settings.whole("overlay.x", 6), Settings.whole("overlay.y", 40));
        g.pose().scale(s, s);
        int y = 0;
        for (String name : names) {
            int w = mc.font.width(name) + 14;
            float fade = Math.max(0.05f, Math.min(1, fades.getOrDefault(name, 1f)));
            int slide = Math.round((1 - fade) * -12);
            int color = Draw.alpha(Draw.mix(Theme.current().palette().accent(), 0xFFFFFFFF, 0.45f), fade);
            Draw.box(g, slide, y, w, 13, 6, Draw.alpha(0, 0.56f * fade));
            Draw.box(g, slide + 3, y + 3, 2, 7, 1, color);
            g.drawString(mc.font, name, slide + 9, y + 3, color, true);
            y += 15;
        }
        g.pose().popMatrix();
    }
}
