package dev.vfxlab.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class StormHud {
    private static final ResourceLocation PANEL = VfxLab.id("textures/hud/storm_panel_pixels.png");
    private static final ResourceLocation GLYPHS = VfxLab.id("textures/hud/storm_marks.png");
    private static final ResourceLocation PROGRESS = VfxLab.id("textures/hud/storm_progress.png");
    private static final ResourceLocation PULSE = VfxLab.id("textures/hud/storm_slot_pulse.png");
    private static final ComboCue.Phase[] HITS = {ComboCue.Phase.SWEEP, ComboCue.Phase.RETURN, ComboCue.Phase.CRUSH};

    private StormHud() {}

    static void draw(GuiGraphics gui, ComboVisuals.Run run, long startTick, double age) {
        if (age < 0 || age >= ComboCue.FINALE + 19) return;
        int x = gui.guiWidth() / 2;
        int y = gui.guiHeight() - 72;
        int phase = run.cue(ComboCue.Phase.FINALE) != null ? 2 : run.cue(ComboCue.Phase.FOCUS) != null ? 1 : 0;
        gui.blit(PANEL, x - 48, y, 0, phase * 32, 96, 32, 96, 96);
        int width = (int) Math.clamp(age * 61 / ComboCue.FINALE, 0, 61);
        if (width > 0) gui.blit(PROGRESS, x - 30, y + 25, 0, phase * 3, width, 3, 61, 9);
        for (int i = 0; i < HITS.length; i++) {
            int cx = x - 23 + 23 * i;
            ComboCue hit = run.cue(HITS[i]);
            if (hit != null && hit.hit()) {
                double sinceHit = age - (hit.tick() - startTick);
                if (sinceHit >= 0 && sinceHit < 2.5) pulse(gui, cx, y, sinceHit);
            }
            int state = hit == null ? 0 : hit.hit() ? 1 : 2;
            gui.blit(GLYPHS, cx - 4, y + 9, state * 9, i * 9, 9, 9, 27, 27);
        }
    }

    private static void pulse(GuiGraphics gui, int x, int y, double sinceHit) {
        int frame = sinceHit < 0.5 ? 0 : sinceHit < 1.25 ? 1 : 2;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            gui.blit(PULSE, x - 7, y + 6, frame * 15, 0, 15, 15, 45, 15);
        } finally {
            RenderSystem.disableBlend();
        }
    }
}
