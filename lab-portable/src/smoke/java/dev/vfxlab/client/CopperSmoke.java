package dev.vfxlab.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
final class CopperSmoke {
    private static final boolean ENABLED = Boolean.getBoolean("vfxlab.qaCopper");
    private static final boolean WITNESS = Boolean.getBoolean("vfxlab.qaCopperWitness");
    private static final String PREFIX = WITNESS ? "distante-" : "primeira-pessoa-";
    private static final String PEER = WITNESS ? "CopperActor" : "CopperWitness";
    private static final String ADDRESS = "127.0.0.1:25579";
    private static final Path OUT = Path.of(System.getProperty("vfxlab.copperCaptures", "screenshots"));
    private static final ArrayDeque<String> CAPTURES = new ArrayDeque<>();
    private static long deadline;
    private static int settled;
    private static int written;
    private static int maskSamples;
    private static boolean started, configured, done, chargeShot, firstShot, secondShot, fadeShot, triedCancel, swapped;
    private static UUID execution;
    private static UUID cancellation;
    private static double peerDistance;

    private CopperSmoke() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!ENABLED || done) return;
        Minecraft client = Minecraft.getInstance();
        if (deadline == 0) deadline = System.nanoTime() + 160_000_000_000L;
        try {
            require(System.nanoTime() <= deadline, "tempo esgotado ao esperar cliente, câmera ou combo");
            if (client.level == null || client.player == null || client.gameMode == null || client.screen != null
                    || client.getCurrentServer() == null || !ADDRESS.equals(client.getCurrentServer().ip)) return;
            if (!configured) {
                client.options.pauseOnLostFocus = false;
                client.options.graphicsMode().set(GraphicsStatus.FABULOUS);
                client.options.particles().set(ParticleStatus.ALL);
                client.options.framerateLimit().set(60);
                client.options.enableVsync().set(false);
                client.options.guiScale().set(2);
                client.options.gamma().set(0.80);
                client.options.fov().set(WITNESS ? 54 : 77);
                client.options.hideGui = WITNESS;
                client.options.setCameraType(CameraType.FIRST_PERSON);
                client.getTutorial().setStep(TutorialSteps.NONE);
                client.levelRenderer.allChanged();
                if (!WITNESS) selectSlot(client, 0);
                configured = true;
            }
            client.getToasts().clear();
            long now = client.level.getGameTime();
            // Keep validating after the peer exits following the cancellation pass.
            if (!started) {
                var peer = client.level.players().stream()
                        .filter(player -> player.getScoreboardName().equals(PEER)).findFirst();
                if (peer.isEmpty()) return;
                peerDistance = client.player.distanceTo(peer.get());
                if (peerDistance < 35 || peerDistance > 39) return;
                if (++settled == 40) shot("00-repouso");
                if (settled < 78) return;
                if (!WITNESS) {
                    require(client.player.getMainHandItem().is(VfxLab.COPPER_FLAME.get()), "espada ausente na mão");
                    client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
                }
                started = true;
            }
            ComboVisuals.Run first = ComboVisuals.runs().stream().filter(run -> {
                ComboCue charge = run.cue(ComboCue.Phase.CHARGE);
                return charge != null && (execution == null || charge.execution().equals(execution));
            }).findFirst().orElse(null);
            if (first != null) {
                ComboCue charge = first.cue(ComboCue.Phase.CHARGE);
                ComboCue sweep = first.cue(ComboCue.Phase.SWEEP);
                ComboCue back = first.cue(ComboCue.Phase.RETURN);
                execution = charge.execution();
                if (!chargeShot && now >= charge.tick() + 7) {
                    shot("01-carga");
                    chargeShot = true;
                }
                if (!firstShot && sweep != null && now >= sweep.tick() + 3) {
                    require(sweep.hit() && sweep.tick() - charge.tick() == ComboCue.FIRST, "primeiro impacto fora do contrato");
                    shot("02-corte");
                    firstShot = true;
                }
                if (!secondShot && back != null && now >= back.tick() + 3) {
                    require(back.hit() && back.tick() - charge.tick() == ComboCue.SECOND, "segundo impacto fora do contrato");
                    shot("03-retorno");
                    secondShot = true;
                }
                if (!fadeShot && back != null && now >= back.tick() + 9) {
                    shot("04-dissipacao");
                    fadeShot = true;
                }
                if (!WITNESS && !triedCancel && back != null && now >= back.tick() + 18) {
                    client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
                    triedCancel = true;
                }
            }
            validateCancellation(client, now);
        } catch (RuntimeException error) {
            fail(client, error);
        }
    }

    private static void validateCancellation(Minecraft client, long now) {
        if (!fadeShot || execution == null) return;
        for (ComboVisuals.Run run : ComboVisuals.runs()) {
            ComboCue charge = run.cue(ComboCue.Phase.CHARGE);
            if (charge == null || charge.execution().equals(execution)) continue;
            cancellation = charge.execution();
            if (!WITNESS && !swapped && now >= charge.tick() + 3) {
                selectSlot(client, 1);
                swapped = true;
            }
            ComboCue cancel = run.cue(ComboCue.Phase.CANCEL);
            if (now < charge.tick() + 17) return;
            require(cancel != null && cancel.tick() < charge.tick() + ComboCue.FIRST
                    && run.cue(ComboCue.Phase.SWEEP) == null && run.cue(ComboCue.Phase.RETURN) == null,
                    "a troca de mão não cancelou antes do corte");
            require(written == 5 && CAPTURES.isEmpty(), "PNG de evidência ausente");
            require(client.levelRenderer.getParticlesTarget() != null, "Fabulous não estava ativo");
            VfxLab.LOGGER.info("COPPER PASS role={} execution={} canceled={} distance={} impacts=2 captures={} fabulous=true bloomMaskSamples={}",
                    PREFIX, execution, cancellation, String.format(Locale.ROOT, "%.2f", peerDistance), written, maskSamples);
            done = true;
            client.stop();
            return;
        }
    }

    private static void shot(String name) {
        Minecraft.getInstance().gui.getChat().clearMessages(false);
        CAPTURES.add(PREFIX + name + ".png");
    }

    private static void selectSlot(Minecraft client, int slot) {
        client.player.getInventory().selected = slot;
        client.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
    }

    @SubscribeEvent
    static void frame(RenderFrameEvent.Post event) {
        if (!ENABLED || done || CAPTURES.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        try (var png = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            String name = CAPTURES.removeFirst();
            if (name.endsWith("02-corte.png")) checkBloom();
            if (!WITNESS) checkHud(png, client, name);
            Files.createDirectories(OUT);
            Path target = OUT.resolve(name);
            png.writeToFile(target);
            written++;
            VfxLab.LOGGER.info("COPPER CAPTURE {} size={}x{} tick={}", target, png.getWidth(), png.getHeight(),
                    client.level.getGameTime());
        } catch (IOException | RuntimeException error) {
            fail(client, error);
        }
    }

    private static void checkHud(NativeImage image, Minecraft client, String name) {
        if (!name.endsWith("01-carga.png") && !name.endsWith("02-corte.png") && !name.endsWith("03-retorno.png")) return;
        var window = client.getWindow();
        int center = window.getGuiScaledWidth() / 2;
        int top = window.getGuiScaledHeight() - 60;
        double scale = window.getGuiScale();
        if (name.endsWith("01-carga.png")) {
            require(rgbAt(image, scale, center - 35, top + 8) == 0xdd7c47
                    && rgbAt(image, scale, center + 30, top + 8) == 0x503844, "arco de carga não apareceu parcial");
            return;
        }
        int first = rgbAt(image, scale, center - 10, top + 16);
        int second = rgbAt(image, scale, center + 10, top + 16);
        require(first == 0x84f8f3, "a primeira marca do HUD não confirmou o acerto");
        require(second == (name.endsWith("03-retorno.png") ? 0x84f8f3 : 0x392536),
                "a segunda marca do HUD acendeu no momento errado");
    }

    private static int rgbAt(NativeImage image, double scale, int x, int y) {
        int pixel = image.getPixelRGBA((int) ((x + 0.5) * scale), (int) ((y + 0.5) * scale));
        return Integer.reverseBytes(pixel) >>> 8;
    }

    private static void checkBloom() {
        var target = EclipseBloom.maskTarget();
        require(target != null && EclipseBloom.frames() > 0, "o passe de bloom não compôs o quadro");
        try (NativeImage glow = Screenshot.takeScreenshot(target)) {
            for (int y = 0; y < glow.getHeight(); y += 4) {
                for (int x = 0; x < glow.getWidth(); x += 4) {
                    int pixel = glow.getPixelRGBA(x, y);
                    if ((pixel & 255) + (pixel >>> 8 & 255) + (pixel >>> 16 & 255) > 24) maskSamples++;
                }
            }
        }
        require(maskSamples >= (WITNESS ? 6 : 70), "máscara de bloom vazia ou quase invisível");
    }

    private static void require(boolean condition, String details) {
        if (!condition) throw new IllegalStateException(details);
    }

    private static void fail(Minecraft client, Exception error) {
        done = true;
        VfxLab.LOGGER.error("COPPER FAIL role={}", PREFIX, error);
        client.stop();
    }
}
