package dev.vfxlab.client;

import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
final class ComboVisuals {
    static final int TRAIL_LIFE = 12;
    private static final int ACTIVE_LIMIT = 32;
    private static final double DISTANCE_SQR = 64 * 64;
    private static final LinkedHashMap<UUID, Run> RUNS = new LinkedHashMap<>();
    private static ClientLevel level;
    static Double reviewTime;

    private ComboVisuals() {}

    static void receive(ComboCue cue) {
        ClientLevel current = Minecraft.getInstance().level;
        syncLevel(current);
        if (current == null || !cue.dimension().equals(current.dimension().location())) return;
        long age = current.getGameTime() - cue.tick();
        if (age > ComboCue.SECOND + ComboCue.RELEASE_AGE || age < -20) return;
        if (!RUNS.containsKey(cue.execution()) && RUNS.size() >= ACTIVE_LIMIT) {
            RUNS.remove(RUNS.keySet().iterator().next());
        }
        Run run = RUNS.computeIfAbsent(cue.execution(), key -> new Run());
        if (!run.add(cue)) return;
        ImpactFeedback.playSound(current, cue, age);
        if (current.getEntity(cue.actorId()) instanceof AbstractClientPlayer player
                && player.getUUID().equals(cue.actor())) {
            if (cue.phase() == ComboCue.Phase.CANCEL) PlayerPoses.stop(player);
            else {
                String clip = switch (cue.phase()) {
                    case CHARGE -> "copper_charge";
                    case SWEEP -> "copper_sweep";
                    case RETURN -> "copper_return";
                    default -> null;
                };
                boolean storm = run.cue(ComboCue.Phase.TEMPEST) != null;
                if (clip != null && !storm) {
                    PlayerPoses.play(player, clip, age);
                }
            }
        }
        if (Boolean.getBoolean("vfxlab.qaCopper")) {
            VfxLab.LOGGER.info("COPPER client execution={} actor={} phase={} tick={} hit={}",
                    cue.execution(), cue.actor(), cue.phase(), cue.tick(), cue.hit());
        }
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        syncLevel(Minecraft.getInstance().level);
        if (level == null) return;
        if (reviewTime != null) return;
        RUNS.values().removeIf(run -> level.getGameTime() > run.until);
        for (Run run : RUNS.values()) {
            ComboCue storm = run.cue(ComboCue.Phase.TEMPEST);
            if (storm == null || run.poseStarted || run.cue(ComboCue.Phase.CANCEL) != null) continue;
            long age = level.getGameTime() - storm.tick();
            if (age >= 0 && level.getEntity(storm.actorId()) instanceof AbstractClientPlayer player
                    && player.getUUID().equals(storm.actor())) {
                PlayerPoses.playStorm(player, storm, age);
                run.poseStarted = true;
            }
        }
    }

    private static void syncLevel(ClientLevel current) {
        if (level != current) {
            RUNS.clear();
            level = current;
            reviewTime = null;
        }
    }

