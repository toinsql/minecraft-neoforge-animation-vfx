package dev.vfxlab.client;

import dev.vfxlab.AbilityCue;
import dev.vfxlab.EffectTimeline;
import dev.vfxlab.MossSources;
import dev.vfxlab.VfxLab;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import java.util.SequencedMap;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = VfxLab.ID, value = Dist.CLIENT)
public final class WorldEffects {
    private static final int MAX_ACTIONS = 16;
    private static final int MAX_RECEIPTS = 256;
    private static final int MAX_TRAIL = 12;
    private static final double VISIBILITY_SQUARED = 64 * 64;
    private static final SequencedMap<UUID, Active> ACTIONS = new LinkedHashMap<>();
    private static final SequencedMap<UUID, Long> RECEIPTS = new LinkedHashMap<>();
    private static ClientLevel activeLevel;
    static boolean enabled = true;
    private static int peakVisible, peakTrail, peakMoss;
    private static long mossEmissions;
    private static final ArrayDeque<Long> MOSS_EXPIRY = new ArrayDeque<>();

    private WorldEffects() {}

    static void receive(AbilityCue cue) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(cue.dimension())) return;
        changeLevel(level);
        long age = level.getGameTime() - cue.startTick();
        if (age < -20 || cue.effect().expired(age) || RECEIPTS.containsKey(cue.execution())) return;
        if (!finite(cue.origin()) || !finite(cue.target())) return;
        if (RECEIPTS.size() >= MAX_RECEIPTS) RECEIPTS.pollFirstEntry();
        RECEIPTS.put(cue.execution(), cue.startTick() + cue.effect().end);
        if (!enabled) return;
        Active prior = ACTIONS.get(cue.actor());
        if (prior != null && prior.cue.startTick() > cue.startTick()) return;
        if (prior != null) stop(prior, level);
        if (prior == null && ACTIONS.size() >= MAX_ACTIONS) stop(ACTIONS.pollFirstEntry().getValue(), level);
        ACTIONS.put(cue.actor(), new Active(cue));
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        changeLevel(level);
        if (level == null || client.player == null || client.isPaused()) return;
        long now = level.getGameTime();
        RECEIPTS.values().removeIf(expiry -> now >= expiry);
        if (!enabled) {
            clear(level);
            return;
        }
        for (var iterator = ACTIONS.values().iterator(); iterator.hasNext();) {
            Active effect = iterator.next();
            long age = now - effect.cue.startTick();
            AbstractClientPlayer player = actor(level, effect.cue);
            if (effect.cue.effect().expired(age) || !nearby(client.player, effect) ||
                    (player == null && (effect.playing || age > 5)) || (player != null && !player.isAlive())) {
                stop(effect, level);
                iterator.remove();
                continue;
            }
            if (age < 0 || player == null) continue;
            if (!effect.playing) {
                PlayerPoses.play(player, effect.cue, age);
                effect.playing = true;
            }
            if (effect.cue.effect().shouldPlayImpact(effect.lastAge, age)) {
                Vec3 pos = effect.cue.target();
                level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 0.65F, effect.cue.effect() == EffectTimeline.PULSE ? 1.2F : 0.85F, false);
                VfxLab.LOGGER.info("VFX impact {} execution={}", effect.cue.effect().path(), effect.cue.execution());
            }
            effect.lastAge = age;
            effect.trail.removeIf(sample -> now - sample.tick > 9);
        }
        while (!MOSS_EXPIRY.isEmpty() && MOSS_EXPIRY.getFirst() <= now) MOSS_EXPIRY.removeFirst();
        if (now % 5 == 0) emitMoss(client, level, now);
    }

    private static void emitMoss(Minecraft client, ClientLevel level, long now) {
        ParticleStatus status = client.options.particles().get();
        if (status == ParticleStatus.MINIMAL || MOSS_EXPIRY.size() >= 24) return;
        var random = level.getRandom();
        BlockPos base = client.player.blockPosition();
        int attempts = status == ParticleStatus.DECREASED ? 10 : 20;
        for (int i = 0; i < attempts; i++) {
            BlockPos source = base.offset(random.nextInt(9) - 4, random.nextInt(3) - 2, random.nextInt(9) - 4);
            if (!MossSources.exposed(level, source)) continue;
            level.addParticle(VfxLab.MOSS.get(), source.getX() + random.nextDouble(),
                    source.getY() + 1.06, source.getZ() + random.nextDouble(),
                    (random.nextDouble() - 0.5) * 0.022, 0.024, (random.nextDouble() - 0.5) * 0.022);
            // Expiry is conservative because the particle chooses its exact lifetime.
            MOSS_EXPIRY.addLast(now + 41);
            mossEmissions++;
            peakMoss = Math.max(peakMoss, MOSS_EXPIRY.size());
            return;
        }
    }

    static void changeLevel(ClientLevel level) {
        if (level == activeLevel) return;
        if (activeLevel != null) clear(activeLevel);
        EclipseBloom.releaseTargets();
        RECEIPTS.clear();
        MOSS_EXPIRY.clear();
        activeLevel = level;
    }

    static void reload() {
        if (activeLevel != null) clear(activeLevel);
        MOSS_EXPIRY.clear();
    }

    private static void clear(ClientLevel level) {
        for (Active effect : ACTIONS.values()) stop(effect, level);
        ACTIONS.clear();
    }

    private static void stop(Active effect, ClientLevel level) {
        AbstractClientPlayer player = actor(level, effect.cue);
        if (effect.playing && player != null) PlayerPoses.stop(player);
    }

    private static AbstractClientPlayer actor(ClientLevel level, AbilityCue cue) {
        return level.getEntity(cue.actorId()) instanceof AbstractClientPlayer player
                && player.getUUID().equals(cue.actor()) ? player : null;
    }

    private static boolean nearby(AbstractClientPlayer player, Active effect) {
        return player.distanceToSqr(effect.cue.origin()) <= VISIBILITY_SQUARED
                || player.distanceToSqr(effect.cue.target()) <= VISIBILITY_SQUARED;
    }

    static boolean wantsHand(AbstractClientPlayer player) {
        Active effect = ACTIONS.get(player.getUUID());
        return enabled && effect != null && player.level() == activeLevel
                && effect.cue.effect() == EffectTimeline.PULSE && effect.lastAge >= 0 && effect.lastAge <= 12;
    }

    static void sampleHand(AbstractClientPlayer player, Vec3 near, Vec3 far) {
        Active effect = ACTIONS.get(player.getUUID());
        if (effect == null || !finite(near) || !finite(far)) return;
        if (near.distanceToSqr(player.position().add(0, 1, 0)) > 16) return;
        long tick = player.level().getGameTime();
        if (effect.trail.isEmpty() || effect.trail.getLast().tick != tick) {
            if (effect.trail.size() >= MAX_TRAIL) effect.trail.removeFirst();
            effect.trail.addLast(new HandSample(near, far, tick));
        }
        peakTrail = Math.max(peakTrail, effect.trail.size());
    }

    @SubscribeEvent
    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        EclipseRenderer.resetVisible();
        if (!enabled
                || activeLevel == null || activeLevel != Minecraft.getInstance().level || ACTIONS.isEmpty()) return;
        Vec3 camera = event.getCamera().getPosition();
        List<Active> visible = new ArrayList<>();
        for (Active effect : ACTIONS.values()) {
            if (event.getFrustum().isVisible(effect.bounds)) visible.add(effect);
        }
        visible.sort(Comparator.comparingDouble((Active e) -> e.cue.target().distanceToSqr(camera)).reversed());
        peakVisible = Math.max(peakVisible, visible.size());
        double ageTime = activeLevel.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        EffectMeshes.render(event.getPoseStack(), camera, visible, ageTime);
        EclipseRenderer.render(event, camera, visible, ageTime);
    }

    static void resetPeaks() {
        peakVisible = 0;
        peakMoss = 0;
        peakTrail = 0;
        EclipseBloom.resetPeak();
    }

    static String peaks() {
        return "peakVisible=" + peakVisible + " peakMossEstimate=" + peakMoss + " peakTrailSamples=" + peakTrail;
    }

    static int activeCount() {
        return ACTIONS.size();
    }

    static int renderedEclipses() {
        return EclipseRenderer.visibleCount();
    }

    static long mossEmissions() {
        return mossEmissions;
    }

    private static boolean finite(Vec3 point) {
        return Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
    }

    static final class Active {
        final AbilityCue cue;
        final AABB bounds;
        final ArrayDeque<HandSample> trail = new ArrayDeque<>();
        final Vec3[] shards = new Vec3[12];
        long lastAge = -1;
        boolean playing;

        Active(AbilityCue cue) {
            this.cue = cue;
            this.bounds = new AABB(cue.origin(), cue.target())
                    .inflate(cue.effect() == EffectTimeline.ECLIPSE ? 17.0 : 4.0);
            Random random = new Random(cue.seed());
            for (int i = 0; i < shards.length; i++) {
                double angle = (i + random.nextDouble() * 0.5) * Math.TAU / shards.length;
                double radius = 0.8 + random.nextDouble() * 1.6;
                shards[i] = new Vec3(Math.cos(angle) * radius, 0.6 + random.nextDouble(), Math.sin(angle) * radius);
            }
        }
    }

    record HandSample(Vec3 near, Vec3 far, long tick) {}
}
