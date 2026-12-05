package dev.vfxlab.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.vfxlab.VfxLab;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
public final class EclipseBloom {
    private static TextureTarget mask, horizontal, vertical;
    private static EffectInstance blur, composite;
    private static boolean pending, unavailable;
    static boolean enabled = true;
    private static long frames;
    private static int peakSources;

    private EclipseBloom() {}

    static boolean prepare(RenderTarget scene, int sources) {
        if (!enabled || unavailable) return false;
        if (mask == null || mask.width != scene.width || mask.height != scene.height) {
            try {
                resize(scene.width, scene.height);
            } catch (IOException | RuntimeException error) {
                reload();
                unavailable = true;
                VfxLab.LOGGER.warn("Eclipse bloom is unavailable. Using emissive textures.", error);
                return false;
            }
        }
        if (!pending) {
            mask.clear(Minecraft.ON_OSX);
            mask.copyDepthFrom(scene);
        }
        mask.bindWrite(true);
        peakSources = Math.max(peakSources, Math.min(sources, EclipseRenderer.DETAIL_LIMIT));
        pending = true;
        return true;
    }

    @SubscribeEvent
    static void afterLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !pending) return;
        pending = false;
        RenderTarget scene = Minecraft.getInstance().getMainRenderTarget();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        try {
            blur.safeGetUniform("Direction").set(2.0F / mask.width, 0);
            pass(blur, mask, horizontal);
            blur.safeGetUniform("Direction").set(0, 1.0F / horizontal.height);
            pass(blur, horizontal, vertical);
            pass(composite, vertical, scene);
            frames++;
        } finally {
            scene.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    private static void pass(EffectInstance shader, RenderTarget from, RenderTarget to) {
        if (from == to) throw new IllegalArgumentException("Bloom requires distinct source and destination targets");
        shader.setSampler("DiffuseSampler", from::getColorTextureId);
        to.bindWrite(true);
        shader.apply();
        try {
            var quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            quad.addVertex(-1, -1, 0);
            quad.addVertex(1, -1, 0);
            quad.addVertex(1, 1, 0);
            quad.addVertex(-1, 1, 0);
            BufferUploader.draw(quad.buildOrThrow());
        } finally {
            shader.clear();
        }
    }

    private static void resize(int width, int height) throws IOException {
        var resources = Minecraft.getInstance().getResourceManager();
        if (blur == null) blur = new EffectInstance(resources, "vfxlab:eclipse_blur");
        if (composite == null) composite = new EffectInstance(resources, "vfxlab:eclipse_composite");
        releaseTargets();
        mask = target(width, height, true);
        horizontal = target(Math.max(1, width / 2), Math.max(1, height / 2), false);
        vertical = target(horizontal.width, horizontal.height, false);
    }

    private static TextureTarget target(int width, int height, boolean depth) {
        TextureTarget result = new TextureTarget(width, height, depth, Minecraft.ON_OSX);
        result.setClearColor(0, 0, 0, 0);
        result.setFilterMode(GL11.GL_LINEAR);
        return result;
    }

    static void reload() {
        releaseTargets();
        if (blur != null) blur.close();
        if (composite != null) composite.close();
        blur = composite = null;
        unavailable = false;
    }

    static void releaseTargets() {
        pending = false;
        if (mask != null) mask.destroyBuffers();
        if (horizontal != null) horizontal.destroyBuffers();
        if (vertical != null) vertical.destroyBuffers();
        mask = horizontal = vertical = null;
    }

    static long frames() {
        return frames;
    }

    static int peakSources() {
        return peakSources;
    }

    static void resetPeak() {
        peakSources = 0;
    }

    static RenderTarget maskTarget() {
        return mask;
    }
}
