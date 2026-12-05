package dev.vfxlab.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

final class TempestVisuals {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int ICE = 0xeef9ff, VIOLET = 0xa17aff, GOLD = 0xffaa58;
    private static final RenderType STRIP = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/copper_ribbon.png"), false);
    private static final RenderType PAINTED = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/storm_streak.png"), false);
    private static final RenderType SEAL = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/storm_seal_pixels.png"), false);
    private static final RenderType ORB = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/storm_orb.png"), false);
    private static final RenderType SHARD = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/storm_shard.png"), false);

    private TempestVisuals() {}

    static void collect(RenderLevelStageEvent event, Vec3 camera, List<Frame> frames, ComboVisuals.Run run, double time) {
        if (frames.size() >= 8) return;
        ComboCue cue = run.cue(ComboCue.Phase.FINALE);
        if (cue == null) cue = run.cue(ComboCue.Phase.FOCUS);
        if (cue == null) cue = run.cue(ComboCue.Phase.CRUSH);
        if (cue == null && run.cue(ComboCue.Phase.TEMPEST) != null) {
            cue = run.cue(ComboCue.Phase.RETURN);
            if (cue == null) cue = run.cue(ComboCue.Phase.SWEEP);
        }
        if (cue == null) return;
        double age = time - cue.tick();
        double dist = camera.distanceToSqr(cue.contact());
        int life = switch (cue.phase()) {
            case FINALE -> ComboCue.FINALE_LIFE;
            case FOCUS -> ComboCue.FINALE - ComboCue.FOCUS;
            case SWEEP -> StormCutTiming.SWEEP_LIFE;
            case RETURN -> StormCutTiming.RETURN_LIFE;
            default -> 12;
        };
        if (age >= 0 && age < life && dist < 80 * 80
                && event.getFrustum().isVisible(new AABB(cue.origin(), cue.contact()).inflate(18))) {
            frames.add(new Frame(cue, age, dist < 26 * 26));
        }
    }

    static void draw(RenderLevelStageEvent event, Vec3 camera, List<Frame> frames) {
        var game = Minecraft.getInstance();
        var main = game.getMainRenderTarget();
        var particles = event.getLevelRenderer().getParticlesTarget();
        var out = particles == null ? main : particles;
        var buffers = game.renderBuffers().bufferSource();
        var pose = event.getPoseStack().last();
        out.bindWrite(false);
        try {
            var strips = new CopperMeshes.Painter(pose, buffers.getBuffer(STRIP), camera);
            for (Frame frame : frames) geometry(strips, frame, false);
            buffers.endBatch(STRIP);
            var painted = new CopperMeshes.Painter(pose, buffers.getBuffer(PAINTED), camera);
            for (Frame frame : frames) paintedBands(painted, frame);
            buffers.endBatch(PAINTED);
            StormFocus.draw(pose, buffers, camera, frames, false);
            drawShell(pose, buffers, camera, frames, false);
            var seals = new CopperMeshes.Painter(pose, buffers.getBuffer(SEAL), camera);
            for (Frame frame : frames) floorSeal(seals, frame);
            buffers.endBatch(SEAL);
            var orbs = new CopperMeshes.Painter(pose, buffers.getBuffer(ORB), camera);
            for (Frame frame : frames) nucleus(orbs, frame);
            buffers.endBatch(ORB);
            var shards = new CopperMeshes.Painter(pose, buffers.getBuffer(SHARD), camera);
            for (Frame frame : frames) fragments(shards, frame);
            buffers.endBatch(SHARD);
            if (EclipseBloom.prepare(main, frames.size())) {
                var light = new CopperMeshes.Painter(pose, buffers.getBuffer(STRIP), camera);
                for (int i = 0; i < Math.min(3, frames.size()); i++) geometry(light, frames.get(i), true);
                buffers.endBatch(STRIP);
                StormFocus.draw(pose, buffers, camera, frames, true);
                drawShell(pose, buffers, camera, frames, true);
            }
        } finally {
            out.bindWrite(true);
        }
    }

