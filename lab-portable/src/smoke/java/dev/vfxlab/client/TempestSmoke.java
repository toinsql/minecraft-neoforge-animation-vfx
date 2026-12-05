package dev.vfxlab.client;

import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
final class TempestSmoke {
    private static final String ROLE = System.getProperty("vfxlab.tempestCamera", "");
    private static final CameraView FIRST = new CameraView("TempestActor", "primeira-pessoa", 94, null, 0, 0);
    private static final CameraView CLOSE = new CameraView("TempestPose", "pose", 57, new Vec3(8.25, -53.5, -1.5), 106, 5);
    private static final CameraView WIDE = new CameraView("TempestWitness", "distante", 50, new Vec3(13.5, -48, -40.5), 17, 2);
    private static final List<CameraView> VIEWS = List.of(FIRST, CLOSE, WIDE);
    private static final CameraView ORIGINAL = ROLE.equals(WIDE.role()) ? WIDE : ROLE.equals(CLOSE.role()) ? CLOSE : FIRST;
    private static final boolean OBSERVER = ORIGINAL != FIRST;
    private static final boolean FULL = Boolean.getBoolean("vfxlab.tempestFrames");
    private static final boolean SINGLE = FULL && !OBSERVER && Boolean.getBoolean("vfxlab.tempestSingleClient");
    private static final boolean BENCHMARK = Boolean.getBoolean("vfxlab.tempestBenchmark");
    private static final boolean MISS_SECOND = FULL && Boolean.getBoolean("vfxlab.tempestHudMiss");
    private static final boolean LEFT_HAND = FULL && Boolean.getBoolean("vfxlab.tempestLeftHand");
    private static final String ADDRESS = "127.0.0.1:" + (FULL ? System.getProperty("vfxlab.tempestReviewPort", "25581") : "25580");
    private static final int LAST_TICK = ComboCue.FINALE + ComboCue.FINALE_LIFE;
    private static final List<Integer> SAMPLES = java.util.stream.IntStream.rangeClosed(0, LAST_TICK * 4)
            .filter(q -> q % 4 == 0 || isFast(q / 4)).boxed().toList();
    private static final Path OUT = Path.of(System.getProperty("vfxlab.tempestCaptures", "screenshots"));
    private static final Set<String> TAKEN = new LinkedHashSet<>();
    private static final Shot[] SHOTS = {
            new Shot(8, "01-carga"), new Shot(15, "02-corte"), new Shot(29, "03-reversao"),
            new Shot(43, "04-descida"), new Shot(53, "05-compressao"), new Shot(64, "06-erupcao"),
            new Shot(75, "07-dominio"), new Shot(101, "08-dissipacao")
    };
    private static final double[] FRAME_MILLIS = new double[180];
    private static final String[] MODES = {"off", "emissive", "bloom"};

    private static boolean configured, cast, finished, replayFinished;
    private static long deadline, camerasReadyAt;
    private static int settled, written, maskSamples, joinedWakeFrames;
    private static int nextFrame, viewIndex, configuredView = -1, warmupFrames;
    private static float castYaw;
    private static UUID execution;
    private static double distance;
    private static String pending;
    private static long startTick = Long.MIN_VALUE;
    private static ComboCue replayCue;
    private static ComboVisuals.Run replayRun;
    private static ComboCue benchmarkCue;
    private static int benchmarkMode, benchmarkFrames;
    private static long priorFrame;

