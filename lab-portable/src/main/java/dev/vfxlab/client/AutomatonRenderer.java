package dev.vfxlab.client;

import dev.vfxlab.Automaton;
import dev.vfxlab.VfxLab;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

final class AutomatonRenderer extends GeoEntityRenderer<Automaton> {
    AutomatonRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        shadowRadius = 0.35F;
    }

    private static final class Model extends GeoModel<Automaton> {
        @Override
        public ResourceLocation getModelResource(Automaton animatable) {
            return VfxLab.id("geo/automaton.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(Automaton animatable) {
            return VfxLab.id("textures/entity/automaton.png");
        }

        @Override
        public ResourceLocation getAnimationResource(Automaton animatable) {
            return VfxLab.id("animations/automaton.animation.json");
        }
    }
}