    private static void drawShell(PoseStack.Pose pose, MultiBufferSource.BufferSource buffers,
                                  Vec3 camera, List<Frame> frames, boolean mask) {
        var material = mask ? StormShell.GLOW : StormShell.PAINT;
        var painter = new CopperMeshes.Painter(pose, buffers.getBuffer(material), camera);
        for (int i = 0; i < (mask ? Math.min(3, frames.size()) : frames.size()); i++) {
            Frame frame = frames.get(i);
            if (frame.cue().phase() != ComboCue.Phase.FINALE) continue;
            Vec3 origin = frame.cue().contact();
            double age = frame.age();
            Motion motion = Motion.sample(age);
            StormShell.draw(painter, origin, crown(origin, age, motion.lift()), motion.radius(), age,
                    frame.cue().seed(), frame.detail(), mask);
        }
        buffers.endBatch(material);
    }

    private static void fragments(CopperMeshes.Painter p, Frame frame) {
        var phase = frame.cue().phase();
        if (phase != ComboCue.Phase.CRUSH && phase != ComboCue.Phase.FINALE) return;
        double age = frame.age();
        Vec3 center = frame.cue().contact();
        Vec3 right = UP.cross(frame.cue().forward()).normalize();
        Motion motion = Motion.sample(age);
        boolean impact = phase == ComboCue.Phase.CRUSH;
        if (impact && (!frame.cue().hit() || age >= 4)) return;
        int count = impact ? (frame.detail() ? 8 : 4) : frame.detail() ? 14 : 5;
        for (int i = 0; i < count; i++) {
            double seed = ((frame.cue().seed() >>> 8) & 255) / 255.0;
            double bearing = i * Math.TAU / count + seed + age * 0.11;
            double eject = ease((age - 13 - i * 0.47) / 17);
            double land = ease((age - 31 - i * 0.62) / 18);
            if (!impact && eject <= 0) continue;
            double radius = impact ? age * (0.11 + i * 0.017)
                    : motion.radius() * (0.18 + 0.81 * eject);
            double y = impact ? age * (0.13 + (i % 4) * 0.04) - age * age * 0.035
                    : 0.34 + (1 - land) * motion.lift() * (0.38 + (i % 4) * 0.13);
            Vec3 at = radial(center.add(0, y, 0), radius, bearing);
            double size = impact ? (0.36 + (i % 3) * 0.085) * ImpactProfile.scale(age)
                    : 0.39 + (i % 4) * 0.095;
            double roll = age * 0.24 + i * 0.87;
            Vec3 rx = right.scale(size * Math.cos(roll)).add(UP.scale(size * Math.sin(roll)));
            Vec3 ry = UP.scale(size * Math.cos(roll)).subtract(right.scale(size * Math.sin(roll)));
            quad(p, at.subtract(rx).subtract(ry), at.subtract(rx).add(ry),
                    at.add(rx).add(ry), at.add(rx).subtract(ry), 0, 1, 0xffffff,
                    impact ? (float)(1 - age / 4) : motion.fade());
        }
    }

    private static void floorSeal(CopperMeshes.Painter p, Frame frame) {
        var phase = frame.cue().phase();
        if (phase != ComboCue.Phase.FOCUS && phase != ComboCue.Phase.FINALE) return;
        double age = frame.age();
        boolean focusing = phase == ComboCue.Phase.FOCUS;
        double focus = ease(age / 14);
        Motion m = Motion.sample(age);
        double radius = focusing ? 3.9 - 2.1 * focus : m.radius() * 0.93;
        double spin = focusing ? -age * 0.068 : -14 * 0.068 + age * 0.027;
        Vec3 a = new Vec3(Math.cos(spin) * radius, 0, Math.sin(spin) * radius);
        Vec3 b = new Vec3(-Math.sin(spin) * radius, 0, Math.cos(spin) * radius);
        Vec3 center = frame.cue().contact().add(0, 0.035, 0);
        quad(p, center.subtract(a).subtract(b), center.subtract(a).add(b),
                center.add(a).add(b), center.add(a).subtract(b), 0, 1, 0xffffff,
                focusing ? (float)(0.62 + focus * 0.28) : m.fade() * 0.83F);
    }

