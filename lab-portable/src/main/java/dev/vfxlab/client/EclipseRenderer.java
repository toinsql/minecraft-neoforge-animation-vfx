package dev.vfxlab.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.vfxlab.EffectTimeline;
import dev.vfxlab.VfxLab;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

final class EclipseRenderer {
    private static final RenderType IRIS = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/eclipse_iris.png"), false);
    private static final RenderType VEIL = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/eclipse_veil.png"), false);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    static final int DETAIL_LIMIT = 4;
    private static final int MINT = 0x76fff0;
    private static final int VIOLET = 0x9a72ff;
    private static final int AMBER = 0xffbe73;
    private static final int ICE = 0xe7fff9;
    private static int visibleCount;

    private EclipseRenderer() {}

    static int visibleCount() {
        return visibleCount;
    }

    static void resetVisible() {
        visibleCount = 0;
    }

    static void render(RenderLevelStageEvent event, Vec3 camera, List<WorldEffects.Active> effects, double time) {
        List<Instance> visible = new ArrayList<>();
        for (WorldEffects.Active effect : effects) {
            double age = time - effect.cue.startTick();
            if (effect.cue.effect() != EffectTimeline.ECLIPSE || !effect.playing
                    || age < 0 || age >= EffectTimeline.ECLIPSE.end) continue;
            visible.add(new Instance(effect, age));
        }
        visibleCount = visible.size();
        if (visible.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        var main = client.getMainRenderTarget();
        var particles = event.getLevelRenderer().getParticlesTarget();
        var output = particles == null ? main : particles;
        var pose = event.getPoseStack().last();
        output.bindWrite(false);
        draw(pose, camera, visible, false);
        try {
            if (EclipseBloom.prepare(main, visible.size())) {
                draw(pose, camera, visible, true);
            }
        } finally {
            output.bindWrite(true);
        }
    }

    private static void draw(PoseStack.Pose pose, Vec3 camera, List<Instance> visible, boolean mask) {
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var iris = new Painter(pose, buffers.getBuffer(IRIS), camera);
        int firstDetailed = Math.max(0, visible.size() - DETAIL_LIMIT);
        for (int i = mask ? firstDetailed : 0; i < visible.size(); i++) {
            Instance instance = visible.get(i);
            iris(iris, instance.effect, instance.age, i >= firstDetailed, mask);
        }
        buffers.endBatch(IRIS);
        if (mask) return;
        var veil = new Painter(pose, buffers.getBuffer(VEIL), camera);
        for (int i = firstDetailed; i < visible.size(); i++) {
            Instance instance = visible.get(i);
            curtain(veil, instance.effect, instance.age);
        }
        buffers.endBatch(VEIL);
    }

    private static void iris(Painter painter, WorldEffects.Active effect, double age, boolean detail, boolean mask) {
        var phase = EffectTimeline.ECLIPSE;
        Vec3 origin = effect.cue.origin();
        Vec3 target = effect.cue.target();
        Vec3 axis = target.subtract(origin).multiply(1, 0, 1).normalize();
        if (axis.lengthSqr() < 0.001) axis = new Vec3(0, 0, 1);
        Vec3 right = UP.cross(axis);
        double spin = age * 0.034 + ((effect.cue.seed() >>> 1) % 1024) * Math.TAU / 1024;
        if (age < phase.impact) {
            double gather = EffectTimeline.progress(age, 0, phase.launch);
            double launch = EffectTimeline.progress(age, phase.launch, phase.impact);
            Vec3 focal = origin.add(axis.scale(1.2)).lerp(target.add(0, 4.6, 0), launch)
                    .add(0, 2.2 * Math.sin(Math.PI * launch), 0);
            if (focal.distanceToSqr(painter.camera) < 2.25) return;
            double radius = 0.18 + 0.67 * gather + 0.92 * launch;
            painter.disk(focal, right, UP, radius, spin * 2, ICE, (float)(0.35 + 0.52 * gather));
            if (detail && !mask) {
                for (int i = 0; i < 5; i++) {
                    double theta = spin + i * Math.TAU / 5;
                    Vec3 mote = focal.add(right.scale(1.4 * radius * Math.cos(theta)))
                            .add(UP.scale(1.4 * radius * Math.sin(theta)));
                    painter.disk(mote, right, UP, radius * 0.18, -spin, VIOLET, 0.65F);
                }
            }
            return;
        }
        double expanding = easeOut(EffectTimeline.progress(age, phase.impact, phase.impact + 24));
        double fade = 1 - EffectTimeline.progress(age, phase.decay, phase.end);
        double radius = 0.75 + 7.8 * expanding;
        Vec3 crown = target.add(0, 2.2 + 7.0 * expanding, 0);
        float opacity = (float)(fade * (0.85 + 0.15 * Math.cos(age * 0.13)));
        painter.disk(crown, right, UP, radius, spin, ICE, opacity);
        if (!detail) return;
        painter.disk(crown.add(axis.scale(0.55)), right, UP, radius * 0.81, -spin * 1.3, MINT, opacity * 0.75F);
        painter.disk(crown, right, UP.add(axis.scale(0.83)).normalize(),
                radius * 1.13, -spin * 0.62, VIOLET, opacity * 0.69F);
        double shock = EffectTimeline.progress(age, phase.impact, phase.impact + 31);
        if (shock < 1) {
            painter.disk(target.add(0, 0.06, 0), right, axis, 1.0 + 15.0 * easeOut(shock),
                    spin, AMBER, (float)(0.83 * (1 - shock)));
        }
        if (mask) return;
        for (int i = 0; i < effect.shards.length; i++) {
            Vec3 speed = effect.shards[i];
            double drift = age * 0.11 + i * Math.TAU / effect.shards.length;
            Vec3 shard = crown.add(Math.cos(drift) * radius * (0.45 + speed.y * 0.31),
                    Math.sin(drift * 1.2) * radius * 0.86, Math.sin(drift) * radius * 0.71);
            painter.disk(shard, right, UP, 0.28 + 0.17 * speed.y, drift, i % 3 == 0 ? AMBER : MINT, opacity);
        }
    }

    private static void curtain(Painter painter, WorldEffects.Active effect, double age) {
        var phase = EffectTimeline.ECLIPSE;
        if (age < phase.impact) return;
        double expansion = easeOut(EffectTimeline.progress(age, phase.impact, phase.impact + 26));
        double fade = 1 - EffectTimeline.progress(age, phase.decay, phase.end);
        Vec3 center = effect.cue.target();
        for (int arm = 0; arm < 3; arm++) {
            for (int segment = 0; segment < 36; segment++) {
                double a = segment / 36.0;
                double b = (segment + 1) / 36.0;
                Vec3 start = spiral(center, age, expansion, arm, a);
                Vec3 end = spiral(center, age, expansion, arm, b);
                Vec3 width = UP.scale(expansion * (0.52 + Math.sin(a * Math.PI) * 2.25));
                painter.quad(start, start.add(width), end.add(width), end,
                        (float)(a * 6), (float)(b * 6), arm == 1 ? VIOLET : MINT, (float)(0.73 * fade));
            }
        }
    }

    private static Vec3 spiral(Vec3 center, double age, double expansion, int arm, double t) {
        double theta = arm * Math.TAU / 3 + age * 0.039 + t * Math.TAU * 1.05;
        double radius = expansion * (13.0 - 8.0 * t);
        return center.add(radius * Math.cos(theta), 0.34 + expansion * t * 13.0, radius * Math.sin(theta));
    }

    private static double easeOut(double t) {
        return 1 - (1 - t) * (1 - t);
    }

    private record Instance(WorldEffects.Active effect, double age) {}

    private record Painter(PoseStack.Pose pose, VertexConsumer vertices, Vec3 camera) {
        void disk(Vec3 center, Vec3 right, Vec3 up, double radius, double spin, int color, float opacity) {
            Vec3 x = right.scale(radius * Math.cos(spin)).add(up.scale(radius * Math.sin(spin)));
            Vec3 y = right.scale(-radius * Math.sin(spin)).add(up.scale(radius * Math.cos(spin)));
            quad(center.subtract(x).subtract(y), center.subtract(x).add(y),
                    center.add(x).add(y), center.add(x).subtract(y), 0, 1, color, opacity);
        }

        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float from, float to, int color, float opacity) {
            vertex(a, from, 1, color, opacity);
            vertex(b, from, 0, color, opacity);
            vertex(c, to, 0, color, opacity);
            vertex(d, to, 1, color, opacity);
        }

        private void vertex(Vec3 world, float u, float v, int color, float opacity) {
            vertices.addVertex(pose, (float)(world.x - camera.x), (float)(world.y - camera.y), (float)(world.z - camera.z))
                    .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, Math.round(opacity * 255))
                    .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, 0, 1, 0);
        }
    }
}
