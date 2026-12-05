package dev.vfxlab;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

final class FlameCombo {
    static final double REACH = 4.0;
    private static final Map<UUID, Cast> CASTS = new HashMap<>();

    private FlameCombo() {}

    static boolean start(ServerPlayer player, ItemStack sword) {
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(sword.getItem())
                || CASTS.containsKey(player.getUUID())) return false;
        ServerLevel level = player.serverLevel();
        var cast = new Cast(UUID.randomUUID(), level, player.position(), sword,
                level.getGameTime(), level.getRandom().nextLong(), player.getMainArm());
        CASTS.put(player.getUUID(), cast);
        player.getCooldowns().addCooldown(sword.getItem(), cast.tempest() ? ComboCue.FINALE + 24 : ComboCue.SECOND + 12);
        Vec3 origin = origin(player);
        Vec3 forward = forward(player);
        send(player, cast, cast.tempest() ? ComboCue.Phase.TEMPEST : ComboCue.Phase.CHARGE,
                origin, forward, origin.add(forward), false);
        return true;
    }

    static void tick(ServerTickEvent.Post event) {
        CASTS.entrySet().removeIf(entry -> {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.serverLevel() != entry.getValue().level()) return true;
            return advance(player, entry.getValue());
        });
    }

    static void stop(ServerStoppedEvent event) {
        CASTS.clear();
    }

    private static boolean advance(ServerPlayer player, Cast cast) {
        Vec3 origin = origin(player);
        Vec3 forward = forward(player);
        if (!canContinue(player, cast.sword(), cast.feet()) || cast.tempest() && player.getMainArm() != cast.arm) {
            send(player, cast, ComboCue.Phase.CANCEL, origin, forward, origin, false);
            return true;
        }
        long age = cast.level().getGameTime() - cast.tick();
        ComboCue.Phase phase = ComboCue.beat(age, cast.tempest());
        if (phase != null) {
            Contact contact = switch (phase) {
                case SWEEP -> strike(player, origin, forward, cast.tempest() ? 2 : 4);
                case RETURN -> strike(player, origin, forward, cast.tempest() ? 3 : 6);
                case CRUSH -> strike(player, origin, forward, 4);
                case FOCUS -> {
                    cast.convergence = impactPoint(player, origin, forward);
                    yield new Contact(cast.convergence, false);
                }
                case FINALE -> new Contact(cast.convergence, detonate(player, origin, cast.convergence));
                default -> throw new IllegalStateException();
            };
            if (!cast.tempest()) player.swing(InteractionHand.MAIN_HAND, true);
            send(player, cast, phase, origin, forward, contact.position(), contact.hit());
        }
        return age >= (cast.tempest() ? ComboCue.FINALE : ComboCue.SECOND);
    }

    private static Vec3 impactPoint(ServerPlayer player, Vec3 origin, Vec3 forward) {
        Vec3 axis = forward.multiply(1, 0, 1).normalize();
        Vec3 mouth = clip(player, origin, origin.add(axis.scale(7.5))).subtract(axis.scale(0.18));
        return clip(player, mouth, mouth.add(0, -6, 0));
    }

    static boolean detonate(ServerPlayer player, Vec3 origin, Vec3 center) {
        final double radius = 8;
        boolean hit = false;
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius, 4, radius), entity -> entity != player
                        && entity.isAlive() && !entity.isSpectator() && !player.isAlliedTo(entity))) {
            Vec3 position = target.getBoundingBox().getCenter();
            if (position.distanceToSqr(center) <= radius * radius
                    && clip(player, origin, position).distanceToSqr(position) < 0.0001
                    && clip(player, center.add(0, 0.4, 0), position).distanceToSqr(position) < 0.0001) {
                hit |= target.hurt(player.damageSources().playerAttack(player), 9);
            }
        }
        return hit;
    }

    private static Vec3 clip(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.serverLevel().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation();
    }

    static boolean canContinue(ServerPlayer player, ItemStack sword, Vec3 feet) {
        return player.isAlive() && !player.isSpectator() && !player.isInWaterOrBubble()
                && player.getMainHandItem() == sword && player.position().distanceToSqr(feet) < 9;
    }

    static Contact strike(ServerPlayer player, Vec3 origin, Vec3 forward, float damage) {
        ServerLevel level = player.serverLevel();
        Vec3 end = origin.add(forward.scale(REACH));
        Vec3 stop = level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation();
        Vec3 contact = stop.subtract(forward.scale(0.03));
        LivingEntity target = null;
        double best = origin.distanceToSqr(stop);
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(origin, stop).inflate(0.42), entity -> entity != player && entity.isAlive()
                        && !entity.isSpectator() && !player.isAlliedTo(entity))) {
            AABB bounds = candidate.getBoundingBox().inflate(0.18);
            var intersection = bounds.clip(origin, stop);
            if (!bounds.contains(origin) && intersection.isEmpty()) continue;
            Vec3 point = bounds.contains(origin) ? origin : intersection.orElseThrow();
            double distance = origin.distanceToSqr(point);
            if (distance < best) {
                target = candidate;
                contact = point.add(forward.scale(0.06));
                best = distance;
            }
        }
        boolean hit = target != null && target.hurt(player.damageSources().playerAttack(player), damage);
        return new Contact(contact, hit);
    }

    private static Vec3 origin(ServerPlayer player) {
        return player.position().add(0, 1.13, 0);
    }

    private static Vec3 forward(ServerPlayer player) {
        return Vec3.directionFromRotation(Math.clamp(player.getXRot(), -15, 20), player.getYRot());
    }

    private static void send(ServerPlayer player, Cast cast, ComboCue.Phase phase,
                             Vec3 origin, Vec3 forward, Vec3 contact, boolean hit) {
        ComboCue cue = new ComboCue(phase, cast.id(), player.getUUID(), player.getId(),
                cast.level().dimension().location(), cast.level().getGameTime(), cast.seed(),
                origin, forward, contact, cast.tempest() && cast.arm == HumanoidArm.LEFT, hit);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, cue);
        VfxLab.LOGGER.info("COPPER server actor={} execution={} phase={} tick={} hit={}",
                player.getScoreboardName(), cue.execution(), phase, cue.tick(), hit);
    }

    record Contact(Vec3 position, boolean hit) {}
    private static final class Cast {
        private final UUID id;
        private final ServerLevel level;
        private final Vec3 feet;
        private final ItemStack sword;
        private final long tick;
        private final long seed;
        private final HumanoidArm arm;
        private Vec3 convergence;

        Cast(UUID id, ServerLevel level, Vec3 feet, ItemStack sword, long tick, long seed, HumanoidArm arm) {
            this.id = id;
            this.level = level;
            this.feet = feet;
            this.sword = sword;
            this.tick = tick;
            this.seed = seed;
            this.arm = arm;
        }

        UUID id() { return id; }
        ServerLevel level() { return level; }
        Vec3 feet() { return feet; }
        ItemStack sword() { return sword; }
        long tick() { return tick; }
        long seed() { return seed; }
        boolean tempest() { return sword.is(VfxLab.STORM_HEART.get()); }
    }
}
