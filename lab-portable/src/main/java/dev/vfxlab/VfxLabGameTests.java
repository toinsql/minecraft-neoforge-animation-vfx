package dev.vfxlab;

import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(VfxLab.ID)
@PrefixGameTestTemplate(false)
public final class VfxLabGameTests {
    private VfxLabGameTests() {}

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void tempestSchedulesThreeStrikesAndOnlyOneFinale(GameTestHelper test) {
        var phases = java.util.stream.LongStream.rangeClosed(0, 115)
                .mapToObj(tick -> ComboCue.beat(tick, true)).filter(java.util.Objects::nonNull).toList();
        test.assertTrue(phases.equals(java.util.List.of(ComboCue.Phase.SWEEP, ComboCue.Phase.RETURN,
                ComboCue.Phase.CRUSH, ComboCue.Phase.FOCUS, ComboCue.Phase.FINALE)), "sequência da Tempestade divergente");
        test.assertTrue(ComboCue.beat(40, false) == null && ComboCue.beat(58, false) == null,
                "a Espada de Cobre herdou batidas da Tempestade");
        test.succeed();
    }

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void tempestFinaleRespectsWallAndAppliesDamageOnce(GameTestHelper test) {
        var level = test.getLevel();
        var actor = test.makeMockServerPlayerInLevel();
        Vec3 feet = test.absoluteVec(new Vec3(3.5, 2, 1.5));
        Vec3 origin = feet.add(0, 1.13, 0);
        Vec3 center = test.absoluteVec(new Vec3(3.5, 2, 2.5));
        Vec3 targetPos = test.absoluteVec(new Vec3(3.5, 2, 4.5));
        actor.moveTo(feet.x, feet.y, feet.z);
        var target = VfxLab.AUTOMATON.get().create(level);
        target.moveTo(targetPos.x, targetPos.y, targetPos.z);
        target.setNoAi(true);
        level.addFreshEntity(target);
        try {
            float before = target.getHealth();
            test.setBlock(3, 2, 3, Blocks.STONE);
            test.setBlock(3, 3, 3, Blocks.STONE);
            FlameCombo.detonate(actor, origin, center);
            test.assertTrue(target.getHealth() == before, "finalizador atravessou parede");
            test.setBlock(3, 2, 3, Blocks.AIR);
            test.setBlock(3, 3, 3, Blocks.AIR);
            test.assertTrue(FlameCombo.detonate(actor, origin, center) && target.getHealth() == before - 9,
                    "finalizador aberto deve aplicar nove pontos uma vez");
        } finally {
            target.discard();
            actor.discard();
        }
        test.succeed();
    }

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void automatonCommandSpawnsAndActivates(GameTestHelper test) {
        var level = test.getLevel();
        var commands = level.getServer().getCommands();
        var source = level.getServer().createCommandSourceStack().withLevel(level)
                .withPosition(test.absoluteVec(new Vec3(3.5, 2, 3.5))).withPermission(2);
        test.setBlock(3, 1, 3, Blocks.SMOOTH_QUARTZ);
        commands.performPrefixedCommand(source, "vfxlab automaton");
        Automaton automaton = test.findOneEntity(VfxLab.AUTOMATON.get());
        test.assertTrue(automaton.isAlive() && automaton.getMaxHealth() > 0, "Atributos do Autômato ausentes");
        commands.performPrefixedCommand(source.withEntity(automaton), "vfxlab automaton");
        test.runAfterDelay(4, () -> {
            test.assertEntitiesPresent(VfxLab.AUTOMATON.get(), 1);
            test.succeed();
        });
    }

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void wallStopsFieldTarget(GameTestHelper test) {
        var actor = test.makeMockServerPlayerInLevel();
        Vec3 feet = test.absoluteVec(new Vec3(3.5, 2, 1.5));
        actor.moveTo(feet.x, feet.y, feet.z, 0, 0);
        AbilityCue open = VfxLab.createCue(actor, EffectTimeline.FIELD);
        test.setBlock(3, 3, 4, Blocks.STONE);
        AbilityCue blocked = VfxLab.createCue(actor, EffectTimeline.FIELD);
        test.assertTrue(blocked.target().z < open.target().z - 1, "A parede não antecipou o contato");
        test.assertTrue(blocked.target().z < test.absolutePos(new BlockPos(3, 3, 4)).getZ(),
                "A posição visual atravessou a parede");
        test.assertTrue(open.actor().equals(blocked.actor()) && !open.execution().equals(blocked.execution()),
                "A mesma pessoa precisa de IDs de execução distintos");
        actor.discard();
        test.succeed();
    }

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void payloadRoundTrip(GameTestHelper test) {
        var level = test.getLevel();
        var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        try {
            for (var effect : EffectTimeline.values()) {
                var cue = new AbilityCue(effect, UUID.randomUUID(), 42, UUID.randomUUID(),
                        level.dimension().location(), level.getGameTime(), 90L, new Vec3(1, 42, -3), new Vec3(2, 41, -8));
                AbilityCue.CODEC.encode(bytes, cue);
                test.assertTrue(cue.equals(AbilityCue.CODEC.decode(bytes)) && !bytes.isReadable(),
                        "O codec precisa preservar todos os campos de " + effect.path());
                bytes.clear();
            }
        } finally {
            bytes.release();
        }
        test.succeed();
    }

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void eclipseUsesServerContactAndPreservesOrigin(GameTestHelper test) {
        var actor = test.makeMockServerPlayerInLevel();
        var level = test.getLevel();
        Vec3 feet = test.absoluteVec(new Vec3(3.5, 18, 1.5));
        BlockPos obstacle = test.absolutePos(new BlockPos(3, 19, 4));
        var original = level.getBlockState(obstacle);
        actor.moveTo(feet.x, feet.y, feet.z, 0, 0);
        try {
            var open = VfxLab.createCue(actor, EffectTimeline.ECLIPSE);
            double reach = open.target().z - open.origin().z;
            test.assertTrue(Math.abs(reach - 16.9) < 0.01, "O alcance livre do Eclipse foi " + reach);
            level.setBlockAndUpdate(obstacle, Blocks.OBSIDIAN.defaultBlockState());
            var blocked = VfxLab.createCue(actor, EffectTimeline.ECLIPSE);
            test.assertTrue(blocked.origin().equals(open.origin()) && blocked.target().z < open.target().z - 10,
                    "A parede precisa deter o lançamento sem mover a origem");
        } finally {
            level.setBlockAndUpdate(obstacle, original);
            actor.discard();
        }
        test.succeed();
    }

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void mossRequiresExposedSurface(GameTestHelper test) {
        var pos = new BlockPos(4, 2, 4);
        var absolute = test.absolutePos(pos);
        test.setBlock(pos, Blocks.MOSS_BLOCK);
        test.assertTrue(MossSources.exposed(test.getLevel(), absolute), "Musgo descoberto deve emitir");
        test.setBlock(pos.above(), Blocks.STONE);
        test.assertFalse(MossSources.exposed(test.getLevel(), absolute), "Musgo coberto deve parar de emitir");
        test.setBlock(pos.above(), Blocks.AIR);
        test.setBlock(pos, Blocks.DIRT);
        test.assertFalse(MossSources.exposed(test.getLevel(), absolute), "Solo comum não é fonte da brisa");
        test.assertFalse(MossSources.exposed(test.getLevel(), absolute.offset(10_000, 0, 10_000)),
                "A busca não pode exigir chunk descarregado");
        test.succeed();
    }

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void copperTraceHitsOnceAndStopsAtWall(GameTestHelper test) {
        var actor = test.makeMockServerPlayerInLevel();
        var level = test.getLevel();
        Vec3 feet = test.absoluteVec(new Vec3(2.5, 2, 1.5));
        Vec3 position = test.absoluteVec(new Vec3(2.5, 2, 4.9));
        Vec3 forward = test.absoluteVec(new Vec3(2.5, 2, 2.5)).subtract(feet);
        Vec3 origin = feet.add(0, 1.13, 0);
        actor.moveTo(feet.x, feet.y, feet.z);
        var target = VfxLab.AUTOMATON.get().create(level);
        target.moveTo(position.x, position.y, position.z);
        target.setNoAi(true);
        level.addFreshEntity(target);
        try {
            float before = target.getHealth();
            test.setBlock(2, 3, 3, Blocks.STONE);
            var wall = FlameCombo.strike(actor, origin, forward, 4);
            test.assertTrue(!wall.hit() && before == target.getHealth(), "A parede deixou passar dano");
            test.setBlock(2, 3, 3, Blocks.AIR);
            var open = FlameCombo.strike(actor, origin, forward, 4);
            test.assertTrue(open.hit() && target.getHealth() == before - 4, "O golpe não aplicou exatamente quatro de dano");
            Vec3 away = test.absoluteVec(new Vec3(2.5, 2, 7.5));
            target.moveTo(away.x, away.y, away.z);
            test.assertTrue(!FlameCombo.strike(actor, origin, forward, 6).hit(),
                    "O golpe alcançou um alvo a mais de quatro blocos");
        } finally {
            target.discard();
            actor.discard();
        }
        test.succeed();
    }

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void copperContinuityRequiresHeldSword(GameTestHelper test) {
        var actor = test.makeMockServerPlayerInLevel();
        Vec3 feet = test.absoluteVec(new Vec3(2.5, 2, 2.5));
        actor.moveTo(feet.x, feet.y, feet.z);
        ItemStack sword = VfxLab.COPPER_FLAME.get().getDefaultInstance();
        actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
        test.assertTrue(FlameCombo.canContinue(actor, sword, feet), "Espada válida deveria carregar o combo");
        test.assertTrue(!FlameCombo.canContinue(actor, sword, feet.add(3, 0, 0)), "O combo sobreviveu ao teleporte");
        actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        test.assertTrue(!FlameCombo.canContinue(actor, sword, feet), "O combo sobreviveu à troca de item");
        actor.discard();
        test.succeed();
    }

    @GameTest(templateNamespace = VfxLab.ID, template = "empty")
    public static void copperPayloadKeepsContactHandAndHitFlag(GameTestHelper test) {
        var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess());
        try {
            for (var phase : ComboCue.Phase.values()) {
                var cue = new ComboCue(phase, UUID.randomUUID(), UUID.randomUUID(), 17,
                        test.getLevel().dimension().location(), 147L, 806L, new Vec3(2, 4, 2),
                        new Vec3(0, 0, 1), new Vec3(2, 4, 6), phase == ComboCue.Phase.CRUSH,
                        phase == ComboCue.Phase.RETURN);
                ComboCue.CODEC.encode(bytes, cue);
                test.assertTrue(cue.equals(ComboCue.CODEC.decode(bytes)) && !bytes.isReadable(),
                        "Perda de dados do payload em " + phase);
                bytes.clear();
            }
        } finally {
            bytes.release();
        }
        test.succeed();
    }
}
