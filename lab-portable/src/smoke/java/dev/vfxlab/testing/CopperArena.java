package dev.vfxlab.testing;

import dev.vfxlab.VfxLab;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@EventBusSubscriber(modid = VfxLab.ID)
public final class CopperArena {
    private static final boolean TEMPEST = Boolean.getBoolean("vfxlab.qaTempest");
    private static final boolean ENABLED = TEMPEST || Boolean.getBoolean("vfxlab.qaCopper");
    private static final int GROUND = -55;

    private CopperArena() {}

    @SubscribeEvent
    static void build(ServerStartedEvent event) {
        if (!ENABLED) return;
        var server = event.getServer();
        ServerLevel level = server.overworld();
        var source = server.createCommandSourceStack().withLevel(level).withSuppressedOutput();
        String time = TEMPEST && Boolean.getBoolean("vfxlab.qaTempestDaylight") ? "time set noon" : "time set 15100";
        for (String command : new String[] {
                "difficulty peaceful", "gamerule doMobSpawning false", "gamerule doDaylightCycle false",
                "gamerule doWeatherCycle false", "gamerule fallDamage false", "gamerule fireDamage false",
                "gamerule drowningDamage false", "gamerule spawnRadius 0", "gamerule doInsomnia false",
                "weather clear", time, "setworldspawn 0 -54 -7"
        }) {
            server.getCommands().performPrefixedCommand(source, command);
        }
        BlockPos marker = new BlockPos(-12, GROUND, -11);
        if (!level.getBlockState(marker).is(Blocks.WAXED_COPPER_BLOCK)) {
            box(level, -10, 10, GROUND, GROUND, -12, 10, Blocks.POLISHED_DEEPSLATE);
            box(level, -6, 6, GROUND, GROUND, -8, 6, Blocks.DEEPSLATE_TILES);
            box(level, -4, 4, GROUND, GROUND, -8, 2, Blocks.POLISHED_BLACKSTONE);
            for (int x : new int[] {-8, 8}) {
                box(level, x, x, GROUND, GROUND, -9, 7, Blocks.WAXED_CUT_COPPER);
                for (int z : new int[] {-8, 0, 7}) {
                    box(level, x, x, GROUND + 1, GROUND + 3, z, z, Blocks.POLISHED_DEEPSLATE);
                    box(level, x, x, GROUND + 4, GROUND + 4, z, z, Blocks.OCHRE_FROGLIGHT);
                }
            }
            for (int x : new int[] {-3, 3}) {
                for (int z = -7; z <= 4; z += 3) set(level, x, GROUND, z, Blocks.WEATHERED_CUT_COPPER);
            }
            box(level, -10, 10, GROUND + 1, GROUND + 3, 9, 9, Blocks.POLISHED_DEEPSLATE);
            box(level, -6, 6, GROUND + 4, GROUND + 4, 9, 9, Blocks.DEEPSLATE_TILES);
            box(level, -4, 4, GROUND + 2, GROUND + 2, 9, 9, Blocks.WAXED_CUT_COPPER);
            set(level, 0, GROUND + 3, 9, Blocks.VERDANT_FROGLIGHT);
            box(level, 11, 15, -49, -49, -42, -39, Blocks.POLISHED_BLACKSTONE);
            level.setBlockAndUpdate(marker, Blocks.WAXED_COPPER_BLOCK.defaultBlockState());
        }
        VfxLab.LOGGER.info("Combo arena ready, peaceful creative, port {}", server.getPort());
    }

    @SubscribeEvent
    static void join(PlayerEvent.PlayerLoggedInEvent event) {
        if (!ENABLED || !(event.getEntity() instanceof ServerPlayer player)) return;
        boolean witness = player.getScoreboardName().equals(TEMPEST ? "TempestWitness" : "CopperWitness");
        boolean pose = TEMPEST && player.getScoreboardName().equals("TempestPose");
        player.setGameMode(TEMPEST && (pose || witness) ? GameType.SPECTATOR : GameType.CREATIVE);
        player.getInventory().selected = 0;
        var server = player.serverLevel().getServer();
        String destination = pose ? "4.5 -54 -3 132 0" : witness
                ? (TEMPEST ? "13.5 -48 -40.5 17 2" : "13.5 -48 -40.5 19.5 9") : "0.5 -54 -6.5 0 1.5";
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4)
                .withSuppressedOutput(), "tp @s " + destination);
        if (!witness && !pose) {
            var catalyst = TEMPEST ? VfxLab.STORM_HEART : VfxLab.COPPER_FLAME;
            player.getInventory().setItem(0, catalyst.get().getDefaultInstance());
            prepareTarget(player.serverLevel());
        }
        VfxLab.LOGGER.info("COPPER arena camera={} position={}", player.getScoreboardName(), destination);
    }

    private static void prepareTarget(ServerLevel level) {
        var area = new AABB(-1, -55, -5, 2, -50, -2);
        for (var existing : level.getEntities(VfxLab.AUTOMATON.get(), area,
                automaton -> automaton.getTags().contains("copper_qa"))) existing.discard();
        var target = VfxLab.AUTOMATON.get().create(level);
        if (target == null) throw new IllegalStateException("Failed to create Copperforge target");
        target.moveTo(0.5, -54, -3.3, 180, 0);
        target.setNoAi(true);
        target.setPersistenceRequired();
        target.addTag("copper_qa");
        level.addFreshEntity(target);
    }

    private static void box(ServerLevel level, int x0, int x1, int y0, int y1, int z0, int z1, Block block) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) set(level, x, y, z, block);
            }
        }
    }

    private static void set(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlockAndUpdate(new BlockPos(x, y, z), block.defaultBlockState());
    }
}
