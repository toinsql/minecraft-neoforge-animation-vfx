package dev.vfxlab.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
final class ImpactFeedback {
    private static final net.minecraft.resources.ResourceLocation EDGE =
            VfxLab.id("textures/hud/impact_edge.png");
    private static final ComboCue.Phase[] BEATS = {ComboCue.Phase.SWEEP, ComboCue.Phase.RETURN,
            ComboCue.Phase.CRUSH, ComboCue.Phase.FINALE};
    private static final double RADIUS = 22;

    private ImpactFeedback() {}

    static void playSound(ClientLevel world, ComboCue cue, long age) {
        if (strength(cue) == 0 || age > 4 || age < -2) return;
        Vec3 p = cue.contact();
        var heavy = cue.phase() == ComboCue.Phase.FINALE;
        var smash = cue.phase() == ComboCue.Phase.CRUSH;
        if (heavy) {
            world.playLocalSound(p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.PLAYERS, 1.1F, 0.80F, false);
        } else {
            world.playLocalSound(p.x, p.y, p.z, smash ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_AIR,
                    SoundSource.PLAYERS, smash ? 0.96F : 0.57F, smash ? 0.83F : 1.15F, false);
        }
        world.playLocalSound(p.x, p.y, p.z, SoundEvents.AMETHYST_BLOCK_BREAK,
                SoundSource.PLAYERS, heavy ? 0.65F : 0.37F, heavy ? 0.76F : 1.26F, false);
        if (Boolean.getBoolean("vfxlab.qaTempest")) {
            VfxLab.LOGGER.info("TEMPEST sound execution={} phase={}", cue.execution(), cue.phase());
        }
    }

    @SubscribeEvent
    static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft game = Minecraft.getInstance();
        Beat beat = sample(game, event.getCamera().getPosition(), event.getPartialTick());
        if (beat == null) return;
        double intensity = beat.strength * game.options.damageTiltStrength().get() * ImpactProfile.kick(beat.age);
        double direction = (beat.seed & 1) == 0 ? 1 : -1;
        event.setPitch(event.getPitch() + (float) (1.65 * intensity));
        event.setRoll(event.getRoll() + (float) (1.70 * intensity * direction));
    }

    @SubscribeEvent
    static void fov(ViewportEvent.ComputeFov event) {
        Minecraft game = Minecraft.getInstance();
        if (!event.usedConfiguredFov()) return;
        Beat beat = sample(game, event.getCamera().getPosition(), event.getPartialTick());
        if (beat == null) return;
        event.setFOV(event.getFOV() + 2.7 * beat.strength
                * game.options.fovEffectScale().get() * ImpactProfile.kick(beat.age));
    }

    @SubscribeEvent
    static void register(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.HOTBAR, VfxLab.id("impact_edge"), (gui, partial) -> {
            Minecraft game = Minecraft.getInstance();
            if (game.options.hideGui) return;
            Beat beat = sample(game, game.gameRenderer.getMainCamera().getPosition(),
                    partial.getGameTimeDeltaPartialTick(false));
            if (beat == null) return;
            float alpha = (float)(0.41 * beat.strength * game.options.screenEffectScale().get()
                    * ImpactProfile.edgeFlash(beat.age));
            if (alpha <= 0) return;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(0.86F, 0.75F, 1.0F, alpha);
            try {
                gui.blit(EDGE, 0, 0, gui.guiWidth(), gui.guiHeight(), 0, 0, 64, 64, 64, 64);
            } finally {
                RenderSystem.setShaderColor(1, 1, 1, 1);
                RenderSystem.disableBlend();
            }
        });
    }

    private static Beat sample(Minecraft game, Vec3 camera, double partial) {
        if (game.level == null || game.player == null) return null;
        double time = ComboVisuals.reviewTime == null ? game.level.getGameTime() + partial : ComboVisuals.reviewTime;
        Beat strongest = null;
        for (ComboVisuals.Run run : ComboVisuals.runs()) {
            if (run.cue(ComboCue.Phase.CANCEL) != null) continue;
            for (ComboCue.Phase phase : BEATS) {
                ComboCue cue = run.cue(phase);
                if (cue == null) continue;
                double age = time - cue.tick();
                if (age < 0 || age >= ImpactProfile.LENS_LIFE) continue;
                double range = Math.clamp(1 - camera.distanceTo(cue.contact()) / RADIUS, 0, 1);
                double power = strength(cue) * range;
                if (power <= 0 || strongest != null && power <= strongest.strength) continue;
                strongest = new Beat(age, power, cue.seed());
            }
        }
        return strongest;
    }

    private static double strength(ComboCue cue) {
        if (cue.phase() != ComboCue.Phase.FINALE && !cue.hit()) return 0;
        return switch (cue.phase()) {
            case SWEEP -> 0.28;
            case RETURN -> 0.38;
            case CRUSH -> 0.74;
            case FINALE -> 1.0;
            default -> 0;
        };
    }

    private record Beat(double age, double strength, long seed) {}
}
