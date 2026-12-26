package com.talent.svc;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Click or drag to put the talking list where you want it. */
final class MoveScreen extends Screen {
    MoveScreen() {
        super(Component.literal("Move talking list"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.drawCenteredString(font, "Drag to move the list. Press Esc when done.", width / 2, 8, 0xFFFFFFFF);
        Overlay.drawList(g, List.of("Example player", "Another player"));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        place(event);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        place(event);
        return true;
    }

    private void place(MouseButtonEvent event) {
        Settings.data.setProperty("overlay.x", String.valueOf((int) Math.max(0, Math.min(width - 40, event.x()))));
        Settings.data.setProperty("overlay.y", String.valueOf((int) Math.max(0, Math.min(height - 20, event.y()))));
    }

    @Override
    public void onClose() {
        Settings.save();
        minecraft.setScreen(new HubScreen());
    }
}
