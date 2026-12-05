package dev.vfxlab.testing;

import dev.vfxlab.Automaton;
import dev.vfxlab.VfxLab;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@EventBusSubscriber(modid = VfxLab.ID)
public final class SafeArena {
    private static final boolean ENABLED = Boolean.getBoolean("vfxlab.qaArena");
    private static final int GROUND = -55;
    private static final BlockPos MARKER = new BlockPos(-11, GROUND, -11);
    private static final BlockPos SPAWN = new BlockPos(0, GROUND + 1, -8);

    private SafeArena() {}

    @SubscribeEvent
    static void build(ServerStartedEvent event) {
        if (!ENABLED) return;
        var server = event.getServer();
        ServerLevel level = server.overworld();
        CommandSourceStack source = server.createCommandSourceStack().withLevel(level).withSuppressedOutput();
        for (String command : new String[] {
                "difficulty peaceful", "gamerule doMobSpawning false", "gamerule doDaylightCycle false",
                "gamerule doWeatherCycle false", "gamerule fallDamage false", "gamerule fireDamage false",
                "gamerule drowningDamage false", "gamerule keepInventory true", "gamerule spawnRadius 0",
                "weather clear", "time set noon", "setworldspawn 0 -54 -8 0"
        }) {
            server.getCommands().performPrefixedCommand(source, command);
        }
        if (!level.getBlockState(MARKER).is(Blocks.CUT_COPPER)) {
            plane(level, -10, 10, GROUND, -10, 10, Blocks.SMOOTH_QUARTZ);
            plane(level, -10, -3, GROUND, -6, 8, Blocks.MOSS_BLOCK);
            plane(level, -2, -2, GROUND, -9, 9, Blocks.SEA_LANTERN);
            plane(level, 3, 3, GROUND, -9, 9, Blocks.SEA_LANTERN);
            plane(level, 5, 9, GROUND, -6, 8, Blocks.POLISHED_DEEPSLATE);
            for (int y = GROUND + 1; y <= GROUND + 3; y++) {
                plane(level, 6, 9, y, 4, 4, Blocks.POLISHED_DEEPSLATE);
            }
            Automaton automaton = VfxLab.AUTOMATON.get().create(level);
            if (automaton != null) {
                automaton.moveTo(1.5, GROUND + 1, 8.5, 180.0F, 0.0F);
                automaton.setNoAi(true);
                automaton.setInvulnerable(true);
                automaton.setPersistenceRequired();
                level.addFreshEntity(automaton);
            }
            level.setBlockAndUpdate(MARKER, Blocks.CUT_COPPER.defaultBlockState());
        }
        if (Boolean.getBoolean("vfxlab.qaExtreme")) {
            var extremeMarker = new BlockPos(-20, GROUND, -22);
            if (!level.getBlockState(extremeMarker).is(Blocks.OCHRE_FROGLIGHT)) {
                for (int y = GROUND; y <= GROUND + 28; y++) {
                    plane(level, -19, 19, y, -22, -22, Blocks.POLISHED_DEEPSLATE);
                }
                level.setBlockAndUpdate(extremeMarker, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            }
            server.getCommands().performPrefixedCommand(source, "gamerule doInsomnia false");
            server.getCommands().performPrefixedCommand(source, "time set midnight");
        }
        VfxLab.LOGGER.info("VFX safe arena ready: Creative, Peaceful, spawn={}, lanes=quartz,moss,wall",
                SPAWN.toShortString());
    }

    @SubscribeEvent
    static void joining(PlayerEvent.PlayerLoggedInEvent event) {
        if (!ENABLED || !(event.getEntity() instanceof ServerPlayer player)) return;
        var server = player.serverLevel().getServer();
        player.setGameMode(GameType.CREATIVE);
        server.getPlayerList().op(player.getGameProfile());
        String position = switch (player.getScoreboardName()) {
            case "QuartzObserver" -> "-2.5 -54 -7.5";
            case "QuartzWitness" -> "2.5 -54 -8.5";
            default -> "0.5 -54 -7.5";
        };
        var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "tp @s " + position + " 0 10");
        VfxLab.LOGGER.info("VFX arena joined: {} mode={} position={}", player.getScoreboardName(),
                player.gameMode.getGameModeForPlayer().getName(), position);
    }

    private static void plane(ServerLevel level, int minX, int maxX, int y, int minZ, int maxZ, Block block) {
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
            level.setBlockAndUpdate(new BlockPos(x, y, z), block.defaultBlockState());
        }
    }
}
