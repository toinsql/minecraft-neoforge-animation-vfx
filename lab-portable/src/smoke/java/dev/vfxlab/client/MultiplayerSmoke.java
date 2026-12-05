package dev.vfxlab.client;

import dev.vfxlab.VfxLab;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
public final class MultiplayerSmoke {
    private static final boolean ENABLED = Boolean.getBoolean("vfxlab.qaSmoke");
    private static final boolean BENCHMARK = Boolean.getBoolean("vfxlab.qaBenchmark");
    private static final boolean WITNESS = Boolean.getBoolean("vfxlab.qaWitness");
    private static final boolean ECLIPSE = Boolean.getBoolean("vfxlab.qaEclipseSmoke");
    private static final String ADDRESS = System.getProperty("vfxlab.qaAddress", "");
    private static int waitingTicks;
    private static int trialTicks;
    private static int pass;

    private MultiplayerSmoke() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!ENABLED || !ADDRESS.matches("127\\.0\\.0\\.1:[0-9]{1,5}")) return;
        Minecraft client = Minecraft.getInstance();
        if (client.getCurrentServer() == null || !client.getCurrentServer().ip.equals(ADDRESS)
                || client.level == null || client.player == null || client.getConnection() == null) return;
        if (BENCHMARK) {
            benchmark(client);
            return;
        }
        if (client.screen != null) return;
        String peer = WITNESS ? "QuartzObserver" : "QuartzWitness";
        if (trialTicks == 0 && client.level.players().stream().noneMatch(player ->
                player.getScoreboardName().equals(peer) && player.distanceToSqr(client.player) <= 48 * 48)) {
            if (++waitingTicks == 1_200) {
                VfxLab.LOGGER.error("VFX smoke timed out waiting for {}", peer);
                client.stop();
            }
            return;
        }
        if (WITNESS) {
            if (++trialTicks == (ECLIPSE ? 350 : 245)) client.stop();
            return;
        }
        switch (++trialTicks) {
            case 70 -> client.getConnection().sendCommand("vfxlab pulse");
            case 120 -> client.getConnection().sendCommand("vfxlab field");
            case 205 -> {
                if (ECLIPSE) client.getConnection().sendCommand("vfxlab eclipse");
                else finish(client);
            }
            case 300 -> finish(client);
        }
    }

    private static void finish(Minecraft client) {
        VfxLab.LOGGER.info("VFX smoke completed; verify both clients' impact logs.");
        client.stop();
    }

    private static void benchmark(Minecraft client) {
        if (client.screen != null) return;
        client.options.pauseOnLostFocus = false;
        if (!Benchmarks.running()) {
            if (pass == 2) {
                VfxLab.LOGGER.info("VFX scripted benchmark completed.");
                client.stop();
                return;
            }
            Benchmarks.begin(pass++ == 0);
            trialTicks = 0;
        }
        if (++trialTicks % 80 == 10) client.getConnection().sendCommand("vfxlab field");
    }
}
