package com.talent.svc;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Your own outline on the Minecraft block you are looking at (same reach as the normal one). */
final class BlockLook {
    static final String[] STYLES = {"Full", "Corners", "Top only"};

    static boolean on() {
        return Settings.flag("block.on", true);
    }

    static int style() {
        return Math.floorMod(Settings.whole("block.style", 0), STYLES.length);
    }

    /** 0 = follow the theme, after that the colour list. */
    static int colorPick() {
        return Math.floorMod(Settings.whole("block.color", 0), Overlay.COLOR_NAMES.length + 1);
    }

    static String colorName() {
        return colorPick() == 0 ? "Theme outline" : Overlay.COLOR_NAMES[colorPick() - 1];
    }

    static int custom() {
        return Settings.whole("block.custom", 0x00E5FF) & 0xFFFFFF;
    }

    static double thickness() {
        return Settings.number("block.thick", 3);
    }

    static double fill() {
        return Settings.number("block.fill", 0.2);
    }

    static double speed() {
        return Settings.number("block.speed", 1);
    }

    private static int color() {
        int pick = colorPick();
        if (pick == 0) {
            Theme.Palette p = Theme.current().palette();
            return 0xFF000000 | (p.blockLine() != 0 ? p.blockLine() : p.accent());
        }
        if (pick - 1 == Overlay.CUSTOM) return 0xFF000000 | custom();
        if (pick - 1 == Overlay.RAINBOW) {
            float hue = (float) (System.currentTimeMillis() * speed() / 4000.0 % 1);
            return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.7f, 1f);
        }
        return Overlay.colorOf(pick - 1);
    }

    static void draw() {
        Minecraft mc = Minecraft.getInstance();
        if (!on() || mc.level == null || mc.options.hideGui) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
        if (shape.isEmpty()) return;

        float pulse = Settings.flag("block.pulse", false)
                ? 0.55f + 0.45f * (float) Math.sin(System.currentTimeMillis() * speed() / 250.0) : 1;
        int color = color();
        float width = (float) thickness();
        AABB box = shape.bounds().move(pos).inflate(0.003);

        try (var collecting = mc.levelRenderer.collectPerFrameGizmos()) {
            if (Settings.flag("block.filled", false)) {
                Gizmos.cuboid(box, GizmoStyle.fill(Draw.alpha(color, (float) fill() * pulse)));
            }
            if (style() == 0) { // follows the real shape, so stairs and fences look right
                shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> edge(
                        new Vec3(x1 + pos.getX(), y1 + pos.getY(), z1 + pos.getZ()),
                        new Vec3(x2 + pos.getX(), y2 + pos.getY(), z2 + pos.getZ()), color, pulse, width));
            } else if (style() == 1) {
                Vec3[] ends = {new Vec3(box.minX, box.minY, box.minZ), new Vec3(box.maxX, box.maxY, box.maxZ)};
                for (Vec3 x : ends) {
                    for (Vec3 y : ends) {
                        for (Vec3 z : ends) {
                            Vec3 corner = new Vec3(x.x, y.y, z.z);
                            double dx = x.x == box.minX ? box.getXsize() / 4 : -box.getXsize() / 4;
                            double dy = y.y == box.minY ? box.getYsize() / 4 : -box.getYsize() / 4;
                            double dz = z.z == box.minZ ? box.getZsize() / 4 : -box.getZsize() / 4;
                            edge(corner, corner.add(dx, 0, 0), color, pulse, width);
                            edge(corner, corner.add(0, dy, 0), color, pulse, width);
                            edge(corner, corner.add(0, 0, dz), color, pulse, width);
                        }
                    }
                }
            } else {
                Vec3 a = new Vec3(box.minX, box.maxY, box.minZ);
                Vec3 b = new Vec3(box.maxX, box.maxY, box.minZ);
                Vec3 c = new Vec3(box.maxX, box.maxY, box.maxZ);
                Vec3 d = new Vec3(box.minX, box.maxY, box.maxZ);
                edge(a, b, color, pulse, width);
                edge(b, c, color, pulse, width);
                edge(c, d, color, pulse, width);
                edge(d, a, color, pulse, width);
            }
        }
    }

    private static void edge(Vec3 from, Vec3 to, int color, float strength, float width) {
        if (Settings.flag("block.glow", true) && !Settings.fast()) {
            Gizmos.line(from, to, Draw.alpha(color, 0.25f * strength), width * 3);
        }
        Gizmos.line(from, to, Draw.alpha(color, strength), width);
    }
}
