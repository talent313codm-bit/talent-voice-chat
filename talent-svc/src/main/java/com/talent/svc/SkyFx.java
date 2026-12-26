package com.talent.svc;

import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sky Overlay: recolours the real Minecraft sky and draws extra things in it. Only you can see it. */
public final class SkyFx {
    static final String[] NAMES = {"Match theme", "Midnight", "Milky Way", "Galaxy", "Aurora", "Sunset",
            "Sun Bloom", "Sakura", "Blood Moon", "Ocean", "Retro", "Matrix"};

    private enum Deco { NONE, BAND, SPIRAL, AURORA, SUN, BLOOM, PETALS, MOON, BUBBLES, GRID, RAIN }

    private record Sky(int top, int horizon, Deco deco) {}

    static boolean on() {
        return Settings.flag("sky.on", true);
    }

    static int pick() {
        return Math.floorMod(Settings.whole("sky.pick", 0), NAMES.length);
    }

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return on() && mc.level != null && mc.level.dimension() == Level.OVERWORLD;
    }

    public static int skyColor() {
        return 0xFF000000 | sky().top();
    }

    public static int horizonColor() {
        return 0xFF000000 | sky().horizon();
    }

    private static Sky preset(int i) {
        return switch (i) {
            case 1 -> new Sky(0x050A2A, 0x1C2A66, Deco.NONE);
            case 2 -> new Sky(0x04040F, 0x1A1638, Deco.BAND);
            case 3 -> new Sky(0x12042A, 0x3A1466, Deco.SPIRAL);
            case 4 -> new Sky(0x03121E, 0x0E4A44, Deco.AURORA);
            case 5 -> new Sky(0x3A2466, 0xF0703C, Deco.SUN);
            case 6 -> new Sky(0x6A4010, 0xF2B022, Deco.BLOOM);
            case 7 -> new Sky(0x7A3A66, 0xF2A0C0, Deco.PETALS);
            case 8 -> new Sky(0x140204, 0x5A0C10, Deco.MOON);
            case 9 -> new Sky(0x04324E, 0x1C8CAA, Deco.BUBBLES);
            case 10 -> new Sky(0x180838, 0xC0287C, Deco.GRID);
            default -> new Sky(0x010802, 0x06300E, Deco.RAIN);
        };
    }

    private static Sky sky() {
        int i = pick();
        if (i > 0) return preset(i);
        Theme theme = Theme.current();
        return switch (theme) {
            case MIDNIGHT, TOKYO -> preset(1);
            case MILKY_WAY -> preset(2);
            case GALAXY -> preset(3);
            case AURORA -> preset(4);
            case SUNSET, LAVA -> preset(5);
            case SUN_BLOOM, GOLD -> preset(6);
            case SAKURA, ROSE_GOLD, CANDY -> preset(7);
            case BLOOD_MOON, HALLOWEEN -> preset(8);
            case OCEAN, ICE, EMERALD -> preset(9);
            case SYNTHWAVE, NEON -> preset(10);
            case MATRIX, CYBERPUNK -> preset(11);
            default -> {
                Theme.Palette p = theme.palette();
                yield new Sky(p.top() & 0xFFFFFF, Draw.mix(p.bottom(), p.accent(), 0.4f) & 0xFFFFFF, Deco.NONE);
            }
        };
    }

    // ---------------------------------------------------------------- things drawn in the sky

    private static Vec3 eye;
    private static double far;

    private static float rnd(int seed) {
        double v = Math.sin(seed * 12.9898) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    /** A spot in the sky: around = which way (radians), up = how high (radians). */
    private static Vec3 at(double around, double up) {
        return eye.add(Math.cos(up) * Math.cos(around) * far, Math.sin(up) * far, Math.cos(up) * Math.sin(around) * far);
    }

    private static void point(double around, double up, int color, float alpha, float size) {
        Gizmos.point(at(around, up), Draw.alpha(color, alpha), size);
    }

    private static void line(double a1, double u1, double a2, double u2, int color, float alpha, float width) {
        Gizmos.line(at(a1, u1), at(a2, u2), Draw.alpha(color, alpha), width);
    }

    static void draw() {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.player == null) return;
        eye = mc.player.getEyePosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        far = mc.options.getEffectiveRenderDistance() * 16 * 1.5 + 32;
        double time = (System.currentTimeMillis() % 3_600_000L) / 1000.0;
        Deco deco = sky().deco();
        int skip = Settings.fast() ? 3 : 1; // draw a third as much in fast mode
        try (var collecting = mc.levelRenderer.collectPerFrameGizmos()) {
            for (int i = 0; i < 200; i += skip) { // twinkling stars for every sky
                float glow = 0.3f + 0.6f * (float) Math.abs(Math.sin(time * (0.3 + rnd(i)) + i));
                point(rnd(i + 1) * 6.283, 0.12 + rnd(i + 400) * 1.4, 0xFFFFFF, glow, 1.5f + rnd(i + 9) * 2);
            }
            switch (deco) {
                case BAND -> {
                    for (int i = 0; i < 700; i += skip) {
                        double along = rnd(i + 700) * 3.1416;
                        double off = (rnd(i + 1500) - 0.5) * 0.35 * rnd(i + 3);
                        // an arch from one side of the sky to the other
                        double up = Math.asin(Math.min(1, Math.sin(along) * 0.92)) + off;
                        double around = along < 1.5708 ? 0.5 + off : 3.64 + off;
                        point(around, Math.max(0.06, up), i % 3 == 0 ? 0x9FB4FF : 0xF0E0FF, 0.55f, 2 + rnd(i) * 2);
                    }
                }
                case SPIRAL -> {
                    for (int i = 0; i < 600; i += skip) {
                        float reach = rnd(i + 30);
                        double angle = i % 3 * 2.094 + reach * 5 + time * 0.05 + rnd(i + 80) * 0.5;
                        point(1.0 + Math.cos(angle) * reach * 1.1, 0.9 + Math.sin(angle) * reach * 0.55,
                                Draw.mix(0xFFFFD0FF, 0xFF6A7CFF, reach), 0.7f, reach < 0.2f ? 5 : 2.5f);
                    }
                }
                case AURORA -> {
                    int[] colors = {0x2BFFA0, 0x32C8FF, 0x9B6BFF};
                    for (int band = 0; band < 3; band++) {
                        for (int i = 0; i < 90; i += skip) {
                            double around = i / 90.0 * 6.283;
                            double up = 0.35 + band * 0.16 + Math.sin(around * 3 + time * 0.5 + band * 2) * 0.09;
                            line(around, up, around, up + 0.14 + Math.sin(around * 7 - time) * 0.05,
                                    colors[band], 0.3f, 7);
                        }
                    }
                }
                case SUN -> {
                    for (int ring = 0; ring < 7; ring++) {
                        for (int i = 0; i < 40; i += skip) {
                            double angle = i / 40.0 * 6.283;
                            double size = 0.03 + ring * 0.025;
                            point(Math.PI + Math.cos(angle) * size, 0.22 + Math.sin(angle) * size,
                                    ring < 3 ? 0xFFE08A : 0xFF7A3D, 0.8f - ring * 0.09f, 8);
                        }
                    }
                }
                case BLOOM -> {
                    for (int f = 0; f < 14; f++) {
                        double around = rnd(f + 5) * 6.283;
                        double up = 0.25 + rnd(f + 65) * 0.9;
                        for (int petal = 0; petal < 8; petal++) {
                            double angle = petal * 0.785 + time * 0.2 + f;
                            line(around, up, around + Math.cos(angle) * 0.045, up + Math.sin(angle) * 0.045,
                                    0xFFD83A, 0.75f, 5);
                        }
                        point(around, up, 0x8A4B12, 1, 8);
                    }
                }
                case PETALS, BUBBLES -> {
                    for (int i = 0; i < 130; i += skip) {
                        double move = (rnd(i + 11) + time * (0.008 + rnd(i + 4) * 0.02)) % 1;
                        double up = deco == Deco.PETALS ? 1.2 - move * 1.15 : 0.05 + move * 1.15;
                        point(rnd(i + 21) * 6.283 + Math.sin(time * 0.6 + i) * 0.04, up,
                                deco == Deco.PETALS ? 0xFFB0D0 : 0xAEF0FF, 0.75f, 3 + rnd(i + 6) * 5);
                    }
                }
                case MOON -> {
                    for (int ring = 0; ring < 8; ring++) {
                        for (int i = 0; i < 36; i += skip) {
                            double angle = i / 36.0 * 6.283;
                            double size = 0.02 + ring * 0.018;
                            point(0.8 + Math.cos(angle) * size, 0.75 + Math.sin(angle) * size, 0xFF2A2A,
                                    ring < 5 ? 0.9f : 0.3f, 8);
                        }
                    }
                }
                case GRID -> {
                    for (int i = 0; i < 36; i++) {
                        double around = i / 36.0 * 6.283;
                        line(around, 0.04, around, 0.45, 0x4DF3FF, 0.45f, 2);
                    }
                    for (int row = 0; row < 6; row++) {
                        double up = 0.04 + ((row + time * 0.25) % 6) * 0.07;
                        for (int i = 0; i < 36; i++) {
                            line(i / 36.0 * 6.283, up, (i + 1) / 36.0 * 6.283, up, 0xFF3CAC, 0.55f, 2);
                        }
                    }
                }
                case RAIN -> {
                    for (int i = 0; i < 90; i += skip) {
                        double around = rnd(i) * 6.283;
                        double up = 1.2 - (rnd(i + 60) + time * (0.04 + rnd(i + 7) * 0.08)) % 1 * 1.15;
                        line(around, up, around, up + 0.09, 0x40FF70, 0.6f, 3);
                    }
                }
                default -> {
                }
            }
        }
    }
}
