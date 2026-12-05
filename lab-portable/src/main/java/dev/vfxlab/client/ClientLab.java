package dev.vfxlab.client;

import dev.vfxlab.VfxLab;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterNamedRenderTypesEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
public final class ClientLab {
    private ClientLab() {}

    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            PlayerPoses.register();
            VfxLab.attachClientHandler(WorldEffects::receive);
            VfxLab.attachComboClientHandler(ComboVisuals::receive);
            ItemProperties.register(VfxLab.COPPER_FLAME.get(), VfxLab.id("quenched"),
                    (stack, level, holder, seed) -> holder != null && holder.isInWaterOrBubble() ? 1 : 0);
            ItemProperties.register(VfxLab.STORM_HEART.get(), VfxLab.id("quenched"),
                    (stack, level, holder, seed) -> holder != null && holder.isInWaterOrBubble() ? 1 : 0);
        });
    }

    @SubscribeEvent
    static void registerMaterials(RegisterNamedRenderTypesEvent event) {
        event.register(VfxLab.id("copper_unlit"), RenderType.translucent(),
                NeoForgeRenderTypes.ITEM_UNLIT_TRANSLUCENT.get());
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(VfxLab.AUTOMATON.get(), AutomatonRenderer::new);
    }

    @SubscribeEvent
    static void registerLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new HandTrailLayer(renderer));
                renderer.addLayer(new StormBladeLayer(renderer, event.getContext().getItemInHandRenderer()));
            }
        }
    }

    @SubscribeEvent
    static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(VfxLab.MOSS.get(), MossSpore.Provider::new);
    }

    @SubscribeEvent
    static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            WorldEffects.reload();
            EclipseBloom.reload();
        });
    }
}
