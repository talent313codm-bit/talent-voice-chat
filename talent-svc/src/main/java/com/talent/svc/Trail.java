package com.talent.svc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** A trail that drags behind your crosshair when you look around. Looks only, it changes nothing in game. */
final class Trail {
    static final String[] STYLES = {"Line", "Dots", "Squares", "Sparkles", "Hearts", "Rings"};

    record Point(float x, float y, long time) {}

    // where you were looking a moment ago (yaw, pitch)
    private static final Deque<Point> looks = new ArrayDeque<>();

    static boolean on() {
        return Settings.flag("trail.on", false);
    }

    static int style() {
        return Math.floorMod(Settings.whole("trail.style", 0), STYLES.length);
    }

    static double size() {
        return Settings.number("trail.size", 3);
    }

    static double length() {
        return Settings.number("trail.length", 0.4);
    }

    static double opacity() {
        return Settings.number("trail.opacity", 0.8);
    }

    static double gap() {
        return Settings.number("trail.gap", 4);
    }

    static int colorIndex() {
        return Math.floorMod(Settings.whole("trail.color", Overlay.RAINBOW), Overlay.COLOR_NAMES.length);
    }

    static int custom() {
        return Settings.whole("trail.custom", 0xFF4FE0) & 0xFFFFFF;
    }

    static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!on() || mc.player == null || mc.screen != null || mc.options.hideGui
                || !mc.options.getCameraType().isFirstPerson()) {
            looks.clear();
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(true);
        float yaw = mc.player.getViewYRot(partial);
        float pitch = mc.player.getViewXRot(partial);
        long now = System.nanoTime();
        looks.addFirst(new Point(yaw, pitch, now));
        trim(looks, now);

        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        List<Point> screen = new ArrayList<>();
        for (Point look : looks) {
            double dx = Mth.clamp(Mth.wrapDegrees(look.x() - yaw), -60f, 60f);
            double dy = Mth.clamp(look.y() - pitch, -60f, 60f);
            screen.add(new Point((float) (g.guiWidth() / 2.0 + focal * Math.tan(Math.toRadians(dx))),
                    (float) (g.guiHeight() / 2.0 + focal * Math.tan(Math.toRadians(dy))), look.time()));
        }
        paint(g, screen, now);
    }

    static void trim(Deque<Point> points, long now) {
        while (!points.isEmpty() && (now - points.peekLast().time() > length() * 1e9 || points.size() > 400)) {
            points.removeLast();
        }
    }

    /** Places shapes evenly along the path, newest point first. */
    static void paint(GuiGraphics g, List<Point> points, long now) {
        double spacing = style() == 0 ? Math.max(0.5, size() * 0.3) : Math.max(1, gap());
        double travelled = 0;
        double next = spacing;
        int placed = 0;
        for (int i = 1; i < points.size() && placed < (Settings.fast() ? 60 : 130); i++) {
            Point a = points.get(i - 1);
            Point b = points.get(i);
            double step = Math.hypot(b.x() - a.x(), b.y() - a.y());
            while (step > 0 && next <= travelled + step && placed < (Settings.fast() ? 60 : 130)) {
                double t = (next - travelled) / step;
                double age = (now - (a.time() + (b.time() - a.time()) * t)) / (length() * 1e9);
                shape(g, (float) (a.x() + (b.x() - a.x()) * t), (float) (a.y() + (b.y() - a.y()) * t),
                        (float) Math.max(0, Math.min(1, 1 - age)), placed++);
                next += spacing;
            }
            travelled += step;
        }
    }

    // an almost-circle, 8 wide, from five rectangles
    private static void round(GuiGraphics g, int color) {
        g.fill(-3, -3, 3, 3, color);
        g.fill(-4, -2, -3, 2, color);
        g.fill(3, -2, 4, 2, color);
        g.fill(-2, -4, 2, -3, color);
        g.fill(-2, 3, 2, 4, color);
    }

    private static void shape(GuiGraphics g, float x, float y, float life, int number) {
        int index = colorIndex();
        int base = index == Overlay.CUSTOM ? custom() : Overlay.colorOf(index);
        if (index == Overlay.RAINBOW) {
            base = java.awt.Color.HSBtoRGB((number * 0.03f + (System.currentTimeMillis() % 3000L) / 3000f) % 1f, 0.7f, 1f);
        }
        float alpha = (float) opacity() * (Settings.flag("trail.fade", true) ? life : 1);
        float size = (float) size() * (Settings.flag("trail.shrink", true) ? 0.25f + 0.75f * life : 1);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 8, size / 8); // every shape is drawn 8 wide, then scaled
        if (Settings.flag("trail.glow", true) && !Settings.fast()) {
            g.pose().pushMatrix();
            g.pose().scale(2, 2);
            round(g, Draw.alpha(base, alpha * 0.18f));
            g.pose().popMatrix();
        }
        int color = Draw.alpha(base, alpha);
        switch (style()) {
            case 2 -> g.fill(-4, -4, 4, 4, color);
            case 3 -> {
                g.fill(-1, -6, 1, 6, color);
                g.fill(-6, -1, -1, 1, color);
                g.fill(1, -1, 6, 1, color);
            }
            case 4 -> {
                g.fill(-4, -4, -1, -2, color);
                g.fill(1, -4, 4, -2, color);
                g.fill(-5, -2, 5, 1, color);
                g.fill(-3, 1, 3, 3, color);
                g.fill(-1, 3, 1, 5, color);
            }
            case 5 -> {
                g.fill(-3, -5, 3, -3, color);
                g.fill(-3, 3, 3, 5, color);
                g.fill(-5, -3, -3, 3, color);
                g.fill(3, -3, 5, 3, color);
            }
            default -> round(g, color);
        }
        g.pose().popMatrix();
    }
}
