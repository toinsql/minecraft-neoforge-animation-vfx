package dev.vfxlab.client;

import dev.vfxlab.VfxLab;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
public final class Benchmarks {
    private static final long SECOND = 1_000_000_000L;
    private static final List<Double> FRAMES = new ArrayList<>();
    private static long start, finish, last, pausedAt;
    private static boolean effects;

    private Benchmarks() {}

    @SubscribeEvent
    static void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("vfxbench")
                .then(Commands.literal("on").executes(command -> begin(true)))
                .then(Commands.literal("off").executes(command -> begin(false)))
                .then(Commands.literal("stop").executes(command -> {
                    finish = 0;
                    FRAMES.clear();
                    WorldEffects.enabled = true;
                    return 1;
                })));
    }

    static int begin(boolean enabled) {
        if (Minecraft.getInstance().player == null) return 0;
        WorldEffects.enabled = enabled;
        effects = enabled;
        WorldEffects.resetPeaks();
        FRAMES.clear();
        start = System.nanoTime() + 10 * SECOND;
        finish = start + 60 * SECOND;
        last = 0;
        pausedAt = 0;
        tell("VFX bench " + (effects ? "ON" : "OFF") + " · aquecimento 10 s e coleta 60 s no jogo.");
        return 1;
    }

    static boolean running() {
        return finish != 0;
    }

    @SubscribeEvent
    static void sample(RenderFrameEvent.Post event) {
        if (finish == 0) return;
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            finish = 0;
            FRAMES.clear();
            WorldEffects.enabled = true;
            return;
        }
        long now = System.nanoTime();
        if (client.screen != null || client.isPaused()) {
            if (pausedAt == 0) pausedAt = now;
            last = 0;
            return;
        }
        if (pausedAt != 0) {
            long pause = now - pausedAt;
            if (pausedAt < start) start += pause;
            finish += pause;
            pausedAt = 0;
        }
        if (now < start) return;
        if (last != 0) FRAMES.add((now - last) / 1_000_000.0);
        last = now;
        if (now < finish) return;
        finish = 0;
        if (!FRAMES.isEmpty()) {
            Collections.sort(FRAMES);
            String result = String.format(Locale.ROOT,
                    "VFX bench %s frames=%d p50=%.2fms p95=%.2fms resolution=%dx%d graphics=%s %s",
                    effects ? "ON" : "OFF", FRAMES.size(), percentile(0.50), percentile(0.95),
                    client.getWindow().getWidth(), client.getWindow().getHeight(),
                    client.options.graphicsMode().get(), WorldEffects.peaks());
            VfxLab.LOGGER.info(result);
            tell(result);
        }
        FRAMES.clear();
        WorldEffects.enabled = true;
    }

    private static double percentile(double p) {
        return FRAMES.get(Math.max(0, (int) Math.ceil(p * FRAMES.size()) - 1));
    }

    private static void tell(String message) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.literal(message), false);
    }
}
