package dev.vfxlab;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(VfxLab.ID)
public final class VfxLab {
    public static final String ID = "vfxlab";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredHolder<Item, CopperFlameSword> COPPER_FLAME =
            ITEMS.register("copper_flame", () -> new CopperFlameSword(new Item.Properties().durability(190)));
    public static final DeferredHolder<Item, CopperFlameSword> STORM_HEART =
            ITEMS.register("storm_heart", () -> new CopperFlameSword(new Item.Properties().durability(340)));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MOSS =
            PARTICLES.register("moss_spore", () -> new SimpleParticleType(false));
    public static final DeferredHolder<EntityType<?>, EntityType<Automaton>> AUTOMATON = ENTITIES.register("automaton",
            () -> EntityType.Builder.of(Automaton::new, MobCategory.MISC).sized(0.85F, 1.55F).build("vfxlab:automaton"));
    private static Consumer<AbilityCue> clientHandler = cue -> {};
    private static Consumer<ComboCue> comboClientHandler = cue -> {};

    public VfxLab(IEventBus modBus) {
        PARTICLES.register(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(VfxLab::registerPayloads);
        modBus.addListener(VfxLab::registerAttributes);
        modBus.addListener(VfxLab::registerGameTests);
        NeoForge.EVENT_BUS.addListener(VfxLab::registerCommands);
        NeoForge.EVENT_BUS.addListener(FlameCombo::tick);
        NeoForge.EVENT_BUS.addListener(FlameCombo::stop);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    public static void attachClientHandler(Consumer<AbilityCue> handler) {
        clientHandler = handler;
    }

    public static void attachComboClientHandler(Consumer<ComboCue> handler) {
        comboClientHandler = handler;
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("3")
                .playToClient(AbilityCue.TYPE, AbilityCue.CODEC,
                        (cue, context) -> context.enqueueWork(() -> clientHandler.accept(cue)))
                .playToClient(ComboCue.TYPE, ComboCue.CODEC,
                        (cue, context) -> context.enqueueWork(() -> comboClientHandler.accept(cue)));
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(AUTOMATON.get(), Automaton.createMobAttributes().build());
    }

    private static void registerGameTests(RegisterGameTestsEvent event) {
        event.register(VfxLabGameTests.class);
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("vfxlab")
                .then(action(EffectTimeline.PULSE))
                .then(action(EffectTimeline.FIELD))
                .then(action(EffectTimeline.ECLIPSE))
                .then(Commands.literal("automaton").requires(source -> source.hasPermission(2)).executes(context -> {
                    CommandSourceStack source = context.getSource();
                    if (source.getEntity() instanceof Automaton automaton) {
                        automaton.triggerAnim("shell", "activate");
                        return 1;
                    }
                    Automaton automaton = AUTOMATON.get().create(source.getLevel());
                    if (automaton == null) return 0;
                    Vec3 pos = source.getPosition();
                    automaton.moveTo(pos.x, pos.y, pos.z, source.getRotation().y, 0);
                    if (!source.getLevel().addFreshEntity(automaton)) return 0;
                    source.sendSuccess(() -> Component.translatable("commands.vfxlab.automaton"), false);
                    return 1;
                })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> action(EffectTimeline timeline) {
        return Commands.literal(timeline.path()).executes(context -> send(context.getSource().getPlayerOrException(), timeline));
    }

    private static int send(ServerPlayer player, EffectTimeline effect) {
        AbilityCue cue = createCue(player, effect);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, cue);
        LOGGER.info("VFX start {} actor={} execution={} tick={}", effect.path(),
                player.getScoreboardName(), cue.execution(), cue.startTick());
        return 1;
    }

    static AbilityCue createCue(ServerPlayer player, EffectTimeline effect) {
        ServerLevel level = player.serverLevel();
        Vec3 horizontal = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 origin = player.position().add(0, 1.12, 0);
        double reach = switch (effect) {
            case PULSE -> 1.65;
            case FIELD -> 6.0;
            case ECLIPSE -> 17.0;
        };
        Vec3 end = origin.add(horizontal.scale(reach));
        Vec3 target = level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getLocation().subtract(horizontal.scale(0.10));
        Vec3 center = target.add(0, effect == EffectTimeline.PULSE ? -0.85 : -0.72, 0);
        return new AbilityCue(effect, player.getUUID(), player.getId(), UUID.randomUUID(),
                level.dimension().location(), level.getGameTime(), level.getRandom().nextLong(), origin, center);
    }
}