    private static void paintedBands(CopperMeshes.Painter p, Frame frame) {
        ComboCue cue = frame.cue();
        double age = frame.age();
        Vec3 center = cue.contact();
        Vec3 side = UP.cross(cue.forward()).normalize();
        double crawl = 0.095 + 0.09 * Math.sin(age * 0.55);
        if (isSwing(cue)) {
            Vec3 axis = cue.forward().multiply(1, 0, 1).normalize();
            side = side.scale(cue.lateralSign());
            boolean reverse = cue.phase() == ComboCue.Phase.RETURN;
            double reach = 2.75 + age * 0.045;
            int life = reverse ? StormCutTiming.RETURN_LIFE : StormCutTiming.SWEEP_LIFE;
            double travel = StormCutTiming.head(age);
            double tail = StormCutTiming.tail(age, life);
            double opacity = StormCutTiming.opacity(age, life);
            for (int part = 0; part < 20; part++) {
                double u = Math.max(tail, part / 20.0);
                if (u >= travel) break;
                double v = Math.min(travel, (part + 1) / 20.0);
                if (v <= u) continue;
                Vec3 a = swingPoint(cue.origin(), axis, side, reach, u, reverse);
                Vec3 b = swingPoint(cue.origin(), axis, side, reach, v, reverse);
                Vec3 aw = UP.scale(0.05 + 0.44 * Math.sin(Math.PI * u));
                Vec3 bw = UP.scale(0.05 + 0.44 * Math.sin(Math.PI * v));
                float aAlpha = (float)(opacity * StormCutTiming.edge(u, tail, travel));
                float bAlpha = (float)(opacity * StormCutTiming.edge(v, tail, travel));
                p.vertex(a.subtract(aw), crawl + 0.8 * u, 0, 0xffffff, aAlpha);
                p.vertex(a.add(aw), crawl + 0.8 * u, 1, 0xffffff, aAlpha);
                p.vertex(b.add(bw), crawl + 0.8 * v, 1, 0xffffff, bAlpha);
                p.vertex(b.subtract(bw), crawl + 0.8 * v, 0, 0xffffff, bAlpha);
            }
            return;
        }
        if (cue.phase() == ComboCue.Phase.CRUSH || cue.phase() == ComboCue.Phase.FOCUS) return;
        Motion m = Motion.sample(age);
        Vec3 crown = crown(center, age, m.lift());
        if (age < 34) swept(p, center.add(0, 0.05, 0), crown, side.scale(0.75 + 0.57 * m.open()), crawl, m.beam());
    }

    private static boolean isSwing(ComboCue cue) {
        return cue.phase() == ComboCue.Phase.SWEEP || cue.phase() == ComboCue.Phase.RETURN;
    }

    private static Vec3 swingPoint(Vec3 center, Vec3 axis, Vec3 side, double reach, double u, boolean reverse) {
        double angle = (u - 0.5) * (reverse ? -2.6 : 2.6);
        double offset = reverse ? 0.45 + 1.29 * Math.sin(angle) : -0.15 - 0.58 * Math.sin(angle);
        return center.add(axis.scale(0.44 + reach * Math.cos(angle)))
                .add(side.scale(reach * Math.sin(angle))).add(0, offset, 0);
    }

    private static void swept(CopperMeshes.Painter p, Vec3 from, Vec3 to, Vec3 width, double u, float alpha) {
        Vec3 top = width.scale(0.58);
        quad(p, from.subtract(width), from.add(width), to.add(top), to.subtract(top),
                u, u + 0.8, 0xffffff, alpha);
    }

