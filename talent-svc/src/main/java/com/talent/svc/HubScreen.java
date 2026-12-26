package com.talent.svc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import de.maxhenkel.voicechat.VoicechatClient;
import de.maxhenkel.voicechat.gui.VoiceChatSettingsScreen;
import de.maxhenkel.voicechat.gui.group.GroupScreen;
import de.maxhenkel.voicechat.gui.group.JoinGroupScreen;
import de.maxhenkel.voicechat.voice.client.ClientManager;
import de.maxhenkel.voicechat.voice.client.ClientPlayerStateManager;
import de.maxhenkel.voicechat.voice.client.ClientVoicechat;
import de.maxhenkel.voicechat.voice.client.KeyEvents;
import de.maxhenkel.voicechat.voice.common.ClientGroup;
import de.maxhenkel.voicechat.voice.common.PlayerState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The new voice chat menu. */
final class HubScreen extends Screen {
    private record Spot(int x, int y, int w, int h, Runnable action) {}

    private static final String[] TABS = {"Players", "Overlay", "Presets", "Look"};
    private static final int W = 320;
    private static final int H = 220;
    private static final int ROWS = 5;
    private static int tab = 0;

    private final List<Spot> spots = new ArrayList<>();
    private EditBox search;
    private int left;
    private int top;
    private int scroll;
    private UUID dragging;

