package com.talent.svc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoubleConsumer;

import de.maxhenkel.voicechat.VoicechatClient;
import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.gui.VoiceChatSettingsScreen;
import de.maxhenkel.voicechat.net.ClientServerNetManager;
import de.maxhenkel.voicechat.net.CreateGroupPacket;
import de.maxhenkel.voicechat.net.JoinGroupPacket;
import de.maxhenkel.voicechat.net.LeaveGroupPacket;
import de.maxhenkel.voicechat.voice.client.ClientManager;
import de.maxhenkel.voicechat.voice.client.ClientPlayerStateManager;
import de.maxhenkel.voicechat.voice.client.ClientVoicechat;
import de.maxhenkel.voicechat.voice.client.KeyEvents;
import de.maxhenkel.voicechat.voice.client.MicrophoneActivationType;
import de.maxhenkel.voicechat.voice.client.speaker.AudioType;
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
    private record Spot(int x, int y, int w, int h, Runnable click, DoubleConsumer drag, String name) {}

    private enum Page { PLAYERS, GROUPS, CREATE, PASSWORD, OVERLAY, COLOR, PRESETS, THEMES, EDITOR, SETTINGS, TRAIL, BLOCK }

    private static final String[] TABS = {"Players", "Groups", "Sky Overlay", "Presets", "Themes"};
    private static final Page[] TAB_PAGES = {Page.PLAYERS, Page.GROUPS, Page.OVERLAY, Page.PRESETS, Page.THEMES};
    private static final String[] TYPE_NAMES = {"Normal", "Open", "Isolated"};
    private static final int W = 340;
    private static final int H = 236;
    private static Page page = Page.PLAYERS;

    private final List<Spot> spots = new ArrayList<>();
    private final Map<String, Float> anim = new HashMap<>();
    private long lastFrame = System.nanoTime();
    private float step;
    private float seconds;
    private float tabX = Float.NaN;
    private float tabSpeed;
    private long clickTime;
    private long pageTime;
    private int pageDirection;
    private int clickX;
    private int clickY;
    private int themePage = -1;
    private Theme.Palette shown;
    private final Deque<Trail.Point> preview = new ArrayDeque<>();
    private String mixing = "block.custom";
    private EditBox search;
    private EditBox groupName;
    private EditBox password;
    private Theme.Palette look;
    private ClientGroup joining;
    private DoubleConsumer dragging;
    private int groupType;
    private int part;
    private int left;
    private int top;
    private int scroll;

    HubScreen() {
        super(Component.literal("Talent`s Simple Voice Chat"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        search = box(search, 48, "Search players...", 32);
        search.setResponder(text -> scroll = 0);
        groupName = box(groupName, 70, "Group name", 24);
        password = box(password, 106, "Password (leave empty for none)", 32);
        showBoxes();
    }

    private EditBox box(EditBox old, int y, String hint, int length) {
        EditBox box = new EditBox(font, left + 12, top + y, W - 24, 14, Component.literal(hint));
        box.setHint(Component.literal(hint));
        box.setMaxLength(length);
        if (old != null) box.setValue(old.getValue());
        addRenderableWidget(box);
        return box;
    }

    private void showBoxes() {
        search.visible = page == Page.PLAYERS;
        groupName.visible = page == Page.CREATE;
        password.visible = page == Page.CREATE || page == Page.PASSWORD;
    }

    private void open(Page next) {
        if (next != page) {
            pageDirection = next.ordinal() > page.ordinal() ? 1 : -1;
            pageTime = System.nanoTime();
        }
        page = next;
        scroll = 0;
        setFocused(null);
        showBoxes();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme theme = Theme.current();
        spots.clear();
        long now = System.nanoTime();
        seconds = (float) Math.min(0.05, (now - lastFrame) / 1e9);
        step = 1 - (float) Math.exp(-seconds * 11);
        lastFrame = now;
        look = fadeTo(theme.palette());
        // the liquid look slides up into place when it opens
        float opened = look.liquid() ? ease("open", 1, 0) : 1;
        g.pose().pushMatrix();
        g.pose().translate(0, (1 - opened) * 18);
        int round = look.liquid() ? 16 : 10;
        Draw.ring(g, left - 3, top - 2, W + 6, H + 7, round + 3, 3, 0x40000000);
        Draw.box(g, left, top, W, H, round, look.top(), look.bottom());
        if (!Settings.fast()) Draw.effect(g, look.effect(), left, top, W, H);
        if (look.menuLine() != 0) {
            int size = Math.max(1, look.lineSize());
            Draw.ring(g, left - size, top - size, W + size * 2, H + size * 2, round + size, size, look.menuLine());
        }
        g.drawString(font, getTitle(), left + 12, top + 9, look.title(), true);

        float pill = 0;
        int current = 0;
        for (int i = 0; i < TABS.length; i++) {
            Page target = TAB_PAGES[i];
            boolean on = page == target || page == Page.EDITOR && i == 4 || (page == Page.COLOR || page == Page.TRAIL || page == Page.BLOCK) && i == 2
                    || (page == Page.CREATE || page == Page.PASSWORD) && i == 1;
            if (on) current = i;
            button(g, mouseX, mouseY, left + 10 + i * 65, top + 22, 60, 18, TABS[i], on && !look.liquid(),
                    () -> open(target));
        }
        if (look.liquid()) { // one springy highlight that flows from tab to tab
            float target = left + 10 + current * 65;
            if (Float.isNaN(tabX)) tabX = target;
            for (int i = 0; i < 4; i++) { // small steps keep the spring steady
                tabSpeed += ((target - tabX) * 190 - tabSpeed * 23) * seconds / 4;
                tabX += tabSpeed * seconds / 4;
            }
            float stretch = Math.min(26, Math.abs(tabSpeed) * 0.05f);
            g.pose().pushMatrix();
            g.pose().translate(tabX - stretch / 2, top + 22);
            Draw.box(g, 0, 0, Math.round(60 + stretch), 18, 9, look.accent());
            g.pose().popMatrix();
            g.drawCenteredString(font, TABS[current], left + 40 + current * 65, top + 27, look.text());
        }

        // pages glide in from the side on the liquid look
        float slide = 0;
        if (look.liquid()) {
            float progress = Math.min(1, (now - pageTime) / 380_000_000f);
            slide = (float) Math.pow(1 - progress, 3) * 60 * pageDirection;
        }
        g.enableScissor(left + 2, top + 41, left + W - 2, top + H - 30);
        g.pose().pushMatrix();
        g.pose().translate(slide, 0);
        switch (page) {
            case PLAYERS -> players(g, mouseX, mouseY);
            case GROUPS -> groups(g, mouseX, mouseY);
            case CREATE -> create(g, mouseX, mouseY);
            case PASSWORD -> askPassword(g, mouseX, mouseY);
            case OVERLAY -> overlay(g, mouseX, mouseY);
            case COLOR -> customColor(g, mouseX, mouseY);
            case PRESETS -> presets(g, mouseX, mouseY);
            case THEMES -> themes(g, mouseX, mouseY, theme);
            case EDITOR -> editor(g, mouseX, mouseY);
            case SETTINGS -> settings(g, mouseX, mouseY);
            case TRAIL -> trail(g, mouseX, mouseY);
            case BLOCK -> blockPage(g, mouseX, mouseY);
        }
        super.render(g, mouseX, mouseY, delta);
        g.pose().popMatrix();
        g.disableScissor();
        bottomBar(g, mouseX, mouseY);
        hoverName(g, mouseX, mouseY);
        g.pose().popMatrix();
    }

    private boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private float ease(String key, float target, float start) {
        float value = anim.getOrDefault(key, start);
        value += (target - value) * step;
        anim.put(key, value);
        return value;
    }

    /** A box in the theme's style, with the block outline if the theme has one. */
    private void block(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        int r = look.liquid() ? Math.min(w, h) / 2 : radius;
        Draw.box(g, x, y, w, h, r, color);
        if (look.blockLine() != 0) {
            Draw.ring(g, x, y, w, h, r, look.lineSize() == 2 ? 1.5f : 0.75f, look.blockLine());
        }
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String label, boolean on, Runnable action) {
        boolean hover = over(mx, my, x, y, w, h);
        spots.add(new Spot(x, y, w, h, action, null, label));
        if (!look.liquid()) {
            block(g, x, y, w, h, 6, on ? look.accent() : hover ? look.hover() : look.button());
            g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, look.text());
            return;
        }
        String key = page + ":" + x + "," + y;
        float glow = ease(key, hover ? 1 : 0, 0);
        float filled = ease(key + "on", on ? 1 : 0, on ? 1 : 0);
        float age = (System.nanoTime() - clickTime) / 1e9f;
        boolean clicked = over(clickX, clickY, x, y, w, h);
        float squish = clicked && age < 0.3f ? (float) Math.sin(Math.PI * age / 0.3f) * 0.07f : 0;
        float size = (1 + glow * 0.035f) * (1 - squish);
        g.pose().pushMatrix();
        g.pose().translate(x + w / 2f, y + h / 2f);
        g.pose().scale(size, size);
        g.pose().translate(-x - w / 2f, -y - h / 2f);
        block(g, x, y, w, h, 6, Draw.mix(Draw.mix(look.button(), look.hover(), glow), look.accent(), filled));
        Draw.box(g, x + 6, y + 2, w - 12, h / 3, h / 6, 0x22FFFFFF); // shine
        if (clicked && age < 0.55f) { // ripple spreading from where you clicked
            float progress = age / 0.55f;
            int r = 4 + Math.round((1 - (1 - progress) * (1 - progress)) * w * 0.8f);
            g.enableScissor(x + 3, y + 1, x + w - 3, y + h - 1);
            Draw.box(g, clickX - r, clickY - r, r * 2, r * 2, r, Draw.alpha(0xFFFFFF, 0.35f * (1 - progress)));
            g.disableScissor();
        }
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, look.text());
        g.pose().popMatrix();
    }

    private Theme.Palette fadeTo(Theme.Palette to) {
        if (shown == null || !to.liquid() && !shown.liquid()) {
            shown = to;
        } else {
            shown = new Theme.Palette(Draw.mix(shown.top(), to.top(), step), Draw.mix(shown.bottom(), to.bottom(), step),
                    Draw.mix(shown.button(), to.button(), step), Draw.mix(shown.accent(), to.accent(), step),
                    Draw.mix(shown.text(), to.text(), step), Draw.mix(shown.title(), to.title(), step), to.effect(),
                    Draw.mix(shown.menuLine(), to.menuLine(), step), Draw.mix(shown.blockLine(), to.blockLine(), step),
                    to.lineSize());
        }
        return shown;
    }

    private void slider(GuiGraphics g, int x, int y, int w, double value, String label, int fill, DoubleConsumer change) {
        float v = (float) Math.max(0, Math.min(1, value));
        if (look.liquid()) v = ease(page + ":s" + x + "," + y, v, v);
        block(g, x, y, w, 14, 7, look.button());
        if (v > 0.001f) Draw.box(g, x, y, Math.max(14, Math.round(w * v)), 14, 7, fill);
        g.drawCenteredString(font, label, x + w / 2, y + 3, look.text());
        spots.add(new Spot(x, y, w, 14, null, mx -> change.accept(Math.max(0, Math.min(1, (mx - x) / (double) w))), label));
    }

    private void note(GuiGraphics g, String text, int y) {
        g.drawCenteredString(font, text, left + W / 2, top + y, look.title());
    }

    // ---------------------------------------------------------------- players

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

    private void players(GuiGraphics g, int mx, int my) {
        String wanted = search.getValue().toLowerCase(Locale.ROOT);
        List<PlayerState> list = new ArrayList<>(ClientManager.getPlayerStateManager().getPlayerStates(false));
        list.removeIf(p -> !p.getName().toLowerCase(Locale.ROOT).contains(wanted));
        list.sort(Comparator.<PlayerState, Boolean>comparing(p -> !favorite(p.getUuid()))
                .thenComparing(p -> p.getName().toLowerCase(Locale.ROOT)));
        scroll = Math.max(0, Math.min(scroll, list.size() - 5));
        if (list.isEmpty()) note(g, "No other voice chat players found.", 90);
        ClientVoicechat client = ClientManager.getClient();
        for (int row = 0; row < 5 && row + scroll < list.size(); row++) {
            PlayerState player = list.get(row + scroll);
            UUID id = player.getUuid();
            int y = top + 68 + row * 26;
            boolean talking = client != null && client.getTalkCache().isTalking(id);
            block(g, left + 10, y - 2, W - 20, 24, 8, 0x40000000);
            info(left + 10, y - 2, W - 20, 24, "Player: " + player.getName());
            button(g, mx, my, left + 13, y, 20, 20, "*", favorite(id), () -> Settings.set("fav." + id, !favorite(id)));
            g.drawString(font, font.plainSubstrByWidth(player.getName(), 90), left + 40, y + 6,
                    talking ? 0xFF3DDC5C : look.text(), true);
            slider(g, left + 136, y + 3, 110, volume(id) / 4.0, Math.round(volume(id) * 100) + "%", look.accent(),
                    v -> VoicechatClient.PLAYER_VOLUME_CONFIG.setVolume(id, Math.round(v * 80) / 20.0));
            button(g, mx, my, left + 254, y, 72, 20, volume(id) > 0 ? "Mute" : "Unmute", volume(id) <= 0,
                    () -> toggleMute(id));
        }
    }

    // ---------------------------------------------------------------- groups

    private static boolean groupsAllowed() {
        ClientVoicechat client = ClientManager.getClient();
        return client != null && client.getConnection() != null && client.getConnection().getData().groupsEnabled();
    }

    private static List<String> members(UUID group) {
        List<String> names = new ArrayList<>();
        for (PlayerState state : ClientManager.getPlayerStateManager().getPlayerStates(true)) {
            if (group.equals(state.getGroup())) names.add(state.getName());
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    private void groups(GuiGraphics g, int mx, int my) {
        if (!groupsAllowed()) {
            note(g, "Groups are not available on this server.", 100);
            return;
        }
        ClientGroup mine = ClientManager.getPlayerStateManager().getGroup();
        if (mine != null) {
            List<String> names = members(mine.getId());
            scroll = Math.max(0, Math.min(scroll, names.size() - 8));
            note(g, "You are in: " + mine.getName() + " (" + names.size() + ")", 50);
            for (int i = 0; i < 8 && i + scroll < names.size(); i++) {
                int x = left + 16 + i % 2 * 158;
                int y = top + 66 + i / 2 * 24;
                block(g, x, y, 150, 20, 8, 0x50000000);
                info(x, y, 150, 20, "Member: " + names.get(i + scroll));
                g.drawString(font, font.plainSubstrByWidth(names.get(i + scroll), 138), x + 7, y + 6, look.text(), true);
            }
            button(g, mx, my, left + 110, top + 176, 120, 20, "Leave group", false,
                    () -> ClientServerNetManager.sendToServer(new LeaveGroupPacket()));
            return;
        }
        List<ClientGroup> list = new ArrayList<>(ClientManager.getGroupManager().getGroups());
        list.removeIf(ClientGroup::isHidden);
        list.sort(Comparator.comparing(ClientGroup::getName, String.CASE_INSENSITIVE_ORDER));
        scroll = Math.max(0, Math.min(scroll, list.size() - 4));
        if (list.isEmpty()) note(g, "No groups yet. Make the first one!", 100);
        for (int row = 0; row < 4 && row + scroll < list.size(); row++) {
            ClientGroup group = list.get(row + scroll);
            int y = top + 50 + row * 30;
            block(g, left + 10, y, W - 20, 26, 8, 0x50000000);
            info(left + 10, y, W - 20, 26, "Group: " + group.getName());
            String name = group.getName() + (group.hasPassword() ? " (locked)" : "");
            g.drawString(font, font.plainSubstrByWidth(name, 200), left + 18, y + 4, look.text(), true);
            g.drawString(font, font.plainSubstrByWidth(String.join(", ", members(group.getId())), 225),
                    left + 18, y + 15, look.title(), false);
            button(g, mx, my, left + 260, y + 3, 64, 20, "Join", false, () -> {
                if (group.hasPassword()) {
                    joining = group;
                    password.setValue("");
                    open(Page.PASSWORD);
                } else {
                    ClientServerNetManager.sendToServer(new JoinGroupPacket(group.getId(), null));
                }
            });
        }
        button(g, mx, my, left + 110, top + 176, 120, 20, "+ Create group", false, () -> {
            password.setValue("");
            open(Page.CREATE);
        });
    }

    private void create(GuiGraphics g, int mx, int my) {
        note(g, "New group", 52);
        button(g, mx, my, left + 70, top + 132, 200, 20, "Type: " + TYPE_NAMES[groupType], false,
                () -> groupType = (groupType + 1) % TYPE_NAMES.length);
        button(g, mx, my, left + 70, top + 162, 98, 20, "Back", false, () -> open(Page.GROUPS));
        button(g, mx, my, left + 172, top + 162, 98, 20, "Create", true, () -> {
            String name = groupName.getValue().trim();
            if (name.isEmpty()) return;
            Group.Type type = groupType == 1 ? Group.Type.OPEN : groupType == 2 ? Group.Type.ISOLATED : Group.Type.NORMAL;
            String secret = password.getValue().isEmpty() ? null : password.getValue();
            ClientServerNetManager.sendToServer(new CreateGroupPacket(name, secret, type));
            open(Page.GROUPS);
        });
    }

    private void askPassword(GuiGraphics g, int mx, int my) {
        note(g, "Password for " + (joining == null ? "group" : joining.getName()), 90);
        button(g, mx, my, left + 70, top + 140, 98, 20, "Back", false, () -> open(Page.GROUPS));
        button(g, mx, my, left + 172, top + 140, 98, 20, "Join", true, () -> {
            if (joining != null) {
                ClientServerNetManager.sendToServer(new JoinGroupPacket(joining.getId(), password.getValue()));
            }
            open(Page.GROUPS);
        });
    }

    // ---------------------------------------------------------------- talking list

    private void overlay(GuiGraphics g, int mx, int my) {
        boolean on = Settings.flag("overlay.on", true);
        boolean self = Settings.flag("overlay.self", true);
        button(g, mx, my, left + 12, top + 44, 156, 17, "Talking list: " + (on ? "ON" : "OFF"), on,
                () -> Settings.set("overlay.on", !on));
        button(g, mx, my, left + 172, top + 44, 156, 17, "Show myself: " + (self ? "ON" : "OFF"), self,
                () -> Settings.set("overlay.self", !self));
        button(g, mx, my, left + 12, top + 64, 76, 17, "Smaller", false,
                () -> Settings.set("overlay.scale", Math.max(0.5, Overlay.scale() - 0.25)));
        button(g, mx, my, left + 92, top + 64, 76, 17, "Bigger", false,
                () -> Settings.set("overlay.scale", Math.min(2.0, Overlay.scale() + 0.25)));
        button(g, mx, my, left + 172, top + 64, 156, 17, "Move it (" + Math.round(Overlay.scale() * 100) + "%)", false,
                () -> minecraft.setScreen(new MoveScreen()));

        button(g, mx, my, left + 12, top + 86, 316, 15, "Sky Overlay: " + (SkyFx.on() ? "ON" : "OFF"), SkyFx.on(),
                () -> Settings.set("sky.on", !SkyFx.on()));
        for (int i = 0; i < SkyFx.NAMES.length; i++) {
            int index = i;
            button(g, mx, my, left + 12 + i % 3 * 106, top + 105 + i / 3 * 18, 102, 15, SkyFx.NAMES[i],
                    SkyFx.on() && SkyFx.pick() == i, () -> {
                        Settings.set("sky.pick", index);
                        Settings.set("sky.on", true);
                    });
        }
        button(g, mx, my, left + 12, top + 182, 156, 18, "Inventory trail...", Trail.on(), () -> open(Page.TRAIL));
        button(g, mx, my, left + 172, top + 182, 156, 18, "Block outline...", BlockLook.on(), () -> open(Page.BLOCK));
    }

    private void nextSky() {
        // goes through every sky, then off
        if (!SkyFx.on()) {
            Settings.set("sky.on", true);
            Settings.set("sky.pick", 0);
        } else if (SkyFx.pick() == SkyFx.NAMES.length - 1) {
            Settings.set("sky.on", false);
        } else {
            Settings.set("sky.pick", SkyFx.pick() + 1);
        }
    }

    private static String skyName() {
        return SkyFx.on() ? SkyFx.NAMES[SkyFx.pick()] : "Off";
    }

    // ---------------------------------------------------------------- Minecraft block outline

    private void blockSlider(GuiGraphics g, int y, String name, String key, double value, double min, double max,
            String shownValue) {
        slider(g, left + 12, top + y, 316, (value - min) / (max - min), name + " " + shownValue, look.accent(),
                v -> Settings.data.setProperty(key, String.valueOf(Math.round((min + v * (max - min)) * 20) / 20.0)));
    }

    private void blockPage(GuiGraphics g, int mx, int my) {
        onOff(g, mx, my, left + 12, top + 44, "Block outline", "block.on", BlockLook.on());
        button(g, mx, my, left + 172, top + 44, 156, 17, "Style: " + BlockLook.STYLES[BlockLook.style()], false,
                () -> Settings.set("block.style", (BlockLook.style() + 1) % BlockLook.STYLES.length));
        button(g, mx, my, left + 12, top + 64, 156, 17, "Color: " + BlockLook.colorName(), false,
                () -> Settings.set("block.color", (BlockLook.colorPick() + 1) % (Overlay.COLOR_NAMES.length + 1)));
        button(g, mx, my, left + 172, top + 64, 156, 17, "Mix outline color", false, () -> {
            Settings.set("block.color", Overlay.CUSTOM + 1);
            mixing = "block.custom";
            open(Page.COLOR);
        });
        onOff(g, mx, my, left + 12, top + 84, "Glow", "block.glow", Settings.flag("block.glow", true));
        onOff(g, mx, my, left + 172, top + 84, "Pulse", "block.pulse", Settings.flag("block.pulse", false));
        onOff(g, mx, my, left + 12, top + 104, "Fill the block", "block.filled", Settings.flag("block.filled", false));
        button(g, mx, my, left + 172, top + 104, 156, 17, "Rainbow", BlockLook.colorPick() == Overlay.RAINBOW + 1,
                () -> Settings.set("block.color", Overlay.RAINBOW + 1));
        blockSlider(g, 128, "Thickness", "block.thick", BlockLook.thickness(), 1, 10,
                String.valueOf(BlockLook.thickness()));
        blockSlider(g, 145, "Fill strength", "block.fill", BlockLook.fill(), 0.05, 0.8,
                Math.round(BlockLook.fill() * 100) + "%");
        blockSlider(g, 162, "Pulse and rainbow speed", "block.speed", BlockLook.speed(), 0.25, 4,
                BlockLook.speed() + "x");
        button(g, mx, my, left + 120, top + 182, 100, 18, "Back", true, () -> open(Page.OVERLAY));
    }

    private void onOff(GuiGraphics g, int mx, int my, int x, int y, String name, String key, boolean now) {
        button(g, mx, my, x, y, 156, 17, name + ": " + (now ? "ON" : "OFF"), now, () -> Settings.set(key, !now));
    }

    private void trailSlider(GuiGraphics g, int y, String name, String key, double value, double min, double max,
            String shownValue) {
        slider(g, left + 12, top + y, 190, (value - min) / (max - min), name + " " + shownValue, look.accent(),
                v -> Settings.data.setProperty(key, String.valueOf(Math.round((min + v * (max - min)) * 20) / 20.0)));
    }

    private void trail(GuiGraphics g, int mx, int my) {
        onOff(g, mx, my, left + 12, top + 44, "Inventory trail", "trail.on", Trail.on());
        button(g, mx, my, left + 172, top + 44, 156, 17, "Style: " + Trail.STYLES[Trail.style()], false,
                () -> Settings.set("trail.style", (Trail.style() + 1) % Trail.STYLES.length));
        button(g, mx, my, left + 12, top + 64, 156, 17, "Color: " + Overlay.COLOR_NAMES[Trail.colorIndex()], false,
                () -> Settings.set("trail.color", (Trail.colorIndex() + 1) % Overlay.COLOR_NAMES.length));
        button(g, mx, my, left + 172, top + 64, 156, 17, "Mix trail color", false, () -> {
            Settings.set("trail.color", Overlay.CUSTOM);
            mixing = "trail.custom";
            open(Page.COLOR);
        });
        onOff(g, mx, my, left + 12, top + 84, "Glow", "trail.glow", Settings.flag("trail.glow", true));
        onOff(g, mx, my, left + 172, top + 84, "Shrink", "trail.shrink", Settings.flag("trail.shrink", true));
        trailSlider(g, 106, "Size", "trail.size", Trail.size(), 1, 10, String.valueOf(Trail.size()));
        trailSlider(g, 123, "Length", "trail.length", Trail.length(), 0.1, 1.5, Trail.length() + "s");
        trailSlider(g, 140, "Strength", "trail.opacity", Trail.opacity(), 0.1, 1, Math.round(Trail.opacity() * 100) + "%");
        trailSlider(g, 157, "Spacing", "trail.gap", Trail.gap(), 1, 14, String.valueOf(Trail.gap()));
        onOff(g, mx, my, left + 12, top + 176, "Fade out", "trail.fade", Settings.flag("trail.fade", true));
        button(g, mx, my, left + 172, top + 176, 156, 17, "Back", true, () -> open(Page.OVERLAY));

        // preview: follows your mouse inside the box, draws a figure eight otherwise
        int x = left + 208;
        int y = top + 106;
        block(g, x, y, 120, 65, 8, 0x60000000);
        info(x, y, 120, 65, "Preview: move your mouse in here");
        long now = System.nanoTime();
        double t = (now % 6_283_000_000L) / 1e9 * 3;
        boolean inside = over(mx, my, x + 6, y + 6, 108, 53);
        float px = inside ? mx : (float) (x + 60 + Math.sin(t) * 45);
        float py = inside ? my : (float) (y + 32 + Math.sin(t * 2) * 20);
        preview.addFirst(new Trail.Point(px, py, now));
        Trail.trim(preview, now);
        Trail.paint(g, new ArrayList<>(preview), now);
        g.fill((int) px - 3, (int) py, (int) px + 4, (int) py + 1, 0xFFFFFFFF);
        g.fill((int) px, (int) py - 3, (int) px + 1, (int) py + 4, 0xFFFFFFFF);
    }

    // ---------------------------------------------------------------- hover names

    private void info(int x, int y, int w, int h, String name) {
        spots.add(new Spot(x, y, w, h, null, null, name));
    }

    private static String explain(String name) {
        String key = name.contains(":") ? name.substring(0, name.indexOf(':')).trim() : name.trim();
        return switch (key) {
            case "Top" -> "Top: color at the top of the menu";
            case "Bottom" -> "Bottom: color at the bottom of the menu";
            case "Buttons" -> "Buttons: color of the boxes";
            case "Highlight" -> "Highlight: color of picked boxes and sliders";
            case "Text" -> "Text: color of writing on boxes";
            case "Title" -> "Title: color of headings";
            case "Block outline" -> "Block outline: edges of the menu and boxes";
            case "Mute", "Unmute" -> "Turn your microphone on or off";
            case "Deafen", "Undeafen" -> "Turn all voice chat sound on or off";
            case "Original" -> "Open the normal Simple Voice Chat menu";
            case "*" -> "Favorite: keeps this player at the top";
            case "Customise" -> "Customise My Theme";
            case "My settings" -> "Themed Settings: the settings page uses your theme";
            case "Fast mode" -> "Fast mode: fewer effects for more FPS";
            default -> name;
        };
    }

    /** Lights up the block under the mouse and says what it is. */
    private void hoverName(GuiGraphics g, int mx, int my) {
        for (int i = spots.size() - 1; i >= 0; i--) {
            Spot s = spots.get(i);
            if (!over(mx, my, s.x(), s.y(), s.w(), s.h())) continue;
            int round = look.liquid() ? Math.min(s.w(), s.h()) / 2 : 7;
            Draw.ring(g, s.x() - 2, s.y() - 2, s.w() + 4, s.h() + 4, round + 2, 1.5f, 0xFFFFFFFF);
            String text = explain(s.name());
            int w = font.width(text) + 12;
            int x = Math.max(2, Math.min(width - w - 2, mx + 10));
            int y = my + 26 > height ? my - 20 : my + 12;
            g.nextStratum();
            Draw.box(g, x, y, w, 16, 6, 0xF0101014);
            g.drawString(font, text, x + 6, y + 4, 0xFFFFFFFF, false);
            return;
        }
    }

    private void rgb(GuiGraphics g, int x, int y, int w, int color, String key) {
        String[] names = {"Red", "Green", "Blue"};
        int[] fills = {0xFFB83030, 0xFF2E8B3A, 0xFF2F56C0};
        for (int i = 0; i < 3; i++) {
            int shift = 16 - i * 8;
            int value = color >> shift & 255;
            slider(g, x, y + i * 20, w, value / 255.0, names[i] + " " + value, fills[i],
                    v -> Settings.data.setProperty(key,
                            String.valueOf(color & ~(255 << shift) | (int) Math.round(v * 255) << shift)));
        }
    }

    private void customColor(GuiGraphics g, int mx, int my) {
        boolean forTrail = mixing.startsWith("trail");
        int color = forTrail ? Trail.custom() : BlockLook.custom();
        note(g, forTrail ? "Your inventory trail color" : "Your block outline color", 52);
        Draw.box(g, left + 140, top + 68, 60, 30, 10, 0xFF000000 | color);
        rgb(g, left + 70, top + 108, 200, color, mixing);
        button(g, mx, my, left + 120, top + 178, 100, 20, "Done", true,
                () -> open(forTrail ? Page.TRAIL : Page.BLOCK));
    }

    // ---------------------------------------------------------------- presets

    private void presets(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < Presets.NAMES.length; i++) {
            int index = i;
            int y = top + 54 + i * 30;
            block(g, left + 10, y - 3, W - 20, 26, 8, 0x40000000);
            info(left + 10, y - 3, W - 20, 26, Presets.NAMES[i] + " preset");
            g.drawString(font, Presets.NAMES[i], left + 20, y + 6, look.text(), true);
            button(g, mx, my, left + 110, y, 104, 20, "Save current", false, () -> Presets.save(index));
            button(g, mx, my, left + 220, y, 104, 20, Presets.exists(i) ? "Use" : "Empty", false,
                    () -> Presets.load(index));
        }
        double all = VoicechatClient.CLIENT_CONFIG.voiceChatVolume.get();
        note(g, "Everyone's volume", 152);
        slider(g, left + 60, top + 168, 220, all / 3.0, Math.round(all * 100) + "%", look.accent(),
                v -> VoicechatClient.CLIENT_CONFIG.voiceChatVolume.set(Math.round(v * 60) / 20.0).save());
    }

    // ---------------------------------------------------------------- themes

    private void themes(GuiGraphics g, int mx, int my, Theme current) {
        Theme[] all = Theme.values();
        int pages = (all.length + 14) / 15;
        if (themePage < 0) themePage = current.ordinal() / 15;
        themePage = Math.floorMod(themePage, pages);
        for (int i = themePage * 15; i < all.length && i < themePage * 15 + 15; i++) {
            Theme theme = all[i];
            Theme.Palette p = theme.palette();
            int x = left + 12 + i % 3 * 106;
            int y = top + 45 + i % 15 / 3 * 25;
            boolean on = theme == current;
            if (on || over(mx, my, x, y, 102, 21)) Draw.box(g, x - 2, y - 2, 106, 25, 10, on ? 0xFFFFFFFF : 0x80FFFFFF);
            Draw.box(g, x, y, 102, 21, 8, p.top() | 0xFF000000, p.bottom() | 0xFF000000);
            Draw.box(g, x + 6, y + 7, 7, 7, 3, p.accent());
            g.drawString(font, theme.label, x + 18, y + 7, p.title(), false);
            spots.add(new Spot(x, y, 102, 21, () -> {
                Settings.set("theme", theme.ordinal());
                // Normal goes straight back to the original Simple Voice Chat menu
                if (theme == Theme.NORMAL) TalentVoice.openOriginal();
            }, null, theme.label + " theme"));
        }
        button(g, mx, my, left + 12, top + 170, 30, 15, "<", false, () -> themePage--);
        g.drawCenteredString(font, "Page " + (themePage + 1) + " of " + pages, left + 100, top + 174, look.title());
        button(g, mx, my, left + 158, top + 170, 30, 15, ">", false, () -> themePage++);
        button(g, mx, my, left + 196, top + 170, 132, 15, "Sky: " + skyName(), SkyFx.on(), this::nextSky);
        button(g, mx, my, left + 12, top + 188, 104, 17, "Customise", false, () -> {
            Settings.set("theme", Theme.CUSTOM.ordinal());
            open(Page.EDITOR);
        });
        boolean themed = Settings.flag("themedSettings", true);
        button(g, mx, my, left + 118, top + 188, 104, 17, "My settings: " + (themed ? "ON" : "OFF"), themed,
                () -> Settings.set("themedSettings", !themed));
        boolean fast = Settings.fast();
        button(g, mx, my, left + 224, top + 188, 104, 17, "Fast mode: " + (fast ? "ON" : "OFF"), fast,
                () -> Settings.set("fast", !fast));
    }

    // ---------------------------------------------------------------- settings in your theme

    private void toggle(GuiGraphics g, int mx, int my, int slot, String name, boolean on, Runnable flip) {
        button(g, mx, my, left + 12 + slot % 2 * 160, top + 44 + slot / 2 * 20, 156, 17,
                name + ": " + (on ? "ON" : "OFF"), on, flip);
    }

    private void settings(GuiGraphics g, int mx, int my) {
        var config = VoicechatClient.CLIENT_CONFIG;
        boolean voice = config.microphoneActivationType.get() == MicrophoneActivationType.VOICE;
        button(g, mx, my, left + 12, top + 44, 156, 17, "Mic: " + (voice ? "Voice" : "Push to talk"), false,
                () -> config.microphoneActivationType
                        .set(voice ? MicrophoneActivationType.PTT : MicrophoneActivationType.VOICE).save());
        AudioType[] types = AudioType.values();
        AudioType audio = config.audioType.get();
        button(g, mx, my, left + 172, top + 44, 156, 17, "3D audio: " + audio.name().toLowerCase(Locale.ROOT), false,
                () -> config.audioType.set(types[(audio.ordinal() + 1) % types.length]).save());
        toggle(g, mx, my, 2, "Noise removal", config.denoiser.get(),
                () -> config.denoiser.set(!config.denoiser.get()).save());
        toggle(g, mx, my, 3, "Auto mic gain", config.agc.get(), () -> config.agc.set(!config.agc.get()).save());
        toggle(g, mx, my, 4, "Hide icons", config.hideIcons.get(),
                () -> config.hideIcons.set(!config.hideIcons.get()).save());
        toggle(g, mx, my, 5, "Screen icons", config.showHudIcons.get(),
                () -> config.showHudIcons.set(!config.showHudIcons.get()).save());
        toggle(g, mx, my, 6, "Name tag icons", config.showNametagIcons.get(),
                () -> config.showNametagIcons.set(!config.showNametagIcons.get()).save());
        toggle(g, mx, my, 7, "Group list", config.showGroupHud.get(),
                () -> config.showGroupHud.set(!config.showGroupHud.get()).save());
        toggle(g, mx, my, 8, "Mute on join", config.muteOnJoin.get(),
                () -> config.muteOnJoin.set(!config.muteOnJoin.get()).save());
        button(g, mx, my, left + 172, top + 124, 156, 17, "Mic and speaker...", false,
                () -> minecraft.setScreen(new VoiceChatSettingsScreen()));

        double all = config.voiceChatVolume.get();
        slider(g, left + 12, top + 148, 316, all / 3.0, "Voice volume " + Math.round(all * 100) + "%", look.accent(),
                v -> config.voiceChatVolume.set(Math.round(v * 60) / 20.0));
        double gain = config.microphoneGain.get();
        slider(g, left + 12, top + 167, 316, (gain + 40) / 64.0, "Mic boost " + Math.round(gain) + " dB", look.accent(),
                v -> config.microphoneGain.set((double) Math.round(v * 64 - 40)));
        double level = config.voiceActivationThreshold.get();
        slider(g, left + 12, top + 186, 316, (level + 127) / 127.0, "Voice mode sensitivity " + Math.round(level) + " dB",
                look.accent(), v -> config.voiceActivationThreshold.set((double) Math.round(v * 127 - 127)));
    }

    private void editor(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < Theme.PARTS.length; i++) {
            int index = i;
            int x = left + 12 + i % 3 * 106;
            int y = top + 44 + i / 3 * 20;
            button(g, mx, my, x, y, i == 6 ? 314 : 102, 18, "  " + Theme.PARTS[i], part == i, () -> part = index);
            Draw.box(g, x + 6, y + 5, 8, 8, 4, 0xFF000000 | Theme.custom(i));
        }
        int[] quick = {0xFFFFFF, 0x101014, 0xD83A3A, 0xF08C28, 0xF2D33C, 0x45B649, 0x14A89A, 0x2F8FE8,
                0x3B3FBF, 0x7A3FD1, 0xD13FB4, 0xF27A9E};
        for (int i = 0; i < quick.length; i++) {
            int color = quick[i];
            int x = left + 16 + i * 26;
            Draw.box(g, x, top + 107, 18, 18, 9, 0xFF000000 | color);
            spots.add(new Spot(x, top + 107, 18, 18, () -> Settings.set("custom." + part, color), null,
                    "Paint " + Theme.PARTS[part] + " this color"));
        }
        rgb(g, left + 16, top + 130, 180, Theme.custom(part), "custom." + part);
        Theme.Effect[] effects = Theme.Effect.values();
        int effect = Math.floorMod(Settings.whole("custom.effect", 1), effects.length);
        button(g, mx, my, left + 206, top + 128, 120, 17, "FX: " + effects[effect].label, false,
                () -> Settings.set("custom.effect", (effect + 1) % effects.length));
        double solid = Settings.number("custom.solid", 0.94);
        slider(g, left + 206, top + 148, 120, (solid - 0.4) / 0.6, "Solid " + Math.round(solid * 100) + "%",
                look.accent(), v -> Settings.data.setProperty("custom.solid", String.valueOf(0.4 + v * 0.6)));
        String[] sizes = {"Off", "Thin", "Thick"};
        int size = Theme.lineSize();
        button(g, mx, my, left + 206, top + 165, 120, 17, "Outlines: " + sizes[size], false,
                () -> Settings.set("custom.line", (size + 1) % sizes.length));
        button(g, mx, my, left + 206, top + 186, 120, 17, "Reset My Theme", false, () -> {
            // colors, effect, see-through and outlines all go back to how they started
            Settings.data.stringPropertyNames().stream().filter(key -> key.startsWith("custom."))
                    .forEach(Settings.data::remove);
            Settings.save();
        });
        button(g, mx, my, left + 12, top + 190, 130, 15, "Sky: " + skyName(), SkyFx.on(), this::nextSky);
        button(g, mx, my, left + 148, top + 190, 50, 15, "Done", true, () -> open(Page.THEMES));
    }

    // ---------------------------------------------------------------- bottom row and controls

    private void bottomBar(GuiGraphics g, int mx, int my) {
        ClientPlayerStateManager state = ClientManager.getPlayerStateManager();
        int y = top + H - 28;
        button(g, mx, my, left + 10, y, 77, 20, state.isMuted() ? "Unmute" : "Mute", state.isMuted(),
                () -> state.setMuted(!state.isMuted()));
        button(g, mx, my, left + 91, y, 77, 20, state.isDisabled() ? "Undeafen" : "Deafen", state.isDisabled(), () -> {
            if (state.canEnable()) state.setDisabled(!state.isDisabled());
        });
        button(g, mx, my, left + 172, y, 77, 20, "Settings", page == Page.SETTINGS, () -> {
            if (Settings.flag("themedSettings", true)) open(Page.SETTINGS);
            else minecraft.setScreen(new VoiceChatSettingsScreen());
        });
        button(g, mx, my, left + 253, y, 77, 20, "Original", false, TalentVoice::openOriginal);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        setFocused(null);
        int mx = (int) event.x();
        int my = (int) event.y();
        clickX = mx;
        clickY = my;
        clickTime = System.nanoTime();
        // newest first, so whatever is drawn on top wins
        for (int i = spots.size() - 1; i >= 0; i--) {
            Spot s = spots.get(i);
            if (s.click() == null && s.drag() == null || !over(mx, my, s.x(), s.y(), s.w(), s.h())) continue;
            if (s.drag() != null) {
                dragging = s.drag();
                dragging.accept(event.x());
            } else {
                s.click().run();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        dragging.accept(event.x());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging == null) return super.mouseReleased(event);
        dragging = null;
        VoicechatClient.PLAYER_VOLUME_CONFIG.save();
        VoicechatClient.CLIENT_CONFIG.voiceChatVolume.save(); // saves the whole voice chat config
        Settings.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // your voice chat key closes the menu, unless you are typing
        boolean typing = getFocused() instanceof EditBox;
        if (!typing && KeyEvents.KEY_VOICE_CHAT.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
