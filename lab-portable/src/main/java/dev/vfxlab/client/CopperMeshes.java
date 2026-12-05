package dev.vfxlab.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

final class CopperMeshes {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final RenderType RIBBON = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/copper_ribbon.png"), false);
    static final RenderType SPARK = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/combat_particles.png"), false);
    private static final int SEGMENTS = 24;
    private static final int MASK_LIMIT = 4;
    private static final int CORE = 0xebffff;
    private static final int ICE = 0x72f0ff;
    private static final int MINT = 0x2bf9cc;
    private static final int ORANGE = 0xf87938;
    private static final int GOLD = 0xffd891;
    private static final int LILAC = 0xd9bbff;

    private CopperMeshes() {}

    static void draw(RenderLevelStageEvent event, Vec3 camera, List<Frame> frames) {
        var main = Minecraft.getInstance().getMainRenderTarget();
        var particles = event.getLevelRenderer().getParticlesTarget();
        var output = particles == null ? main : particles;
        PoseStack.Pose pose = event.getPoseStack().last();
        output.bindWrite(false);
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var ribbons = new Painter(pose, buffers.getBuffer(RIBBON), camera);
        for (Frame frame : frames) ribbon(ribbons, frame, false);
        buffers.endBatch(RIBBON);
        var sparks = new Painter(pose, buffers.getBuffer(SPARK), camera);
        for (Frame frame : frames) contact(sparks, frame);
        buffers.endBatch(SPARK);
        try {
            if (EclipseBloom.prepare(main, frames.size())) {
                var mask = new Painter(pose, buffers.getBuffer(RIBBON), camera);
                for (int i = Math.max(0, frames.size() - MASK_LIMIT); i < frames.size(); i++) {
                    ribbon(mask, frames.get(i), true);
                }
                buffers.endBatch(RIBBON);
            }
        } finally {
            output.bindWrite(true);
        }
    }

    private static void ribbon(Painter painter, Frame frame, boolean mask) {
        ComboCue cue = frame.cue();
        boolean reverse = cue.phase() == ComboCue.Phase.RETURN;
        Vec3 axis = cue.forward().multiply(1, 0, 1).normalize();
        Vec3 side = UP.cross(axis).scale(cue.lateralSign());
        Vec3 origin = cue.origin().add(axis.scale(0.44));
        double age = frame.age();
        double fade = frame.storm() ? StormCutTiming.opacity(age, frame.duration())
                : Math.pow(1 - age / frame.duration(), 1.26);
        double front = frame.storm() ? StormCutTiming.head(age) : Math.min(1, 0.42 + age * 0.21);
        double tail = frame.storm() ? StormCutTiming.tail(age, frame.duration()) : 0;
        double radius = (reverse ? 3.42 : 3.05) + 0.046 * age;
        int saturated = reverse ? MINT : ICE;
        if (!mask) {
            if (!frame.storm()) band(painter, origin.add(0, -0.10, 0), axis, side, reverse, 0, front,
                    radius + 0.075, 0.53, 0.26 * fade, saturated);
            band(painter, origin, axis, side, reverse, tail, front,
                    radius, frame.storm() ? 0.24 : 0.315, (frame.storm() ? 0.57 : 0.8) * fade, saturated);
            if (age >= 2) {
                band(painter, origin.add(0, reverse ? -0.28 : -0.19, 0), axis, side, reverse, tail,
                        Math.max(0, front - 0.12), radius + 0.25, frame.storm() ? 0.09 : 0.16,
                        (frame.storm() ? 0.36 : 0.64) * fade, frame.storm() ? 0xa17aff : ORANGE);
            }
        }
        band(painter, origin, axis, side, reverse, tail, front, radius - 0.06, mask ? 0.13 : 0.10,
                (mask ? 0.65 : 1) * fade, mask ? saturated : CORE);
    }

    private static void band(Painter painter, Vec3 origin, Vec3 axis, Vec3 side, boolean reverse,
                             double tail, double front, double radius, double width, double alpha, int color) {
        if (tail >= front) return;
        for (int i = 0; i < SEGMENTS; i++) {
            double a = Math.max(tail, i / (double) SEGMENTS);
            double b = Math.min(front, (i + 1.0) / SEGMENTS);
            if (a >= front) return;
            if (b <= a) continue;
            double firstWidth = width * taper(a);
            double nextWidth = width * taper(b);
            double firstEdge = tail == 0 ? Math.min(1, (front - a) * 15) : StormCutTiming.edge(a, tail, front);
            double nextEdge = tail == 0 ? Math.min(1, (front - b) * 15) : StormCutTiming.edge(b, tail, front);
            float firstAlpha = (float) (alpha * firstEdge * taper(a));
            float nextAlpha = (float) (alpha * nextEdge * taper(b));
            Vec3 p = curve(origin, axis, side, reverse, radius, a, -firstWidth);
            Vec3 q = curve(origin, axis, side, reverse, radius, a, firstWidth);
            Vec3 r = curve(origin, axis, side, reverse, radius, b, nextWidth);
            Vec3 s = curve(origin, axis, side, reverse, radius, b, -nextWidth);
            painter.vertex(p, a, 0, color, firstAlpha);
            painter.vertex(q, a, 1, color, firstAlpha);
            painter.vertex(r, b, 1, color, nextAlpha);
            painter.vertex(s, b, 0, color, nextAlpha);
        }
    }

