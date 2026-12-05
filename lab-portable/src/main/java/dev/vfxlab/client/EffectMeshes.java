package dev.vfxlab.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.vfxlab.EffectTimeline;
import dev.vfxlab.VfxLab;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

final class EffectMeshes {
    private static final RenderType MATERIAL = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/light.png"));
    private static final int QUARTZ = 0x8deed8;
    private static final int GOLD = 0xffdf9e;
    private static final int CORE = 0xeafef4;

    private EffectMeshes() {}

    static void render(PoseStack stack, Vec3 camera, List<WorldEffects.Active> visible, double time) {
        if (visible.isEmpty()) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var painter = new Painter(stack.last(), buffers.getBuffer(MATERIAL), camera);
        for (WorldEffects.Active effect : visible) {
            double age = time - effect.cue.startTick();
            if (age < 0 || age >= effect.cue.effect().end || !effect.playing) continue;
            switch (effect.cue.effect()) {
                case PULSE -> pulse(painter, effect, age, time);
                case FIELD -> field(painter, effect, age);
                case ECLIPSE -> { }
            }
        }
        buffers.endBatch(MATERIAL);
        var sparks = new CopperMeshes.Painter(stack.last(), buffers.getBuffer(CopperMeshes.SPARK), camera);
        for (WorldEffects.Active effect : visible) {
            double age = time - effect.cue.startTick();
            if (age < 0 || age >= effect.cue.effect().end || !effect.playing) continue;
            switch (effect.cue.effect()) {
                case PULSE -> pulseSparks(sparks, effect, age);
                case FIELD -> fieldSparks(sparks, effect, age);
                case ECLIPSE -> { }
            }
        }
        buffers.endBatch(CopperMeshes.SPARK);
    }

    private static void pulse(Painter p, WorldEffects.Active effect, double age, double time) {
        WorldEffects.HandSample previous = null;
        for (WorldEffects.HandSample sample : effect.trail) {
            if (previous != null && previous.near().distanceToSqr(sample.near()) < 2.25) {
                float a = (float) Math.clamp((9.0 - (time - previous.tick())) / 9.0, 0.0, 1.0);
                float b = (float) Math.clamp((9.0 - (time - sample.tick())) / 9.0, 0.0, 1.0);
                p.quad(previous.near(), previous.far(), sample.far(), sample.near(), QUARTZ, a * 0.65F, b * 0.65F);
                p.quad(previous.near().lerp(previous.far(), 0.78), previous.far(), sample.far(),
                        sample.near().lerp(sample.far(), 0.78), CORE, a * 0.9F, b * 0.9F);
            }
            previous = sample;
        }
        if (age < EffectTimeline.PULSE.impact) return;
        double progress = EffectTimeline.progress(age, EffectTimeline.PULSE.impact, EffectTimeline.PULSE.end);
        double radius = 0.18 + 2.12 * easeOut(progress);
        Vec3 center = effect.cue.target().add(0, 0.055, 0);
        ring(p, center, radius, 0.10 * (1 - progress), QUARTZ, alpha(1 - progress), 32);
        ring(p, center.add(0, 0.055, 0), radius * 0.76, 0.035, CORE, alpha(0.68 * (1 - progress)), 24);
    }

    private static void pulseSparks(CopperMeshes.Painter p, WorldEffects.Active effect, double age) {
        if (age < EffectTimeline.PULSE.impact) {
            Vec3 point = effect.trail.isEmpty() ? effect.cue.origin() : effect.trail.getLast().far();
            if (point.distanceToSqr(p.camera()) > 0.7) {
                double power = EffectTimeline.progress(age, 0, 8);
                spark(p, point, 0.045 + 0.19 * power, age * 0.36, 2, QUARTZ, (float) (0.3 + 0.5 * power));
            }
            return;
        }
        double progress = EffectTimeline.progress(age, EffectTimeline.PULSE.impact, EffectTimeline.PULSE.end);
        shards(p, effect, progress, 8, 0.62);
    }

    private static void fieldSparks(CopperMeshes.Painter p, WorldEffects.Active effect, double age) {
        EffectTimeline phase = EffectTimeline.FIELD;
        Vec3 center = effect.cue.target().add(0, 0.06, 0);
        Vec3 origin = effect.cue.origin();
        if (age < phase.impact) {
            if (age < phase.launch) {
                double t = EffectTimeline.progress(age, 0, phase.launch);
                Vec3 point = origin.lerp(center.add(0, 0.55, 0), 0.10 + 0.05 * t);
                if (point.distanceToSqr(p.camera()) > 0.7) {
                    spark(p, point, 0.12 + 0.19 * t, age * 0.31, 2, GOLD, 0.80F);
                }
                return;
            }
            double flight = EffectTimeline.progress(age, phase.launch, phase.impact);
            Vec3 projectile = arch(origin, center.add(0, 0.15, 0), flight);
            for (int i = 5; i > 0; i--) {
                double previous = Math.max(0, flight - i * 0.055);
                spark(p, arch(origin, center.add(0, 0.15, 0), previous), 0.22 - i * 0.022,
                        age * 0.28 + i * 0.5, 2, QUARTZ, alpha(0.51 - 0.068 * i));
            }
            spark(p, projectile, 0.29, age * 0.28, 2, GOLD, 0.94F);
            spark(p, projectile, 0.12, -age * 0.46, 2, CORE, 1.0F);
            return;
        }
        double trail = EffectTimeline.progress(age, phase.impact, phase.impact + 19);
        if (trail < 1) shards(p, effect, trail, effect.shards.length, 1.25);
    }

