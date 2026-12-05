package dev.vfxlab.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class HandTrailLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    HandTrailLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age,
                       float headYaw, float headPitch) {
        if (!WorldEffects.wantsHand(player)) return;
        pose.pushPose();
        try {
            getParentModel().translateToHand(player.getMainArm(), pose);
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 near = transformPoint(pose, camera, 0.30F);
            Vec3 far = transformPoint(pose, camera, 0.55F);
            WorldEffects.sampleHand(player, near, far);
        } finally {
            pose.popPose();
        }
    }

    private static Vec3 transformPoint(PoseStack pose, Vec3 camera, float alongArm) {
        Vector3f point = pose.last().pose().transformPosition(0.0F, alongArm, 0.0F, new Vector3f());
        return camera.add(point.x, point.y, point.z);
    }
}