    private static double taper(double fraction) {
        return 0.22 + 0.78 * Math.pow(Math.sin(fraction * Math.PI), 0.58);
    }

    private static Vec3 curve(Vec3 origin, Vec3 axis, Vec3 side, boolean reverse, double radius,
                              double fraction, double across) {
        double angle = (fraction - 0.5) * (reverse ? -2.62 : 2.58);
        double stepped = Math.floor(fraction * 24) * (1.0 / 24);
        double facet = Math.sin(stepped * Math.PI * 14) * 0.047;
        double height = reverse ? 0.52 + 1.27 * Math.sin(angle) : -0.05 - 0.59 * Math.sin(angle);
        return origin.add(axis.scale((radius + across * 0.58) * Math.cos(angle)))
                .add(side.scale((radius + across * 0.58) * Math.sin(angle)))
                .add(0, height + across + facet, 0);
    }

    private static void contact(Painter painter, Frame frame) {
        ComboCue cue = frame.cue();
        if (!cue.hit()) return;
        Vec3 center = cue.contact().add(0, 0.13, 0).subtract(cue.forward().scale(0.09));
        Vec3 side = UP.cross(cue.forward()).normalize();
        double age = frame.age();
        double fade = 1 - age / frame.duration();
        if (age < 6) {
            double radius = (0.15 + age * 0.084) * ImpactProfile.scale(age);
            float alpha = (float) (1 - age / 6);
            painter.spark(center, side.scale(radius * 1.48), UP.scale(radius * 1.38), 2,
                    frame.storm() ? LILAC : GOLD, alpha);
        }
        if (!frame.detail()) return;
        int count = Minecraft.getInstance().options.particles().get()
                == net.minecraft.client.ParticleStatus.MINIMAL ? 5 : 16;
        for (int i = 0; i < count; i++) {
            long bits = cue.seed() ^ ((i + 1) * 0x9e3779b97f4a7c15L);
            double a = ((bits >>> 24) & 1023) * Math.TAU / 1024;
            double speed = 0.11 + ((bits >>> 10) & 63) * 0.003;
            Vec3 p = center.add(side.scale(Math.cos(a) * speed * age))
                    .add(cue.forward().scale(Math.sin(a) * speed * age * 0.66))
                    .add(0, age * (0.09 + ((bits >>> 40) & 15) * 0.014) - 0.024 * age * age, 0);
            double size = (0.04 + ((bits >>> 51) & 7) * 0.012) * (0.65 + fade * 0.55);
            double twist = a + age * (0.17 + i % 4 * 0.06) * (i % 2 == 0 ? 1 : -1);
            Vec3 across = side.scale(Math.cos(twist)).add(UP.scale(Math.sin(twist))).scale(size * 1.28);
            Vec3 along = UP.scale(Math.cos(twist)).subtract(side.scale(Math.sin(twist))).scale(size * 1.65);
            int color = frame.storm() ? (i % 3 == 0 ? CORE : LILAC)
                    : i % 3 == 0 ? CORE : i % 2 == 0 ? GOLD : ORANGE;
            painter.spark(p, across, along, i % 2, color, (float) fade);
        }
    }

    record Frame(ComboCue cue, double age, int duration, boolean detail, boolean storm) {}

    record Painter(PoseStack.Pose pose, VertexConsumer vertices, Vec3 camera) {
        void spark(Vec3 center, Vec3 right, Vec3 up, int sprite, int color, float alpha) {
            double u0 = (sprite * 16 + 0.5) / 48;
            double u1 = (sprite * 16 + 15.5) / 48;
            vertex(center.subtract(right).add(up), u0, 0.5 / 16, color, alpha);
            vertex(center.add(right).add(up), u1, 0.5 / 16, color, alpha);
            vertex(center.add(right).subtract(up), u1, 15.5 / 16, color, alpha);
            vertex(center.subtract(right).subtract(up), u0, 15.5 / 16, color, alpha);
        }

        void diamond(Vec3 center, Vec3 right, Vec3 up, int color, float alpha) {
            vertex(center.subtract(right), 0, 0.5, color, alpha);
            vertex(center.add(up), 0.5, 0, color, alpha);
            vertex(center.add(right), 1, 0.5, color, alpha);
            vertex(center.subtract(up), 0.5, 1, color, alpha);
        }

        void vertex(Vec3 point, double u, double v, int color, float opacity) {
            Vec3 p = point.subtract(camera);
            int alpha = Math.clamp(Math.round(255 * opacity), 0, 255);
            vertices.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                    .setColor(color | alpha << 24).setUv((float) u, (float) v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, 0, 1, 0);
        }
    }
}