    HubScreen() {
        super(Component.literal("Talent`s Simple Voice Chat"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String old = search == null ? "" : search.getValue();
        search = new EditBox(font, left + 8, top + 46, W - 16, 14, Component.literal("Search players"));
        search.setHint(Component.literal("Search players..."));
        search.setValue(old);
        search.setResponder(text -> scroll = 0);
        search.visible = tab == 0;
        addRenderableWidget(search);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme theme = Theme.current();
        spots.clear();
        g.fill(left, top, left + W, top + H, theme.panel);
        g.fill(left, top, left + W, top + 2, theme.accent);
        g.drawString(font, getTitle(), left + 8, top + 9, theme.title, false);

        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            button(g, mouseX, mouseY, left + 8 + i * 77, top + 22, 73, 18, TABS[i], tab == i, () -> {
                tab = index;
                search.visible = index == 0;
            });
        }

        switch (tab) {
            case 0 -> players(g, mouseX, mouseY, theme);
            case 1 -> overlay(g, mouseX, mouseY, theme);
            case 2 -> presets(g, mouseX, mouseY, theme);
            default -> look(g, mouseX, mouseY, theme);
        }
        bottomBar(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, delta);
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String label, boolean on, Runnable action) {
        Theme theme = Theme.current();
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, on ? theme.accent : hover ? theme.hover : theme.button);
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, theme.text);
        spots.add(new Spot(x, y, w, h, action));
    }

    private List<PlayerState> shownPlayers() {
        String wanted = search.getValue().toLowerCase(Locale.ROOT);
        List<PlayerState> list = new ArrayList<>(ClientManager.getPlayerStateManager().getPlayerStates(false));
        list.removeIf(p -> !p.getName().toLowerCase(Locale.ROOT).contains(wanted));
        list.sort(Comparator.<PlayerState, Boolean>comparing(p -> !favorite(p.getUuid()))
                .thenComparing(p -> p.getName().toLowerCase(Locale.ROOT)));
        return list;
    }

    private static boolean favorite(UUID id) {
        return Settings.flag("fav." + id, false);
    }

    private static double volume(UUID id) {
        return VoicechatClient.PLAYER_VOLUME_CONFIG.getVolume(id);
    }

    private static void toggleMute(UUID id) {
        double now = volume(id);
        if (now > 0) {
            Settings.set("before." + id, now);
            VoicechatClient.PLAYER_VOLUME_CONFIG.setVolume(id, 0);
        } else {
            VoicechatClient.PLAYER_VOLUME_CONFIG.setVolume(id, Settings.number("before." + id, 1.0));
        }
        VoicechatClient.PLAYER_VOLUME_CONFIG.save();
    }

    private void players(GuiGraphics g, int mx, int my, Theme theme) {
        List<PlayerState> list = shownPlayers();
        scroll = Math.max(0, Math.min(scroll, list.size() - ROWS));
        if (list.isEmpty()) {
            g.drawString(font, "No other voice chat players found.", left + 8, top + 70, theme.title, false);
        }
        ClientVoicechat client = ClientManager.getClient();
        for (int row = 0; row < ROWS && row + scroll < list.size(); row++) {
            PlayerState player = list.get(row + scroll);
            UUID id = player.getUuid();
            int y = top + 66 + row * 24;
            boolean talking = client != null && client.getTalkCache().isTalking(id);
            button(g, mx, my, left + 8, y, 20, 20, "*", favorite(id), () -> Settings.set("fav." + id, !favorite(id)));
            g.drawString(font, font.plainSubstrByWidth(player.getName(), 86), left + 34, y + 6,
                    talking ? 0xFF3DDC5C : theme.title, false);

            int barX = left + 124;
            g.fill(barX, y + 3, barX + 100, y + 17, theme.button);
            g.fill(barX, y + 3, barX + (int) (volume(id) / 4.0 * 100), y + 17, theme.accent);
            g.drawCenteredString(font, Math.round(volume(id) * 100) + "%", barX + 50, y + 6, theme.text);

            button(g, mx, my, left + 232, y, 80, 20, volume(id) > 0 ? "Mute" : "Unmute", volume(id) <= 0,
                    () -> toggleMute(id));
        }
    }

    private void overlay(GuiGraphics g, int mx, int my, Theme theme) {
        int x = left + 60;
        boolean on = Settings.flag("overlay.on", true);
        boolean self = Settings.flag("overlay.self", true);
        int color = Math.floorMod(Settings.whole("overlay.color", 1), Overlay.COLORS.length);
        button(g, mx, my, x, top + 50, 200, 20, "Talking list: " + (on ? "ON" : "OFF"), on,
                () -> Settings.set("overlay.on", !on));
        button(g, mx, my, x, top + 74, 200, 20, "Show myself: " + (self ? "ON" : "OFF"), self,
                () -> Settings.set("overlay.self", !self));
        button(g, mx, my, x, top + 98, 200, 20, "Color: " + Overlay.COLOR_NAMES[color], false,
                () -> Settings.set("overlay.color", (color + 1) % Overlay.COLORS.length));
        button(g, mx, my, x, top + 122, 98, 20, "Smaller", false,
                () -> Settings.set("overlay.scale", Math.max(0.5, Overlay.scale() - 0.25)));
        button(g, mx, my, x + 102, top + 122, 98, 20, "Bigger", false,
                () -> Settings.set("overlay.scale", Math.min(2.0, Overlay.scale() + 0.25)));
        button(g, mx, my, x, top + 146, 200, 20, "Move it", false, () -> minecraft.setScreen(new MoveScreen()));
        g.drawCenteredString(font, "Size " + Math.round(Overlay.scale() * 100) + "%", left + W / 2, top + 172, theme.title);
    }

    private void presets(GuiGraphics g, int mx, int my, Theme theme) {
        for (int i = 0; i < Presets.NAMES.length; i++) {
            int index = i;
            int y = top + 54 + i * 28;
            g.drawString(font, Presets.NAMES[i], left + 20, y + 6, theme.title, false);
            button(g, mx, my, left + 100, y, 98, 20, "Save current", false, () -> Presets.save(index));
            button(g, mx, my, left + 202, y, 98, 20, Presets.exists(i) ? "Use" : "Empty", false,
                    () -> Presets.load(index));
        }
        double all = VoicechatClient.CLIENT_CONFIG.voiceChatVolume.get();
        g.drawString(font, "Everyone: " + Math.round(all * 100) + "%", left + 20, top + 146, theme.title, false);
        button(g, mx, my, left + 100, top + 140, 98, 20, "Quieter", false, () -> everyone(all - 0.1));
        button(g, mx, my, left + 202, top + 140, 98, 20, "Louder", false, () -> everyone(all + 0.1));
    }

    private static void everyone(double value) {
        VoicechatClient.CLIENT_CONFIG.voiceChatVolume.set(Math.max(0.0, Math.min(3.0, value))).save();
    }

    private void look(GuiGraphics g, int mx, int my, Theme theme) {
        Theme[] all = Theme.values();
        for (int i = 0; i < all.length; i++) {
            int index = i;
            button(g, mx, my, left + 60, top + 52 + i * 26, 200, 22, all[i].label, theme == all[i], () -> {
                Settings.set("theme", index);
                // Normal goes straight back to the original Simple Voice Chat menu
                if (all[index] == Theme.NORMAL) TalentVoice.openOriginal();
            });
        }
        g.drawCenteredString(font, "Normal = the original menu", left + W / 2, top + 162, theme.title);
    }

    private void bottomBar(GuiGraphics g, int mx, int my) {
        ClientPlayerStateManager state = ClientManager.getPlayerStateManager();
        ClientVoicechat client = ClientManager.getClient();
        int y = top + H - 28;
        button(g, mx, my, left + 8, y, 57, 20, state.isMuted() ? "Unmute" : "Mute", state.isMuted(), () -> {
            if (!state.isForceMuted()) state.setMuted(!state.isMuted());
        });
        button(g, mx, my, left + 69, y, 57, 20, state.isDisabled() ? "Undeafen" : "Deafen", state.isDisabled(), () -> {
            if (state.canEnable() && !state.isForceDisabled()) state.setDisabled(!state.isDisabled());
        });
        button(g, mx, my, left + 130, y, 57, 20, "Group", false, () -> {
            if (client == null || client.getConnection() == null
                    || !client.getConnection().getData().groupsEnabled()) return;
            ClientGroup group = state.getGroup();
            minecraft.setScreen(group != null ? new GroupScreen(group) : new JoinGroupScreen());
        });
        button(g, mx, my, left + 191, y, 60, 20, "Settings", false,
                () -> minecraft.setScreen(new VoiceChatSettingsScreen()));
        button(g, mx, my, left + 255, y, 57, 20, "Original", false, TalentVoice::openOriginal);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (super.mouseClicked(event, doubleClick)) return true;
        setFocused(null);
        if (tab == 0) {
            List<PlayerState> list = shownPlayers();
            for (int row = 0; row < ROWS && row + scroll < list.size(); row++) {
                int y = top + 66 + row * 24;
                if (mx >= left + 124 && mx <= left + 224 && my >= y + 3 && my < y + 17) {
                    dragging = list.get(row + scroll).getUuid();
                    slide(mx);
                    return true;
                }
            }
        }
        for (Spot s : spots) {
            if (mx >= s.x() && mx < s.x() + s.w() && my >= s.y() && my < s.y() + s.h()) {
                s.action().run();
                return true;
            }
        }
        return false;
    }

    private void slide(double mx) {
        double value = Math.max(0, Math.min(1, (mx - (left + 124)) / 100.0)) * 4.0;
        VoicechatClient.PLAYER_VOLUME_CONFIG.setVolume(dragging, Math.round(value * 20) / 20.0);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        slide(event.x());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging == null) return super.mouseReleased(event);
        dragging = null;
        VoicechatClient.PLAYER_VOLUME_CONFIG.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // the voice chat key (V) closes the menu, unless you are typing a name
        if (!search.isFocused() && KeyEvents.KEY_VOICE_CHAT.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
