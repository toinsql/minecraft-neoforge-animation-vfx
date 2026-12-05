package dev.vfxlab.client;

import dev.vfxlab.VfxLab;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

final class StormShell {
    static final RenderType PAINT = RenderType.entityTranslucentEmissive(VfxLab.id("textures/fx/storm_shell.png"), false);
    static final RenderType GLOW = RenderType.entityTranslucentEmissive(VfxLab.id("textures/fx/storm_shell_glow.png"), false);

    private StormShell() {}

    static void draw(CopperMeshes.Painter painter, Vec3 origin, Vec3 crown, double radius, double age,
                     long seed, boolean near, boolean mask) {
        int count = near ? 9 : 7;
        double rotation = (seed & 255) * Math.TAU / 256.0 + age * 0.031;
        for (int i = 0; i < count; i++) {
            if (mask && i % 2 != 0) continue;
            double delay = (double) i / count * 4.8;
            double reach = ease((age - 3 - delay) / 13);
            double peel = ease((age - 32 - delay) / 16);
            if (reach <= 0 || peel >= 1) continue;
            double end = reach * (1 - 0.85 * peel);
            double bearing = rotation + i * Math.TAU / count + peel * 0.38;
            int tint = mask ? 0xffffff : switch (i % 3) {
                case 0 -> 0xb0ffe9;
                case 1 -> 0xdac1ff;
                default -> 0xc9d8ff;
            };
            float opacity = (float) ((mask ? 0.60 : 0.88) * Math.min(1, reach * 2.4) * (1 - peel));
            for (int step = 0; step < 8; step++) {
                double low = step / 8.0;
                if (low >= end) break;
                double high = Math.min(end, (step + 1) / 8.0);
                Edge a = edge(origin, crown, radius, bearing, low, peel);
                Edge b = edge(origin, crown, radius, bearing, high, peel);
                float lowAlpha = opacity * edgeAlpha(end - low, peel);
                float highAlpha = opacity * edgeAlpha(end - high, peel);
                painter.vertex(a.left, 0, low, tint, lowAlpha);
                painter.vertex(a.right, 1, low, tint, lowAlpha);
                painter.vertex(b.right, 1, high, tint, highAlpha);
                painter.vertex(b.left, 0, high, tint, highAlpha);
            }
        }
    }

    private static float edgeAlpha(double fromTip, double peel) {
        return (float) Math.clamp(fromTip * 7.0 + (1.0 - peel) * 0.42, 0, 1);
    }

    private static Edge edge(Vec3 origin, Vec3 crown, double radius, double bearing, double v, double peel) {
        double bend = bearing + (1 - v) * 0.67 + Math.sin(v * Math.PI) * 0.20;
        double spread = radius * (0.07 + 0.83 * Math.sin(v * Math.PI * 0.5));
        double width = radius * (0.095 + 0.22 * Math.sin(v * Math.PI)) * (1 - 0.58 * peel);
        Vec3 lift = crown.lerp(origin.add(0, 0.22 + peel * 2.8, 0), Math.pow(v, 1.68));
        Vec3 axis = new Vec3(Math.cos(bend), 0, Math.sin(bend));
        Vec3 side = new Vec3(-axis.z, 0.13 + v * 0.17, axis.x).scale(width);
        Vec3 point = lift.add(axis.scale(spread));
        return new Edge(point.subtract(side), point.add(side));
    }

    private static double ease(double value) {
        double t = Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private record Edge(Vec3 left, Vec3 right) {}
}