    private static void field(Painter p, WorldEffects.Active effect, double age) {
        EffectTimeline phase = EffectTimeline.FIELD;
        if (age < phase.impact) return;
        Vec3 center = effect.cue.target().add(0, 0.06, 0);
        double sweep = EffectTimeline.progress(age, phase.impact, phase.impact + 11);
        double decay = EffectTimeline.progress(age, phase.decay, phase.end);
        double radius = 0.2 + 2.65 * easeOut(sweep);
        double height = 1.7 * easeOut(sweep);
        float opacity = alpha((1.0 - decay) * (1.0 - 0.14 * Math.cos(age * 0.48)));
        ring(p, center, radius, 0.085, GOLD, 0.86F * opacity, 40);
        dome(p, center, radius, height, age, opacity);
        double trail = EffectTimeline.progress(age, phase.impact, phase.impact + 19);
        if (trail < 1) {
            ring(p, center.add(0, 0.019, 0), radius * (1.0 + 0.4 * trail), 0.035,
                    CORE, alpha(0.56 * (1 - trail)), 32);
        }
    }

    private static void dome(Painter p, Vec3 center, double radius, double height, double age, float opacity) {
        for (int band = 0; band < 4; band++) {
            double angle = (band + 0.85) * Math.PI / 10;
            ring(p, center.add(0, height * Math.sin(angle), 0), radius * Math.cos(angle),
                    0.045 - 0.005 * band, QUARTZ, opacity * (0.56F - 0.07F * band), 32);
        }
        for (int rib = 0; rib < 8; rib++) {
            double azimuth = rib * Math.TAU / 8 + age * 0.009;
            for (int i = 0; i < 7; i++) {
                double t0 = i * Math.PI / 14, t1 = (i + 1) * Math.PI / 14;
                p.quad(shell(center, radius, height, azimuth, t0), shell(center, radius, height, azimuth + 0.014, t0),
                        shell(center, radius, height, azimuth + 0.014, t1), shell(center, radius, height, azimuth, t1),
                        QUARTZ, 0.29F * opacity, 0.29F * opacity);
            }
        }
    }

    private static Vec3 shell(Vec3 center, double radius, double height, double azimuth, double rise) {
        return point(center.add(0, height * Math.sin(rise), 0), radius * Math.cos(rise), azimuth);
    }

    private static Vec3 arch(Vec3 start, Vec3 end, double progress) {
        return start.lerp(end, progress).add(0, 1.25 * Math.sin(progress * Math.PI), 0);
    }

    private static void shards(CopperMeshes.Painter p, WorldEffects.Active effect, double t, int count, double scale) {
        Vec3 center = effect.cue.target();
        for (int i = 0; i < count; i++) {
            Vec3 speed = effect.shards[i];
            Vec3 chunk = center.add(speed.x * t * scale, 0.08 + speed.y * 1.9 * t * (1 - t), speed.z * t * scale);
            spark(p, chunk, (0.10 + 0.019 * (i % 3)) * (1 - 0.64 * t), i + t * 10.0,
                    i % 2, i % 3 == 0 ? GOLD : QUARTZ, alpha(1 - t));
        }
    }

    private static void ring(Painter p, Vec3 center, double radius, double width, int color, float alpha, int segments) {
        if (alpha <= 0 || width <= 0) return;
        double inner = Math.max(0, radius - width);
        double step = Math.TAU / segments;
        for (int i = 0; i < segments; i++) {
            double a = i * step, b = (i + 1) * step;
            p.quad(point(center, inner, a), point(center, radius, a), point(center, radius, b),
                    point(center, inner, b), color, alpha, alpha);
        }
    }

    private static void spark(CopperMeshes.Painter p, Vec3 center, double radius, double rotation,
                              int sprite, int color, float opacity) {
        Vec3 forward = p.camera().subtract(center).multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(forward.z, 0, -forward.x);
        double s = radius * Math.sin(rotation), c = radius * Math.cos(rotation);
        Vec3 right = side.scale(c).add(0, s, 0);
        Vec3 up = side.scale(-s).add(0, c, 0);
        p.spark(center, right, up, sprite, color, opacity);
    }

    private static Vec3 point(Vec3 center, double radius, double angle) {
        return center.add(radius * Math.cos(angle), 0, radius * Math.sin(angle));
    }

    private static double easeOut(double t) {
        return 1 - (1 - t) * (1 - t);
    }

    private static float alpha(double value) {
        return (float) Math.clamp(value, 0, 1);
    }

    private record Painter(PoseStack.Pose pose, VertexConsumer vertices, Vec3 camera) {
        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float fromAlpha, float toAlpha) {
            vertex(a, 0, 0, color, fromAlpha);
            vertex(b, 0, 1, color, fromAlpha);
            vertex(c, 1, 1, color, toAlpha);
            vertex(d, 1, 0, color, toAlpha);
        }

        void vertex(Vec3 world, float u, float v, int color, float alpha) {
            vertices.addVertex(pose, (float)(world.x - camera.x), (float)(world.y - camera.y), (float)(world.z - camera.z))
                    .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (alpha * 255))
                    .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, 0, 1, 0);
        }
    }
}
