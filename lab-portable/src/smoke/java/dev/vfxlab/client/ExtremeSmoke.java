package dev.vfxlab.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import dev.vfxlab.AbilityCue;
import dev.vfxlab.EffectTimeline;
import dev.vfxlab.VfxLab;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CameraType;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
public final class ExtremeSmoke {
    private static final boolean ENABLED = Boolean.getBoolean("vfxlab.qaExtreme");
    private static final String ADDRESS = "127.0.0.1:25578";
    private static final String VIEW = "tp @s 0.5 -52 -18.5 0 -9";
    private static final int ACTORS = 24;
    private static final long SECOND = 1_000_000_000L;
    private static final Path CAPTURES = Path.of("screenshots");
    private static final List<Double> FRAMES = new ArrayList<>();
    private static final List<RemotePlayer> CASTERS = new ArrayList<>();
    private static Phase phase = Phase.CONNECT;
    private static int ticks;
    private static long deadline;
    private static long openMask, mossStart, bloomStart, benchStart, lastFrame;
    private static boolean compare, pairDone, captureThirdPerson, captureStress, captureDaylight;
    private static NativeImage beforeBloom;
    private static CompletableFuture<Void> reload;

    private enum Phase {
        CONNECT, OPEN, WALL, MINIMAL, BENCH_OFF, BENCH_EMISSIVE, BENCH_ON, RELOAD, AFTER_RELOAD,
        NETHER, OVERWORLD, RECONNECT, FINAL_CAST, DONE
    }

