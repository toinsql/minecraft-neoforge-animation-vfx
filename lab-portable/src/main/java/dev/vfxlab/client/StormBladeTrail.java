package dev.vfxlab.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class StormBladeTrail {
    private static final RenderType WAKE = RenderType.entityTranslucentEmissive(
            VfxLab.id("textures/fx/storm_descent_wake.png"), false);
    private static final PoseStack.Pose CAMERA_RELATIVE = new PoseStack().last();
    private static final int LIMIT = 12;
    private static final double LIFETIME = 2.5;
    private final History exterior = new History();
    private final History firstPerson = new History();

    void render(ComboCue cast, AbstractClientPlayer player, PlayerModel<AbstractClientPlayer> model,
                PoseStack pose, MultiBufferSource buffers, float partialTick) {
        double age = (ComboVisuals.reviewTime == null ? player.level().getGameTime() + (double) partialTick
                : ComboVisuals.reviewTime) - cast.tick();
        if (age < ComboCue.THIRD - 4 || age >= ComboCue.THIRD + 4) {
            exterior.clear();
            firstPerson.clear();
            return;
        }
        Minecraft game = Minecraft.getInstance();
        boolean inHandPass = game.getCameraEntity() == player && FirstPersonMode.isFirstPersonPass();
        Vec3 camera = game.gameRenderer.getMainCamera().getPosition();
        History history = inHandPass ? firstPerson : exterior;
        Blade blade = blade(game, player, model, pose, camera, age);
        history.push(blade, player.getViewYRot(partialTick), player.getViewXRot(partialTick), inHandPass);
        history.observed = blade;
        if (age < ComboCue.THIRD - 1.75 || history.samples.size() < 2) return;
        var painter = new CopperMeshes.Painter(CAMERA_RELATIVE, buffers.getBuffer(WAKE), camera);
        Blade tail = null;
        int sections = 0;
        for (Blade sample : history.samples) {
            if (tail != null && section(painter, tail, sample, age)) sections++;
            tail = sample;
        }
        if (tail != null && tail != blade && section(painter, tail, blade, age)) sections++;
        history.renderedAt = age;
        history.sections = sections;
    }

    private static Blade blade(Minecraft game, AbstractClientPlayer player, PlayerModel<AbstractClientPlayer> model,
                               PoseStack pose, Vec3 camera, double age) {
        pose.pushPose();
        try {
            HumanoidArm arm = player.getMainArm();
            boolean left = arm == HumanoidArm.LEFT;
            ItemDisplayContext context = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            var stack = player.getMainHandItem();
            model.translateToHand(arm, pose);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(left ? -0.0625 : 0.0625, 0.125, -0.625);
            game.getItemRenderer().getModel(stack, player.level(), player, player.getId() + context.ordinal())
                    .applyTransform(context, pose, left);
            pose.translate(-0.5, -0.5, -0.5);
            // Center between the two uppermost colored texels of the 16 px blade. Model Y faces up.
            Vec3 tip = point(pose, camera, 13F / 16);
            Vec3 heel = point(pose, camera, 7.5F / 16);
            return new Blade(age, tip, heel);
        } finally {
            pose.popPose();
        }
    }

    private static Vec3 point(PoseStack pose, Vec3 camera, float uv) {
        Vector3f v = pose.last().pose().transformPosition(uv, uv, 0.49F, new Vector3f());
        return camera.add(v.x, v.y, v.z);
    }

    private static boolean section(CopperMeshes.Painter p, Blade a, Blade b, double now) {
        if (a.tip.distanceToSqr(b.tip) < 0.000001) return false;
        double ap = Math.clamp(1 - (now - a.age) / LIFETIME, 0, 1);
        double bp = Math.clamp(1 - (now - b.age) / LIFETIME, 0, 1);
        float release = (float) Math.clamp((ComboCue.THIRD + 4 - now) / 2.4, 0, 1);
        Vec3 heelA = a.tip.lerp(a.heel, 0.35 + 0.65 * ap);
        Vec3 heelB = b.tip.lerp(b.heel, 0.35 + 0.65 * bp);
        p.vertex(a.tip, ap, 0, 0xffffff, (float) ap * release);
        p.vertex(heelA, ap, 1, 0xffffff, (float) ap * release);
        p.vertex(heelB, bp, 1, 0xffffff, (float) bp * release);
        p.vertex(b.tip, bp, 0, 0xffffff, (float) bp * release);
        return true;
    }

    int sectionsAt(double age, boolean fromHand) {
        History history = fromHand ? firstPerson : exterior;
        return Math.abs(history.renderedAt - age) < 0.001 ? history.sections : 0;
    }

    double tipHeightAt(double age) {
        Blade sample = exterior.observed;
        return sample != null && Math.abs(sample.age - age) < 0.001 ? sample.tip.y : Double.NaN;
    }

    private record Blade(double age, Vec3 tip, Vec3 heel) {}

    private static final class History {
        final ArrayDeque<Blade> samples = new ArrayDeque<>(LIMIT);
        float yaw, pitch;
        double renderedAt = Double.NaN;
        int sections;
        Blade observed;

        void push(Blade blade, float yaw, float pitch, boolean cameraRelative) {
            Blade last = samples.peekLast();
            if (last != null && (blade.age < last.age || blade.tip.distanceToSqr(last.tip) > 2.56
                    || cameraRelative && (Math.abs(Mth.wrapDegrees(yaw - this.yaw)) > 12
                    || Math.abs(pitch - this.pitch) > 10))) {
                clear();
                last = null;
            }
            this.yaw = yaw;
            this.pitch = pitch;
            samples.removeIf(sample -> blade.age - sample.age >= LIFETIME);
            if (last == null || samples.isEmpty() || blade.age - last.age >= 0.14) {
                if (samples.size() == LIMIT) samples.removeFirst();
                samples.addLast(blade);
            }
        }

        void clear() {
            samples.clear();
            renderedAt = Double.NaN;
            sections = 0;
            observed = null;
        }
    }
}
