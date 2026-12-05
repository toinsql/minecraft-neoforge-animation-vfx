package dev.vfxlab.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

final class StormFocus {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final double[] ARRIVAL = {8.0, 10.2, 12.4};
    private static final int[] VEIN_COLOR = {0xffffff, 0xffca98, 0xccccff};
    private static final RenderType VEINS = material("storm_focus_veins");
    private static final RenderType EMBERS = material("storm_focus_embers");
    private static final RenderType CORE = material("storm_focus_core");
    private static final RenderType CORE_LIGHT = material("storm_focus_core_glow");

    private StormFocus() {}

    private static RenderType material(String name) {
        return RenderType.entityTranslucentEmissive(VfxLab.id("textures/fx/" + name + ".png"), false);
    }

    static void draw(PoseStack.Pose pose, MultiBufferSource.BufferSource buffers, Vec3 camera,
                     List<TempestVisuals.Frame> frames, boolean mask) {
        int limit = mask ? Math.min(3, frames.size()) : frames.size();
        var veins = mask ? EMBERS : VEINS;
        var core = mask ? CORE_LIGHT : CORE;
        var streams = new CopperMeshes.Painter(pose, buffers.getBuffer(veins), camera);
        for (int i = 0; i < limit; i++) {
            var frame = frames.get(i);
            if (frame.cue().phase() == ComboCue.Phase.FOCUS) streams(streams, frame, mask);
        }
        buffers.endBatch(veins);
        var crystals = new CopperMeshes.Painter(pose, buffers.getBuffer(core), camera);
        for (int i = 0; i < limit; i++) {
            var frame = frames.get(i);
            if (frame.cue().phase() == ComboCue.Phase.FOCUS) crystal(crystals, frame, mask);
        }
        buffers.endBatch(core);
    }

    private static void streams(CopperMeshes.Painter p, TempestVisuals.Frame frame, boolean mask) {
        double age = frame.age();
        Vec3 core = center(frame);
        double rotation = ((frame.cue().seed() >>> 16) & 255) * (Math.TAU / 256);
        int steps = frame.detail() ? 12 : 8;
        for (int i = 0; i < ARRIVAL.length; i++) {
            double start = i * 1.15;
            if (age <= start || age >= ARRIVAL[i] + 1.4) continue;
            double travel = ramp(age, start, ARRIVAL[i]);
            double head = Math.pow(travel, 1.31);
            double tail = Math.max(0, head - (0.60 - 0.21 * head));
            if (travel == 1) tail += (1 - tail) * ramp(age, ARRIVAL[i], ARRIVAL[i] + 1.4);
            double bearing = rotation + i * Math.TAU / ARRIVAL.length;
            Vec3 prev = point(core, bearing, i, tail);
            Vec3 prevEdge = across(p.camera(), prev, point(core, bearing, i, tail + 0.014), tail, tail, head);
            for (int j = 1; j <= steps; j++) {
                double u = tail + (head - tail) * j / steps;
                Vec3 next = point(core, bearing, i, u);
                Vec3 edge = across(p.camera(), next, point(core, bearing, i, u + 0.014), u, tail, head);
                int tint = VEIN_COLOR[i];
                float opacity = mask ? 0.36F : 0.96F;
                double priorU = tail + (head - tail) * (j - 1) / steps;
                p.vertex(prev.subtract(prevEdge), priorU, 0, tint, opacity);
                p.vertex(prev.add(prevEdge), priorU, 1, tint, opacity);
                p.vertex(next.add(edge), u, 1, tint, opacity);
                p.vertex(next.subtract(edge), u, 0, tint, opacity);
                prev = next;
                prevEdge = edge;
            }
        }
    }

    private static Vec3 point(Vec3 core, double bearing, int lane, double u) {
        double reach = (4.45 + 0.42 * lane) * Math.pow(Math.max(0.0, 1 - u), 0.94);
        double angle = bearing + u * (1.76 + lane * 0.16);
        double y = (-1.95 + lane * 0.51) * (1 - u) + Math.sin(u * Math.PI) * (0.95 + lane * 0.35);
        return core.add(Math.cos(angle) * reach, y, Math.sin(angle) * reach);
    }

    private static Vec3 across(Vec3 camera, Vec3 point, Vec3 next, double u, double tail, double head) {
        double taper = Math.min(ramp(u, tail, tail + 0.11), 1 - ramp(u, head - 0.065, head));
        Vec3 tangent = next.subtract(point).normalize();
        Vec3 normal = tangent.cross(camera.subtract(point).normalize()).normalize();
        if (normal.lengthSqr() < 1e-6) normal = tangent.cross(UP).normalize();
        return normal.scale((0.57 - u * 0.24) * (0.14 + 0.86 * taper));
    }

    private static void crystal(CopperMeshes.Painter p, TempestVisuals.Frame frame, boolean mask) {
        double age = frame.age();
        Vec3 center = center(frame);
        Vec3 flatLook = p.camera().subtract(center).multiply(1, 0, 1).normalize();
        Vec3 side = flatLook.lengthSqr() > 0 ? UP.cross(flatLook) : UP.cross(frame.cue().forward()).normalize();
        int stage = age >= 12.4 ? 2 : age >= 8 ? 1 : 0;
        double hold = ramp(age, 0, 8);
        double lock = ramp(age, 12.4, 13.8);
        double radius = (0.63 + 0.64 * hold) * (1 - 0.37 * lock)
                + 0.20 * (1 - ramp(age, ARRIVAL[0], ARRIVAL[0] + 1.15)) * hold;
        double roll = -0.24 + 0.43 * Math.sin(age * 0.21);
        Vec3 right = side.scale(Math.cos(roll)).add(UP.scale(Math.sin(roll))).scale(radius);
        Vec3 up = UP.scale(Math.cos(roll)).subtract(side.scale(Math.sin(roll))).scale(radius);
        double u0 = (stage * 32 + 0.5) / 96;
        double u1 = (stage * 32 + 31.5) / 96;
        float opacity = mask ? (float)(0.34 + 0.23 * lock) : 0.98F;
        p.vertex(center.subtract(right).subtract(up), u0, 1, 0xffffff, opacity);
        p.vertex(center.subtract(right).add(up), u0, 0, 0xffffff, opacity);
        p.vertex(center.add(right).add(up), u1, 0, 0xffffff, opacity);
        p.vertex(center.add(right).subtract(up), u1, 1, 0xffffff, opacity);
    }

    private static Vec3 center(TempestVisuals.Frame frame) {
        return frame.cue().contact().add(0, 2.05 + 0.60 * ramp(frame.age(), 2, 13.8), 0);
    }

    private static double ramp(double age, double start, double end) {
        return Math.clamp((age - start) / (end - start), 0, 1);
    }
}
