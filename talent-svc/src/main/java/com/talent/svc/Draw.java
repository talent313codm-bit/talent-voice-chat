package com.talent.svc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Smooth rounded boxes and the moving backgrounds. */
final class Draw {
    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int from = a >>> shift & 255;
            int to = b >>> shift & 255;
            out |= Math.round(from + (to - from) * t) << shift;
        }
        return out;
    }

    static int alpha(int color, float amount) {
        int a = (int) (Math.max(0, Math.min(1, amount)) * 255);
        return a << 24 | color & 0xFFFFFF;
    }

    static void box(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        box(g, x, y, w, h, radius, color, color);
    }

    /** A rounded box fading from top to bottom, drawn in real screen pixels so the corners stay smooth. */
    static void box(GuiGraphics g, int x, int y, int w, int h, int radius, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        float s = Math.max(1, (float) Minecraft.getInstance().getWindow().getGuiScale());
        int pw = Math.round(w * s);
        int ph = Math.round(h * s);
        int r = Math.max(0, Math.min(Math.round(radius * s), Math.min(pw, ph) / 2));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1 / s, 1 / s);
        if (ph > 2 * r) {
            g.fillGradient(0, r, pw, ph - r, mix(top, bottom, (float) r / ph), mix(top, bottom, (float) (ph - r) / ph));
        }
        for (int row = 0; row < r; ) {
            float exact = (float) inset(r, row, ph);
            int whole = (int) Math.ceil(exact);
            int shade = Math.round((whole - exact) * 3); // a few levels of softness are plenty
            int end = row + 1;
            while (top == bottom && end < r) {
                float other = (float) inset(r, end, ph);
                if ((int) Math.ceil(other) != whole || Math.round((whole - other) * 3) != shade) break;
                end++;
            }
            float edge = shade / 3f;
            corner(g, row, end, whole, pw, edge, mix(top, bottom, (float) row / ph));
            corner(g, ph - end, ph - row, whole, pw, edge, mix(top, bottom, (float) (ph - 1 - row) / ph));
            row = end;
        }
        g.pose().popMatrix();
    }

    private static double inset(int r, int row, int height) {
        int d = Math.min(row, height - 1 - row);
        if (d >= r) return 0;
        double dy = r - d - 0.5;
        return r - Math.sqrt(Math.max(0, (double) r * r - dy * dy));
    }

    /** A rounded outline; the middle is left empty. */
    static void ring(GuiGraphics g, int x, int y, int w, int h, int radius, float thick, int color) {
        if (w <= 0 || h <= 0 || color >>> 24 == 0) return;
        float s = Math.max(1, (float) Minecraft.getInstance().getWindow().getGuiScale());
        int pw = Math.round(w * s);
        int ph = Math.round(h * s);
        int r = Math.max(0, Math.min(Math.round(radius * s), Math.min(pw, ph) / 2));
        int t = Math.max(1, Math.round(thick * s));
        int ends = Math.min(Math.max(r, t), ph / 2);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1 / s, 1 / s);
        g.fill(0, ends, t, ph - ends, color);
        g.fill(pw - t, ends, pw, ph - ends, color);
        for (int i = 0; i < ends * 2; i++) {
            int row = i < ends ? i : ph - 1 - (i - ends);
            double exact = inset(r, row, ph);
            int outer = (int) Math.ceil(exact);
            if (row < t || row >= ph - t) {
                corner(g, row, row + 1, outer, pw, (float) (outer - exact), color);
                continue;
            }
            int inner = t + (int) Math.ceil(inset(Math.max(0, r - t), row - t, ph - 2 * t));
            inner = Math.max(inner, outer + 1);
            g.fill(outer, row, inner, row + 1, color);
            g.fill(pw - inner, row, pw - outer, row + 1, color);
        }
        g.pose().popMatrix();
    }

    private static void corner(GuiGraphics g, int from, int to, int inset, int width, float edge, int color) {
        g.fill(inset, from, width - inset, to, color);
        if (inset > 0 && edge > 0) {
            int soft = alpha(color, (color >>> 24) / 255f * edge);
            g.fill(inset - 1, from, inset, to, soft);
            g.fill(width - inset, from, width - inset + 1, to, soft);
        }
    }

    // the same "random" number every time for the same seed, so things don't jump around
    private static float rnd(int seed) {
        double v = Math.sin(seed * 12.9898) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static void dot(GuiGraphics g, float x, float y, float size, int color) {
        int d = Math.max(1, Math.round(size));
        int px = Math.round(x);
        int py = Math.round(y);
        if (d <= 2) {
            g.fill(px, py, px + d, py + d, color);
            return;
        }
        g.fill(px + 1, py, px + d - 1, py + d, color);
        g.fill(px, py + 1, px + 1, py + d - 1, color);
        g.fill(px + d - 1, py + 1, px + d, py + d - 1, color);
    }

    // a soft blob drawn in 3 pixel strips: it is so faint that the steps don't show
    private static void blob(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int y = -r; y < r; y += 3) {
            double middle = y + 1.5;
            int half = (int) Math.sqrt(Math.max(0, r * r - middle * middle));
            g.fill(cx - half, cy + y, cx + half, cy + Math.min(r, y + 3), color);
        }
    }

    static void effect(GuiGraphics g, Theme.Effect effect, int x, int y, int w, int h) {
        float time = (System.currentTimeMillis() % 3_600_000L) / 1000f;
        int left = x + 6;
        int top = y + 6;
        int wide = w - 16;
        int tall = h - 16;
        switch (effect) {
            case STARS, MILKY_WAY -> {
                if (effect == Theme.Effect.MILKY_WAY) {
                    for (int i = 0; i < 110; i++) { // the bright band across the sky
                        float along = rnd(i + 500);
                        float off = (rnd(i + 900) - 0.5f) * tall * 0.3f;
                        float px = left + along * wide;
                        float py = Math.max(top, Math.min(top + tall, top + (1 - along) * tall + off));
                        dot(g, px, py, 1 + rnd(i) * 1.4f, alpha(i % 3 == 0 ? 0x9FB4FF : 0xE8D8FF, 0.28f));
                    }
                }
                for (int i = 0; i < 45; i++) {
                    float glow = 0.25f + 0.55f * (float) Math.abs(Math.sin(time * (0.4f + rnd(i)) + i));
                    dot(g, left + rnd(i + 1) * wide, top + rnd(i + 77) * tall, rnd(i + 33) > 0.85f ? 2 : 1,
                            alpha(0xFFFFFF, glow));
                }
            }
            case GALAXY -> {
                float cx = x + w / 2f;
                float cy = y + h / 2f;
                for (int i = 0; i < 150; i++) {
                    float far = rnd(i + 3);
                    double angle = i % 3 * 2.094 + far * 4.5 + time * 0.12 + rnd(i + 8) * 0.5;
                    float px = cx + (float) Math.cos(angle) * far * wide * 0.48f;
                    float py = cy + (float) Math.sin(angle) * far * tall * 0.48f;
                    dot(g, px, py, far < 0.2f ? 2 : 1, alpha(mix(0xFFFFD0FF, 0xFF6A7CFF, far), 0.55f));
                }
            }
            case SUN -> {
                int cx = x + w / 2;
                int cy = y + h - 60;
                for (int i = 4; i >= 1; i--) {
                    int r = 20 + i * 9;
                    box(g, cx - r, cy - r, r * 2, r * 2, r, alpha(0xFFB347, 0.07f));
                }
                box(g, cx - 22, cy - 22, 44, 44, 22, alpha(0xFFD27A, 0.55f), alpha(0xFF6A3D, 0.55f));
            }
            case BLOOM -> {
                for (int i = 0; i < 9; i++) {
                    float px = left + 8 + rnd(i + 2) * (wide - 16);
                    float py = top + 8 + rnd(i + 41) * (tall - 16);
                    float size = 3 + rnd(i + 5) * 2;
                    for (int petal = 0; petal < 6; petal++) {
                        double angle = petal * Math.PI / 3 + time * 0.3 + i;
                        dot(g, px + (float) Math.cos(angle) * size, py + (float) Math.sin(angle) * size, size,
                                alpha(0xFFD83A, 0.35f));
                    }
                    dot(g, px, py, size, alpha(0x8A4B12, 0.8f));
                }
            }
            case SNOW, PETALS, BUBBLES -> {
                int color = effect == Theme.Effect.SNOW ? 0xFFFFFF : effect == Theme.Effect.PETALS ? 0xFF9CC4 : 0x9BEAFF;
                for (int i = 0; i < 38; i++) {
                    float move = (rnd(i + 11) + time * (0.03f + rnd(i + 4) * 0.05f)) % 1f;
                    if (effect == Theme.Effect.BUBBLES) move = 1 - move;
                    float sway = (float) Math.sin(time + i) * 4;
                    float px = Math.max(left, Math.min(left + wide, left + rnd(i + 21) * wide + sway));
                    dot(g, px, top + move * tall, 1.5f + rnd(i + 6) * 2, alpha(color, 0.5f));
                }
            }
            case FIREFLIES -> {
                for (int i = 0; i < 22; i++) {
                    float px = left + rnd(i + 14) * (wide - 16) + 8 + (float) Math.sin(time * 0.5 + i) * 7;
                    float py = top + rnd(i + 52) * (tall - 16) + 8 + (float) Math.cos(time * 0.4 + i * 2) * 7;
                    float glow = (float) Math.abs(Math.sin(time * 0.8 + i));
                    dot(g, px - 1, py - 1, 4, alpha(0xD8FF6A, glow * 0.2f));
                    dot(g, px, py, 2, alpha(0xF4FFB0, glow * 0.8f));
                }
            }
            case LIQUID -> {
                int[] colors = {0x2FD8FF, 0x7A5CFF, 0xFF5CC8, 0x35F0B0, 0x3D7BFF};
                for (int i = 0; i < colors.length; i++) { // slow drifting blobs of light
                    float speed = 0.16f + i * 0.035f;
                    int size = 34 + i * 5;
                    float cx = x + w / 2f + (float) Math.sin(time * speed + i * 1.7) * (w / 2f - size - 8);
                    float cy = y + h / 2f + (float) Math.cos(time * speed * 1.3 + i * 2.3) * (h / 2f - size - 8);
                    for (int layer = 0; layer < 3; layer++) {
                        int r = size - layer * 10;
                        blob(g, Math.round(cx), Math.round(cy), r, alpha(colors[i], 0.07f));
                    }
                }
                for (int px = 8; px < w - 8; px += 4) { // a wave rolling along the bottom
                    int height = 12 + (int) Math.round(Math.sin(px * 0.045 + time * 1.6) * 4
                            + Math.sin(px * 0.021 - time) * 3);
                    g.fill(x + px, y + h - 4 - height, x + px + 4, y + h - 4, 0x202FD8FF);
                }
            }
            case AURORA -> {
                int[] colors = {0x2BFFA0, 0x32C8FF, 0x9B6BFF};
                for (int band = 0; band < 3; band++) {
                    for (int px = 8; px < w - 8; px += 3) {
                        double wave = Math.sin(px * 0.025 + time * 0.5 + band * 2) * 14 + Math.sin(px * 0.06 - time * 0.8) * 5;
                        int py = y + 30 + band * 32 + (int) wave;
                        g.fillGradient(x + px, py, x + px + 3, py + 34, alpha(colors[band], 0.2f), alpha(colors[band], 0f));
                    }
                }
            }
            case RAIN -> {
                for (int column = 0; column < (w - 16) / 9; column++) {
                    float move = (rnd(column) + time * (0.12f + rnd(column + 60) * 0.25f)) % 1f;
                    for (int i = 0; i < 8; i++) {
                        float py = top + move * tall - i * 7;
                        if (py >= top) dot(g, left + column * 9, py, 2, alpha(0x40FF70, 0.45f - i * 0.05f));
                    }
                }
            }
            case EMBERS -> {
                for (int i = 0; i < 45; i++) {
                    float move = 1 - (rnd(i + 12) + time * (0.04f + rnd(i + 5) * 0.08f)) % 1f;
                    float px = left + rnd(i + 22) * wide + (float) Math.sin(time * 1.4f + i) * 5;
                    dot(g, Math.max(left, Math.min(left + wide, px)), top + move * tall, 1 + rnd(i + 7) * 2,
                            alpha(mix(0xFFFF3000, 0xFFFFC040, rnd(i)), 0.25f + move * 0.5f));
                }
            }
            case SYNTH -> {
                int horizon = y + h - 90;
                box(g, x + w / 2 - 30, horizon - 40, 60, 60, 30, alpha(0xFFD36A, 0.45f), alpha(0xFF2A8A, 0.45f));
                for (int i = 0; i < 8; i++) { // floor lines rolling towards you
                    float near = ((i + time * 0.6f) % 8) / 8f;
                    int py = horizon + (int) (near * near * 80);
                    g.fill(x + 8, py, x + w - 8, py + 1, alpha(0xFF3CAC, 0.15f + near * 0.4f));
                }
                for (int i = -6; i <= 6; i++) {
                    for (int step = 0; step < 40; step++) {
                        float down = step / 40f;
                        float px = x + w / 2f + i * (8 + down * 40);
                        if (px > x + 8 && px < x + w - 8) {
                            dot(g, px, horizon + down * 80, 1, alpha(0x4DF3FF, 0.1f + down * 0.35f));
                        }
                    }
                }
            }
            default -> {
            }
        }
    }
}