    private static void geometry(CopperMeshes.Painter p, Frame frame, boolean mask) {
        ComboCue cue = frame.cue();
        Vec3 center = cue.contact();
        Vec3 side = UP.cross(cue.forward()).normalize();
        double age = frame.age();
        if (isSwing(cue)) return;
        if (cue.phase() == ComboCue.Phase.CRUSH) {
            if (mask && cue.hit() && age < 2) {
                float fade = (float)(1 - age / 2);
                p.diamond(center, side.scale(0.12), UP.scale(0.23), VIOLET, fade * 0.8F);
            }
            return;
        }
        if (cue.phase() == ComboCue.Phase.FOCUS) return;
        Motion m = Motion.sample(age);
        float fade = m.fade();
        double radius = m.radius();
        double height = m.lift();
        ring(p, center.add(0, 0.07, 0), radius, mask ? 0.065 : 0.14, age * 0.032,
                frame.detail() ? 36 : 24, mask ? GOLD : VIOLET, fade * 0.70F);
        if (!mask) ring(p, center.add(0, 0.1, 0), radius * 0.82, 0.085, -age * 0.052, 24, GOLD, fade * 0.61F);
        Vec3 apex = crown(center, age, height);
        if (!mask) {
            strip(p, center, apex, side, 0.62 + m.open() * 0.48, VIOLET, m.beam() * 0.57F);
            strip(p, center, apex, side, 0.22, ICE, m.beam() * 0.91F);
        }
    }

    private static void nucleus(CopperMeshes.Painter p, Frame frame) {
        if (frame.cue().phase() != ComboCue.Phase.FINALE) return;
        double age = frame.age();
        Motion m = Motion.sample(age);
        Vec3 spot = frame.cue().contact();
        Vec3 center = crown(spot, age, m.lift());
        Vec3 side = UP.cross(frame.cue().forward()).normalize();
        double radius = (0.83 + m.open() * 0.94) * ImpactProfile.scale(age);
        double roll = age * 0.105;
        Vec3 right = side.scale(radius * Math.cos(roll)).add(UP.scale(radius * Math.sin(roll)));
        Vec3 up = UP.scale(radius * Math.cos(roll)).subtract(side.scale(radius * Math.sin(roll)));
        quad(p, center.subtract(right).subtract(up), center.subtract(right).add(up),
                center.add(right).add(up), center.add(right).subtract(up), 0, 1, 0xffffff,
                0.91F * m.fade());
    }

    private static void ring(CopperMeshes.Painter p, Vec3 center, double radius, double width, double twist,
                             int steps, int color, float alpha) {
        for (int i = 0; i < steps; i++) {
            double a = i * Math.TAU / steps + twist, b = a + Math.TAU / steps;
            quad(p, radial(center, radius - width, a), radial(center, radius + width, a),
                    radial(center, radius + width, b), radial(center, radius - width, b),
                    (i % 6) / 6.0, (i % 6 + 1) / 6.0, color, alpha);
        }
    }

    private static Vec3 radial(Vec3 center, double radius, double angle) {
        return center.add(radius * Math.cos(angle), 0, radius * Math.sin(angle));
    }

    private static double ease(double value) {
        double t = Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Vec3 crown(Vec3 center, double age, double height) {
        double orbit = 0.75 * ease((age - 6) / 10) * (1 - ease((age - 26) / 19));
        return radial(center.add(0, height, 0), orbit, age * 0.14);
    }

    private record Motion(double radius, double lift, double open, float fade, float beam) {
        static Motion sample(double age) {
            double open = ease((age - 5) / 18);
            double lift = 2.4 + 10.6 * ease((age + 1) / 12) - 7.2 * ease((age - 34) / 20);
            double radius = 1.25 + 9.15 * ease((age + 2) / 17);
            float fade = (float)(1 - ease((age - 25) / 29));
            float beam = (float)(1 - ease((age - 17) / 19));
            return new Motion(radius, lift, open, fade, beam);
        }
    }

    private static void strip(CopperMeshes.Painter p, Vec3 a, Vec3 b, Vec3 side, double width, int color, float alpha) {
        Vec3 start = side.scale(width);
        Vec3 end = start.scale(0.47);
        quad(p, a.subtract(start), a.add(start), b.add(end), b.subtract(end), 0, 1, color, alpha);
    }

    private static void quad(CopperMeshes.Painter p, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             double u0, double u1, int color, float alpha) {
        p.vertex(a, u0, 0, color, alpha);
        p.vertex(b, u0, 1, color, alpha);
        p.vertex(c, u1, 1, color, alpha);
        p.vertex(d, u1, 0, color, alpha);
    }

    record Frame(ComboCue cue, double age, boolean detail) {}
}
