package com.talent.svc;

import java.util.ArrayList;
import java.util.List;

import de.maxhenkel.voicechat.voice.client.ClientManager;
import de.maxhenkel.voicechat.voice.client.ClientVoicechat;
import de.maxhenkel.voicechat.voice.common.PlayerState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** The "who is talking" list on your screen. */
final class Overlay {
    static final String[] COLOR_NAMES = {"White", "Green", "Sky", "Pink", "Gold", "Red"};
    static final int[] COLORS = {0xFFFFFFFF, 0xFF5CE68A, 0xFF6FC3FF, 0xFFFF7EC8, 0xFFFFC940, 0xFFFF5C5C};

    static double scale() {
        return Math.max(0.5, Math.min(2.0, Settings.number("overlay.scale", 1.0)));
    }

    static int color() {
        return COLORS[Math.floorMod(Settings.whole("overlay.color", 1), COLORS.length)];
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
        drawList(g, talking());
    }

    static void drawList(GuiGraphics g, List<String> names) {
        Minecraft mc = Minecraft.getInstance();
        float s = (float) scale();
        g.pose().pushMatrix();
        g.pose().translate(Settings.whole("overlay.x", 6), Settings.whole("overlay.y", 40));
        g.pose().scale(s, s);
        int y = 0;
        for (String name : names) {
            int w = mc.font.width(name) + 14;
            g.fill(0, y, w, y + 13, 0x90000000);
            g.fill(0, y, 3, y + 13, color());
            g.drawString(mc.font, name, 8, y + 3, color(), true);
            y += 15;
        }
        g.pose().popMatrix();
    }
}