    @SubscribeEvent
    static void registerHud(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, VfxLab.id("copper_combo"), (graphics, timer) -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (level == null || level != minecraft.level || minecraft.player == null || minecraft.options.hideGui) return;
            for (Run run : RUNS.reversed().values()) {
                ComboCue charge = run.start();
                if (charge != null && charge.actor().equals(minecraft.player.getUUID())) {
                    if (run.cue(ComboCue.Phase.CANCEL) == null) {
                        double time = reviewTime == null ? level.getGameTime() + timer.getGameTimeDeltaPartialTick(false) : reviewTime;
                        double age = time - charge.tick();
                        if (charge.phase() == ComboCue.Phase.TEMPEST) StormHud.draw(graphics, run, charge.tick(), age);
                        else hud(graphics, run, (long) Math.floor(age));
                    }
                    return;
                }
            }
        });
    }

    private static void hud(GuiGraphics g, Run run, long age) {
        int x = g.guiWidth() / 2;
        int y = g.guiHeight() - 60;
        int charged = (int) Math.clamp(age / 2 + 1, 0, 6);
        int[] offsets = {6, 2, 0, 0, 2, 6};
        for (int i = 0; i < 6; i++) {
            int start = x - 38 + i * 13;
            int top = y + offsets[i];
            boolean lit = i < charged;
            g.fill(start - 1, top, start + 12, top + 6, 0xdd25172b);
            g.fill(start, top + 1, start + 11, top + 5, lit ? 0xffdd7c47 : 0xff503844);
            if (lit) g.fill(start + 1, top + 1, start + 11, top + 2, 0xffffd79a);
        }
        drawHit(g, x - 10, y + 16, run.cue(ComboCue.Phase.SWEEP));
        drawHit(g, x + 10, y + 16, run.cue(ComboCue.Phase.RETURN));
        for (int row = -4; row <= 4; row++) {
            int width = 5 - Math.abs(row);
            g.fill(x - width, y + 16 + row, x + width + 1, y + 17 + row,
                    charged == 6 ? 0xffe0824d : 0xff6e4549);
        }
        g.fill(x - 1, y + 14, x + 2, y + 18, charged == 6 ? 0xfffff1b5 : 0xffc08467);
    }

    private static void drawHit(GuiGraphics g, int x, int y, ComboCue cue) {
        int color = cue == null ? 0xff685464 : cue.hit() ? 0xff84f8f3 : 0xffbe765d;
        g.fill(x - 4, y - 3, x + 5, y + 4, 0xdd221727);
        g.fill(x - 3, y - 2, x + 4, y + 3, color);
        if (cue != null && cue.hit()) g.fill(x - 2, y - 2, x + 3, y, 0xffeaffff);
        if (cue == null || !cue.hit()) g.fill(x - 2, y - 1, x + 3, y + 2, 0xff392536);
    }

    @SubscribeEvent
    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || level == null
                || level != Minecraft.getInstance().level || RUNS.isEmpty()) return;
        Vec3 camera = event.getCamera().getPosition();
        double time = reviewTime == null ? level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false) : reviewTime;
        List<CopperMeshes.Frame> frames = new ArrayList<>();
        List<TempestVisuals.Frame> storms = new ArrayList<>();
        for (Run run : RUNS.values()) {
            if (run.cue(ComboCue.Phase.CANCEL) != null) continue;
            boolean storm = run.cue(ComboCue.Phase.TEMPEST) != null;
            addFrame(event, camera, frames, run.cue(ComboCue.Phase.SWEEP), time,
                    storm ? StormCutTiming.SWEEP_LIFE : TRAIL_LIFE, storm);
            addFrame(event, camera, frames, run.cue(ComboCue.Phase.RETURN), time,
                    storm ? StormCutTiming.RETURN_LIFE : TRAIL_LIFE + 2, storm);
            TempestVisuals.collect(event, camera, storms, run, time);
        }
        frames.sort(Comparator.comparingDouble(frame -> -frame.cue().origin().distanceToSqr(camera)));
        if (!frames.isEmpty()) CopperMeshes.draw(event, camera, frames);
        if (!storms.isEmpty()) TempestVisuals.draw(event, camera, storms);
    }

    private static void addFrame(RenderLevelStageEvent event, Vec3 camera, List<CopperMeshes.Frame> frames,
                                 ComboCue cue, double time, int duration, boolean storm) {
        if (cue == null) return;
        double age = time - cue.tick();
        double distance = cue.origin().distanceToSqr(camera);
        if (age < 0 || age >= duration || distance > DISTANCE_SQR
                || !event.getFrustum().isVisible(new AABB(cue.origin(), cue.contact()).inflate(4))) return;
        frames.add(new CopperMeshes.Frame(cue, age, duration, distance < 24 * 24, storm));
    }

    static List<Run> runs() {
        return List.copyOf(RUNS.values());
    }

    static Run bladeRun(AbstractClientPlayer player) {
        if (level != player.level() || !player.getMainHandItem().is(VfxLab.STORM_HEART.get())) return null;
        for (Run run : RUNS.reversed().values()) {
            ComboCue storm = run.cue(ComboCue.Phase.TEMPEST);
            if (storm != null && storm.actor().equals(player.getUUID())) {
                return run.cue(ComboCue.Phase.CANCEL) == null ? run : null;
            }
        }
        return null;
    }

    static final class Run {
        private final EnumMap<ComboCue.Phase, ComboCue> cues = new EnumMap<>(ComboCue.Phase.class);
        private long until;
        private boolean poseStarted;
        final StormBladeTrail blade = new StormBladeTrail();

        boolean add(ComboCue cue) {
            if (cues.containsKey(cue.phase()) || cues.containsKey(ComboCue.Phase.CANCEL)) return false;
            cues.put(cue.phase(), cue);
            int life = switch (cue.phase()) {
                case CHARGE -> ComboCue.SECOND + ComboCue.RELEASE_AGE;
                case TEMPEST -> ComboCue.FINALE + ComboCue.FINALE_LIFE;
                case FINALE -> ComboCue.FINALE_LIFE;
                default -> ComboCue.RELEASE_AGE;
            };
            until = Math.max(until, cue.tick() + life);
            return true;
        }

        ComboCue cue(ComboCue.Phase phase) {
            ComboCue cue = cues.get(phase);
            return cue != null && reviewTime != null && cue.tick() > reviewTime ? null : cue;
        }

        ComboCue start() {
            ComboCue storm = cue(ComboCue.Phase.TEMPEST);
            return storm == null ? cue(ComboCue.Phase.CHARGE) : storm;
        }
    }
}