    private ExtremeSmoke() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!ENABLED || phase == Phase.DONE) return;
        Minecraft client = Minecraft.getInstance();
        if (deadline == 0) deadline = System.nanoTime() + 240 * SECOND;
        try {
            require(System.nanoTime() < deadline, "timeout in " + phase);
            if (phase == Phase.RECONNECT && client.level == null && ++ticks == 10) connect(client);
            if (client.player == null || client.level == null || client.getCurrentServer() == null
                    || !ADDRESS.equals(client.getCurrentServer().ip)) return;
            if (client.screen != null && phase != Phase.RELOAD) return;
            ticks++;
            switch (phase) {
                case CONNECT -> {
                    if (ticks != 28) return;
                    client.options.pauseOnLostFocus = false;
                    client.options.enableVsync().set(false);
                    client.options.framerateLimit().set(260);
                    client.options.graphicsMode().set(GraphicsStatus.FABULOUS);
                    client.levelRenderer.allChanged();
                    client.options.fov().set(84);
                    client.options.hideGui = true;
                    client.options.particles().set(ParticleStatus.ALL);
                    command(client, "time set midnight");
                    command(client, VIEW);
                    begin(Phase.OPEN);
                }
                case OPEN -> {
                    if (ticks == 18) command(client, "vfxlab eclipse");
                    if (ticks == 77) compare = true;
                    if (ticks == 83) {
                        require(pairDone, "bloom failed to add light to the exact same rendered frame");
                        require(client.levelRenderer.getParticlesTarget() != null
                                && client.options.graphicsMode().get() == GraphicsStatus.FABULOUS,
                                "actual Fabulous targets missing");
                        client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    }
                    if (ticks == 91) captureThirdPerson = true;
                    if (ticks == 104) {
                        require(!captureThirdPerson, "third-person capture did not render");
                        client.options.setCameraType(CameraType.FIRST_PERSON);
                        command(client, "tp @s 0.5 -52 -30.5 0 -9");
                        begin(Phase.WALL);
                    }
                }
                case WALL -> {
                    if (ticks != 12) return;
                    long hidden = maskPixels();
                    require(openMask >= 400 && hidden <= openMask / 20, "opaque wall leaked: " + hidden + "/" + openMask);
                    pass("occlusion openMaskPixels=" + openMask + " hiddenMaskPixels=" + hidden);
                    client.options.particles().set(ParticleStatus.MINIMAL);
                    mossStart = WorldEffects.mossEmissions();
                    command(client, "tp @s -6.5 -54 -4.5 0 -9");
                    begin(Phase.MINIMAL);
                }
                case MINIMAL -> {
                    if (ticks == 45) {
                        require(WorldEffects.mossEmissions() == mossStart, "minimal particles emitted moss");
                        client.options.particles().set(ParticleStatus.ALL);
                    }
                    if (ticks == 86) {
                        long emitted = WorldEffects.mossEmissions() - mossStart;
                        require(emitted > 0, "moss did not resume with all particles");
                        pass("minimal mossEmissions=0 allMossEmissions=" + emitted);
                        command(client, VIEW);
                        client.options.particles().set(ParticleStatus.MINIMAL);
                        beginBench(Phase.BENCH_OFF);
                    }
                }
                case BENCH_OFF, BENCH_EMISSIVE, BENCH_ON -> benchmark(client);
                case RELOAD -> {
                    if (ticks == 2) command(client, "vfxlab eclipse");
                    if (ticks == 56) {
                        require(WorldEffects.activeCount() == 1 && EclipseBloom.maskTarget() != null,
                                "nothing live before resource reload");
                        reload = client.reloadResourcePacks();
                    }
                    if (reload != null && reload.isDone()) {
                        reload.join();
                        require(WorldEffects.activeCount() == 0 && EclipseBloom.maskTarget() == null,
                                "resource reload retained instances or targets");
                        pass("resource reload released active effect and GPU targets");
                        bloomStart = EclipseBloom.frames();
                        begin(Phase.AFTER_RELOAD);
                    }
                }
                case AFTER_RELOAD -> {
                    if (ticks == 2) command(client, "vfxlab eclipse");
                    if (ticks == 56) {
                        require(EclipseBloom.frames() > bloomStart && WorldEffects.activeCount() == 1,
                                "fresh bloom failed after reloading shaders");
                        pass("resource reload rebuilt shaders and emitted bloom");
                        command(client, "execute in minecraft:the_nether run tp @s 0.5 105 0.5 0 0");
                        begin(Phase.NETHER);
                    }
                }
                case NETHER -> {
                    if (!client.level.dimension().equals(Level.NETHER)) return;
                    require(WorldEffects.activeCount() == 0 && EclipseBloom.maskTarget() == null,
                            "dimension retained active effect or GPU targets");
                    pass("dimension change cleared active effect and GPU targets");
                    command(client, "execute in minecraft:overworld run " + VIEW);
                    begin(Phase.OVERWORLD);
                }
                case OVERWORLD -> {
                    if (!client.level.dimension().equals(Level.OVERWORLD)) return;
                    require(WorldEffects.activeCount() == 0, "stale eclipse returned from Nether");
                    client.disconnect(new TitleScreen());
                    begin(Phase.RECONNECT);
                }
                case RECONNECT -> {
                    require(WorldEffects.activeCount() == 0, "reconnect retained old actions");
                    pass("reconnect clean to dedicated server");
                    command(client, VIEW);
                    bloomStart = EclipseBloom.frames();
                    begin(Phase.FINAL_CAST);
                }
                case FINAL_CAST -> {
                    if (ticks == 6) command(client, "time set noon");
                    if (ticks == 18) command(client, "vfxlab eclipse");
                    if (ticks == 68) client.getWindow().setWindowed(1024, 576);
                    if (ticks == 85) {
                        require(EclipseBloom.frames() > bloomStart && WorldEffects.activeCount() == 1,
                                "cast failed after reconnect");
                        var main = client.getMainRenderTarget();
                        var mask = EclipseBloom.maskTarget();
                        require(main.width >= 1024 && mask != null && main.width == mask.width
                                && main.height == mask.height, "bloom target did not resize with the framebuffer");
                        captureDaylight = true;
                        pass("cast after reconnect rendered with resized mask " + mask.width + "x" + mask.height);
                    }
                    if (ticks == 175) {
                        require(WorldEffects.activeCount() == 0 && WorldEffects.renderedEclipses() == 0 && !captureDaylight,
                                "expired eclipse remained visible");
                        pass("expired effect no longer renders");
                        VfxLab.LOGGER.info("EXTREME PASS suite");
                        begin(Phase.DONE);
                        client.stop();
                    }
                }
                case DONE -> { }
            }
        } catch (RuntimeException error) {
            fail(client, error);
        }
    }

    private static void beginBench(Phase next) {
        WorldEffects.reload();
        WorldEffects.resetPeaks();
        WorldEffects.enabled = next != Phase.BENCH_OFF;
        EclipseBloom.enabled = next == Phase.BENCH_ON;
        FRAMES.clear();
        benchStart = 0;
        lastFrame = 0;
        begin(next);
    }

    private static void benchmark(Minecraft client) {
        if (CASTERS.isEmpty()) {
            for (int i = 0; i < ACTORS; i++) {
                var caster = new RemotePlayer(client.level,
                        new GameProfile(new UUID(41L, i + 1L), "QaCaster" + i));
                caster.setId(-900 - i);
                caster.moveTo(i % 5 * 1.6 - 3.2, -54.0, -2.0 + i / 5 * 2.4, 0, 0);
                caster.setInvisible(true);
                client.level.addEntity(caster);
                CASTERS.add(caster);
            }
        }
        if (ticks % 112 == 15) {
            WorldEffects.reload();
            for (int i = 0; i < CASTERS.size(); i++) {
                RemotePlayer caster = CASTERS.get(i);
                long now = client.level.getGameTime();
                long wave = ticks / 112;
                Vec3 target = new Vec3(i % 5 * 3.0 - 6, -53.9, 2 + i / 5 * 3.1);
                var cue = new AbilityCue(EffectTimeline.ECLIPSE, caster.getUUID(), caster.getId(),
                        new UUID(71 + phase.ordinal() * 10 + wave, i + 1), Level.OVERWORLD.location(),
                        now - 45, 81L + i, target.add(0, 1, -14), target);
                WorldEffects.receive(cue);
                WorldEffects.receive(cue);
            }
            require(WorldEffects.activeCount() == (WorldEffects.enabled ? 16 : 0), "24 doubled casts exceeded the cap");
        }
        if (ticks == 28 && phase == Phase.BENCH_ON) captureStress = true;
        if (ticks == 34) benchStart = System.nanoTime();
        if (benchStart == 0 || System.nanoTime() - benchStart < 12 * SECOND) return;
        require(FRAMES.size() >= 80, "too few rendered benchmark frames");
        FRAMES.sort(Double::compareTo);
        String mode = switch (phase) {
            case BENCH_OFF -> "OFF";
            case BENCH_EMISSIVE -> "EMISSIVE";
            default -> "BLOOM";
        };
        pass(String.format(Locale.ROOT,
                "stress %s frames=%d p50=%.2fms p95=%.2fms framebuffer=%dx%d graphics=%s %s bloomSourceCap=%d",
                mode, FRAMES.size(), percentile(0.50), percentile(0.95), client.getMainRenderTarget().width,
                client.getMainRenderTarget().height, client.options.graphicsMode().get(), WorldEffects.peaks(),
                EclipseBloom.peakSources()));
        if (phase == Phase.BENCH_OFF) {
            beginBench(Phase.BENCH_EMISSIVE);
        } else if (phase == Phase.BENCH_EMISSIVE) {
            require(EclipseBloom.peakSources() == 0, "benchmark without bloom used its GPU passes");
            beginBench(Phase.BENCH_ON);
        } else {
            require(EclipseBloom.peakSources() == 4 && !captureStress, "detail or capture did not hit the intended cap");
            WorldEffects.reload();
            for (RemotePlayer caster : CASTERS) client.level.removeEntity(caster.getId(), Entity.RemovalReason.DISCARDED);
            CASTERS.clear();
            begin(Phase.RELOAD);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void beforeLevelComposite(RenderLevelStageEvent event) {
        if (!ENABLED || !compare || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        beforeBloom = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void afterLevelComposite(RenderLevelStageEvent event) {
        if (beforeBloom == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        var client = Minecraft.getInstance();
        try (NativeImage before = beforeBloom; NativeImage after = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            beforeBloom = null;
            compare = false;
            Files.createDirectories(CAPTURES);
            long raised = 0, darker = 0;
            for (int y = 0; y < before.getHeight(); y++) {
                for (int x = 0; x < before.getWidth(); x++) {
                    int delta = energy(after.getPixelRGBA(x, y)) - energy(before.getPixelRGBA(x, y));
                    if (delta > 9) raised++;
                    if (delta < -3) darker++;
                }
            }
            openMask = maskPixels();
            require(raised >= 500 && darker == 0, "composite light test raised=" + raised + " darker=" + darker);
            before.writeToFile(CAPTURES.resolve("eclipse-emissive.png"));
            after.writeToFile(CAPTURES.resolve("eclipse-bloom.png"));
            pairDone = true;
            pass("exact frame additive bloom pixelsRaised=" + raised + " pixelsDarkened=" + darker);
        } catch (IOException | RuntimeException error) {
            fail(client, error);
        }
    }

    @SubscribeEvent
    static void endFrame(RenderFrameEvent.Post event) {
        if (!ENABLED || phase == Phase.DONE) return;
        if (benchStart != 0 && (phase == Phase.BENCH_ON || phase == Phase.BENCH_EMISSIVE || phase == Phase.BENCH_OFF)) {
            long now = System.nanoTime();
            if (lastFrame != 0) FRAMES.add((now - lastFrame) / 1_000_000.0);
            lastFrame = now;
        }
        var client = Minecraft.getInstance();
        if (client.level == null) return;
        try {
            if (captureThirdPerson) {
                require(WorldEffects.renderedEclipses() == 1, "third person lost the effect");
                capture(client, "eclipse-third-person.png");
                captureThirdPerson = false;
                pass("Fabulous third person captured with active PAL cast");
            }
            if (captureStress) {
                require(WorldEffects.renderedEclipses() == 16, "16 cast burst not in frustum");
                capture(client, "eclipse-stress.png");
                captureStress = false;
                pass("24 casts and 24 duplicates produced 16 visible cues, four detailed");
            }
            if (captureDaylight) {
                require(WorldEffects.renderedEclipses() == 1 && maskPixels() >= 400, "daylight lost the eclipse");
                capture(client, "eclipse-daylight.png");
                captureDaylight = false;
                pass("Fabulous daylight and larger framebuffer captured");
            }
        } catch (IOException | RuntimeException error) {
            fail(client, error);
        }
    }

    private static void capture(Minecraft client, String name) throws IOException {
        try (NativeImage frame = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            Files.createDirectories(CAPTURES);
            frame.writeToFile(CAPTURES.resolve(name));
        }
    }

    private static long maskPixels() {
        var target = EclipseBloom.maskTarget();
        if (target == null) return 0;
        long visible = 0;
        try (NativeImage image = Screenshot.takeScreenshot(target)) {
            for (int y = 0; y < image.getHeight(); y += 2) {
                for (int x = 0; x < image.getWidth(); x += 2) {
                    if (energy(image.getPixelRGBA(x, y)) > 24) visible++;
                }
            }
        }
        return visible;
    }

    private static int energy(int pixel) {
        return (pixel & 255) + (pixel >>> 8 & 255) + (pixel >>> 16 & 255);
    }

    private static double percentile(double p) {
        return FRAMES.get((int)Math.ceil(p * FRAMES.size()) - 1);
    }

    private static void connect(Minecraft client) {
        var title = new TitleScreen();
        var server = new ServerData("Quartz Extreme", ADDRESS, ServerData.Type.OTHER);
        ConnectScreen.startConnecting(title, client, ServerAddress.parseString(ADDRESS), server, false, null);
    }

    private static void command(Minecraft client, String command) {
        client.getConnection().sendCommand(command);
    }

    private static void begin(Phase next) {
        phase = next;
        ticks = 0;
    }

    private static void pass(String message) {
        VfxLab.LOGGER.info("EXTREME PASS {}", message);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static void fail(Minecraft client, Exception error) {
        VfxLab.LOGGER.error("EXTREME FAIL phase={} ticks={}", phase, ticks, error);
        begin(Phase.DONE);
        client.stop();
    }
}