    private TempestSmoke() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (ROLE.isBlank() || finished) return;
        Minecraft client = Minecraft.getInstance();
        if (deadline == 0) deadline = System.nanoTime() + (FULL ? 320_000_000_000L : 165_000_000_000L);
        try {
            require(System.nanoTime() < deadline, "tempo esgotado no cliente");
            if (client.player == null || client.level == null || client.gameMode == null || client.screen != null
                    || client.getCurrentServer() == null || !client.getCurrentServer().ip.equals(ADDRESS)) return;
            if (!configured) configure(client);
            client.getToasts().clear();
            if (FULL && replayCue != null) {
                if (replayFinished && !OBSERVER && client.getConnection().getPlayerInfo(WIDE.role()) == null
                        && client.getConnection().getPlayerInfo(CLOSE.role()) == null) {
                    finished = true;
                    client.stop();
                }
                return;
            }
            if (benchmarkCue != null || !cast && !startCast(client)) return;
            for (ComboVisuals.Run run : ComboVisuals.runs()) {
                ComboCue start = run.cue(ComboCue.Phase.TEMPEST);
                if (start == null) continue;
                execution = start.execution();
                startTick = start.tick();
                long age = client.level.getGameTime() - start.tick();
                if (BENCHMARK) {
                    if (age >= 45) client.player.setXRot(-14);
                    if (run.cue(ComboCue.Phase.FINALE) != null) {
                        verifyBeats(client, run, start);
                        require(client.levelRenderer.getParticlesTarget() != null, "alvo Fabulous ausente");
                        beginBenchmark(client, run);
                        VfxLab.LOGGER.info("TEMPEST benchmark ready execution={} graphics=Fabulous", execution);
                    }
                    return;
                }
                if (FULL) {
                    if (MISS_SECOND && !OBSERVER && run.cue(ComboCue.Phase.SWEEP) != null) {
                        client.player.setYRot(run.cue(ComboCue.Phase.RETURN) == null ? castYaw + 90 : castYaw);
                    }
                    if (run.cue(ComboCue.Phase.FINALE) == null) return;
                    verifyBeats(client, run, start);
                    replayCue = start;
                    replayRun = run;
                    client.gui.getChat().clearMessages(false);
                    ComboVisuals.reviewTime = (double) startTick;
                    return;
                }
                if (!OBSERVER && age >= 45) client.player.setXRot(-14);
                for (Shot shot : SHOTS) {
                    if (age >= shot.age() && pending == null && !TAKEN.contains(shot.name())) {
                        require(age <= shot.age() + 2, "captura perdeu a fase " + shot.name() + " age=" + age);
                        capture(client, shot.name());
                    }
                }
                if (age < 106) return;
                verifyBeats(client, run, start);
                require(written == 9 && maskSamples > 15 && client.levelRenderer.getParticlesTarget() != null,
                        "ficou faltando captura, máscara ou alvo Fabulous");
                VfxLab.LOGGER.info("TEMPEST PASS role={} execution={} distance={} hits=3 finale=1 shots={} mask={}",
                        ROLE, execution, distance, written, maskSamples);
                if (OBSERVER) {
                    finished = true;
                    client.stop();
                } else beginBenchmark(client, run);
                return;
            }
        } catch (RuntimeException error) {
            fail(client, error);
        }
    }

    private static void configure(Minecraft client) {
        client.options.pauseOnLostFocus = false;
        client.options.graphicsMode().set(GraphicsStatus.FABULOUS);
        client.options.enableVsync().set(false);
        client.options.framerateLimit().set(FULL ? 32 : 60);
        if (FULL) client.options.renderDistance().set(5);
        client.options.guiScale().set(2);
        client.options.gamma().set(0.80);
        client.options.screenEffectScale().set(1.0);
        client.options.damageTiltStrength().set(1.0);
        client.options.fovEffectScale().set(1.0);
        client.options.fov().set(ORIGINAL.fov());
        client.options.hideGui = OBSERVER;
        client.getTutorial().setStep(TutorialSteps.NONE);
        client.levelRenderer.allChanged();
        if (!OBSERVER) {
            client.options.mainHand().set(LEFT_HAND ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
            client.options.broadcastOptions();
            client.player.getInventory().selected = 0;
            client.getConnection().send(new ServerboundSetCarriedItemPacket(0));
        }
        configured = true;
    }

    private static boolean startCast(Minecraft client) {
        if (OBSERVER) {
            var actor = client.level.players().stream().filter(p -> p.getScoreboardName().equals(FIRST.role())).findFirst();
            if (actor.isEmpty()) return false;
            distance = client.player.distanceTo(actor.get());
            if (ORIGINAL == CLOSE ? distance < 4 || distance > 7 : distance < 35 || distance > 39) return false;
        } else {
            if (!BENCHMARK && !SINGLE && (client.getConnection().getPlayerInfo(WIDE.role()) == null
                    || FULL && client.getConnection().getPlayerInfo(CLOSE.role()) == null)) return false;
            distance = client.player.position().distanceTo(WIDE.feet());
        }
        if (FULL && camerasReadyAt == 0) camerasReadyAt = System.nanoTime();
        if (++settled == 30 && !FULL && !BENCHMARK) capture(client, "00-repouso");
        if (settled < (FULL ? 28 : 72)) return false;
        if (FULL && System.nanoTime() - camerasReadyAt < 5_000_000_000L) return false;
        if (!OBSERVER) {
            require(client.player.getMainHandItem().is(VfxLab.STORM_HEART.get()), "catalisador ausente");
            castYaw = client.player.getYRot();
            client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        }
        cast = true;
        return true;
    }

    private static void beginBenchmark(Minecraft client, ComboVisuals.Run run) {
        benchmarkCue = run.cue(ComboCue.Phase.FINALE);
        client.options.framerateLimit().set(260);
    }

    private static void verifyBeats(Minecraft client, ComboVisuals.Run run, ComboCue start) {
        require(start.leftHanded() == LEFT_HAND, "mão dominante divergente na entrada");
        var actor = client.level.getEntity(start.actorId());
        require(actor instanceof AbstractClientPlayer player && player.getMainArm() == (LEFT_HAND ? HumanoidArm.LEFT : HumanoidArm.RIGHT),
                "o modelo do ator tem mão dominante diferente da pista");
        VfxLab.LOGGER.info("TEMPEST handedness execution={} leftHanded={}", execution, start.leftHanded());
        expect(run, start, ComboCue.Phase.SWEEP, ComboCue.FIRST, true);
        expect(run, start, ComboCue.Phase.RETURN, ComboCue.SECOND, !MISS_SECOND);
        expect(run, start, ComboCue.Phase.CRUSH, ComboCue.THIRD, true);
        expect(run, start, ComboCue.Phase.FOCUS, ComboCue.FOCUS, false);
        expect(run, start, ComboCue.Phase.FINALE, ComboCue.FINALE, true);
        require(run.cue(ComboCue.Phase.FOCUS).contact().equals(run.cue(ComboCue.Phase.FINALE).contact()),
                "o finalizador moveu a âncora");
    }

    private static void expect(ComboVisuals.Run run, ComboCue start, ComboCue.Phase phase, int age, boolean hit) {
        ComboCue beat = run.cue(phase);
        require(beat != null && beat.tick() - start.tick() == age && beat.hit() == hit
                && beat.leftHanded() == start.leftHanded(), "fase divergente: " + phase);
        VfxLab.LOGGER.info("TEMPEST beat execution={} phase={} age={} hit={}", execution, phase, age, hit);
    }

    private static void capture(Minecraft client, String name) {
        client.gui.getChat().clearMessages(false);
        TAKEN.add(name);
        pending = name;
    }

    @SubscribeEvent
    static void replayPose(RenderFrameEvent.Pre event) {
        if (!FULL || replayCue == null || finished || replayFinished) return;
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        if (SINGLE && viewIndex != configuredView) setReviewCamera(client, view());
        int quarter = SAMPLES.get(nextFrame);
        float sample = quarter / 4F;
        ComboVisuals.reviewTime = startTick + (double) sample;
        if (!(client.level.getEntity(replayCue.actorId()) instanceof AbstractClientPlayer actor)) {
            fail(client, new IllegalStateException("Ator fora do rastreamento no replay"));
            return;
        }
        if (sample < 99) PlayerPoses.sampleStorm(actor, replayCue, sample,
                event.getPartialTick().getGameTimeDeltaPartialTick(false));
        else PlayerPoses.stop(actor);
        if (warmupFrames > 0) {
            warmupFrames--;
            return;
        }
        String suffix = quarter % 4 == 0 ? "" : "-p" + (quarter % 4 * 25);
        pending = String.format(Locale.ROOT, "%03d", quarter / 4) + suffix;
    }

    private static CameraView view() {
        return SINGLE ? VIEWS.get(viewIndex) : ORIGINAL;
    }

    private static void setReviewCamera(Minecraft client, CameraView view) {
        client.options.setCameraType(CameraType.FIRST_PERSON);
        client.options.fov().set(view.fov());
        client.options.hideGui = view != FIRST;
        if (view == FIRST) {
            client.setCameraEntity(client.player);
        } else {
            // The proxy supplies a viewpoint without joining the world's entity list.
            var camera = new RemotePlayer(client.level, client.player.getGameProfile());
            camera.moveTo(view.feet(), view.yaw(), view.pitch());
            camera.setOldPosAndRot();
            camera.setYHeadRot(view.yaw());
            camera.yHeadRotO = view.yaw();
            require(Math.abs(Mth.wrapDegrees(camera.getViewYRot(1) - view.yaw())) < 0.01,
                    "a câmera não assumiu a direção da tomada " + view.folder());
            client.setCameraEntity(camera);
        }
        configuredView = viewIndex;
        warmupFrames = view == FIRST ? 0 : 12;
    }

    @SubscribeEvent
    static void frame(RenderFrameEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (benchmarkCue != null && !finished) {
            benchmarkFrame(client);
            return;
        }
        if (finished || pending == null) return;
        CameraView view = view();
        try (var png = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            if (FULL) measurePose(client, view, event.getPartialTick().getGameTimeDeltaPartialTick(false));
            Path folder = FULL ? OUT.resolve(view.folder()) : OUT;
            Files.createDirectories(folder);
            png.writeToFile(folder.resolve((FULL ? "" : view.folder() + "-") + pending + ".png"));
            if (pending.equals(FULL ? "075" : "07-dominio")) verifyDomain(client, view, png);
            written++;
            if (FULL && ++nextFrame >= SAMPLES.size()) finishView(client, view);
            pending = null;
        } catch (IOException | RuntimeException error) {
            fail(client, error);
        }
    }

    private static void measurePose(Minecraft client, CameraView view, float partial) {
        double sample = SAMPLES.get(nextFrame) / 4.0;
        if (replayRun.blade.sectionsAt(sample, view == FIRST) > 0) joinedWakeFrames++;
        if (MISS_SECOND && view == FIRST && sample == 59) {
            float yaw = client.player.getViewYRot(partial);
            float body = Mth.rotLerp(partial, client.player.yBodyRotO, client.player.yBodyRot);
            VfxLab.LOGGER.info("TEMPEST release framing execution={} age={} viewYaw={} bodyYaw={} offset={}",
                    execution, sample, yaw, body, Mth.wrapDegrees(body - yaw));
        }
        if (view == CLOSE && sample >= 36 && sample <= 43) {
            VfxLab.LOGGER.info("TEMPEST tip execution={} age={} y={}", execution, sample,
                    replayRun.blade.tipHeightAt(sample));
        }
    }

    private static void verifyDomain(Minecraft client, CameraView view, com.mojang.blaze3d.platform.NativeImage png) {
        require(EclipseBloom.maskTarget() != null && EclipseBloom.frames() > 0, "bloom ausente");
        try (var mask = Screenshot.takeScreenshot(EclipseBloom.maskTarget())) {
            for (int y = 0; y < mask.getHeight(); y += 4) {
                for (int x = 0; x < mask.getWidth(); x += 4) {
                    if ((mask.getPixelRGBA(x, y) & 0xffffff) != 0) maskSamples++;
                }
            }
        }
        if (view != FIRST) return;
        double scale = client.getWindow().getGuiScale();
        int x = client.getWindow().getGuiScaledWidth() / 2;
        int y = client.getWindow().getGuiScaledHeight() - 59;
        for (int offset : new int[]{-23, 0, 23}) {
            int pixel = png.getPixelRGBA((int)((x + offset + 0.5) * scale), (int)((y + 0.5) * scale));
            int expected = MISS_SECOND && offset == 0 ? 0xf2b5a1 : 0xf3ffff;
            require(Integer.reverseBytes(pixel) >>> 8 == expected, "marca de golpe incorreta no HUD");
        }
    }

    private static void finishView(Minecraft client, CameraView view) {
        require(written == SAMPLES.size() && maskSamples > 15, "faltou quadro ou bloom no replay");
        VfxLab.LOGGER.info("TEMPEST blade role={} execution={} joinedFrames={}", view.role(), execution, joinedWakeFrames);
        require(joinedWakeFrames >= 18, "trilha da lâmina sumiu na janela de descida em " + view.folder());
        double cameraDistance = SINGLE && view.feet() != null ? client.player.position().distanceTo(view.feet()) : distance;
        VfxLab.LOGGER.info("TEMPEST REPLAY PASS role={} execution={} distance={} shots={} mask={}",
                view.role(), execution, cameraDistance, written, maskSamples);
        if (SINGLE && viewIndex + 1 < VIEWS.size()) {
            viewIndex++;
            nextFrame = written = maskSamples = joinedWakeFrames = 0;
            return;
        }
        ComboVisuals.reviewTime = null;
        replayFinished = true;
        if (SINGLE) {
            VfxLab.LOGGER.info("TEMPEST single-client execution={} views={}", execution, VIEWS.size());
            setReviewCamera(client, FIRST);
        }
        if (SINGLE || OBSERVER) {
            finished = true;
            client.stop();
        }
    }

    private static boolean isFast(int tick) {
        return (tick >= 10 && tick <= 15) || (tick >= 24 && tick <= 29)
                || (tick >= 37 && tick <= 65);
    }

    @SubscribeEvent
    static void benchmarkWorld(RenderLevelStageEvent event) {
        if (benchmarkCue == null || finished || benchmarkMode == 0
                || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.level.getGameTime() < benchmarkCue.tick() + 65) return;
        boolean wasEnabled = EclipseBloom.enabled;
        EclipseBloom.enabled = benchmarkMode == 2;
        try {
            TempestVisuals.draw(event, event.getCamera().getPosition(),
                    List.of(new TempestVisuals.Frame(benchmarkCue, 17, true)));
        } finally {
            EclipseBloom.enabled = wasEnabled;
        }
    }

    private static void benchmarkFrame(Minecraft client) {
        if (client.level == null || client.level.getGameTime() < benchmarkCue.tick() + 65) return;
        long now = System.nanoTime();
        if (benchmarkFrames >= 45) FRAME_MILLIS[benchmarkFrames - 45] = (now - priorFrame) / 1_000_000.0;
        priorFrame = now;
        if (++benchmarkFrames < FRAME_MILLIS.length + 45) return;
        Arrays.sort(FRAME_MILLIS);
        double p95 = FRAME_MILLIS[(int)Math.ceil(FRAME_MILLIS.length * 0.95) - 1];
        VfxLab.LOGGER.info("TEMPEST p95 mode={} ms={} frames={} radius=10.4", MODES[benchmarkMode],
                String.format(Locale.ROOT, "%.2f", p95), FRAME_MILLIS.length);
        benchmarkFrames = 0;
        if (++benchmarkMode < MODES.length) return;
        finished = true;
        client.stop();
    }

    private static void fail(Minecraft client, Exception error) {
        if (SINGLE && client.player != null) setReviewCamera(client, FIRST);
        ComboVisuals.reviewTime = null;
        finished = true;
        VfxLab.LOGGER.error("TEMPEST FAIL role={}", ROLE, error);
        client.stop();
    }

    private static void require(boolean valid, String details) {
        if (!valid) throw new IllegalStateException(details);
    }

    private record Shot(int age, String name) {}
    private record CameraView(String role, String folder, int fov, Vec3 feet, float yaw, float pitch) {}
}
