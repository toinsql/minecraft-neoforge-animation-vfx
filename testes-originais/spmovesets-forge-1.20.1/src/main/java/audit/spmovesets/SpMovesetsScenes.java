package audit.spmovesets;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.GameTestTicker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import spmovesets.spmovesets.Spmovesets;
import spmovesets.spmovesets.movesets.ActivateAbilityPacket;
import spmovesets.spmovesets.movesets.ActivateAbilityPacket.Ability;
import spmovesets.spmovesets.movesets.ChanneledAbilityPacket;
import spmovesets.spmovesets.movesets.ChanneledAbilityPacket.ChanneledAbility;
import spmovesets.spmovesets.movesets.FruitUtils;
import spmovesets.spmovesets.movesets.energy.EnergyManager;
import spmovesets.spmovesets.movesets.progression.AbilityProgress;
import spmovesets.spmovesets.movesets.progression.FruitAbilityRegistry;

@Mod("spm_audit")
public final class SpMovesetsScenes {
    @Mod.EventBusSubscriber(modid = "spm_audit", value = Dist.CLIENT)
    public static final class Observer {
        private static final String[] TEST_CLASSES = {
            "TrainingDummyGameTests", "ElementFxGameTests", "EffectClearGameTests", "CastLockGameTests",
            "NitaComboGameTests", "NitaPurpleGameTests", "NitaVoidGameTests", "FrostGroundGameTests",
            "OpeTimeStopGameTests", "RealmPortalGameTests", "RealmPortalEdgeGameTests",
            // ArenaStructureCommandsGameTests blocks the integrated server in vanilla /locate.
            "AltarStyleGameTests", "WeaponGameTests"
        };
        private static final String[] FRUITS = {
            "atsu", "darky", "goddy", "lectro", "nebu", "nita", "nowy", "ope", "pyro", "sonna", "vita", "zyra"
        };
        private static final List<Trial> TRIALS = makeTrials();
        private static final ConcurrentLinkedQueue<String> CAPTURES = new ConcurrentLinkedQueue<>();
        private static final ConcurrentLinkedQueue<CastInput> INPUTS = new ConcurrentLinkedQueue<>();
        private static final boolean VISUAL_ONLY = Boolean.getBoolean("spm.audit.visualOnly");
        private static final boolean NATIVE_ONLY = Boolean.getBoolean("spm.audit.nativeOnly");
        private static final boolean DISTANT = Boolean.getBoolean("spm.audit.distant");
        private static final Path OUTPUT = Path.of(System.getProperty("audit.captureDir",
                DISTANT ? "F:/Minecraft/Auditoria VFX/SPMovesets/distante" : "F:/Minecraft/Auditoria VFX/SPMovesets/primeira-pessoa"));
        private static final GameTestTicker TICKER = new GameTestTicker();
        private static Collection<GameTestInfo> tests;
        private static boolean askedWorld, startedWorld, ended;
        private static volatile boolean ready, nativeFinished, visualFinished, failed;
        private static int serverTicks, visualTicks, casts;
        private static long deadline;
        private static float energyBefore, minimumEnergy;
        private static Entity spectatorCamera;

        private record Trial(String fruit, int slot, int hold) {
            String label() { return fruit + "-ab" + slot; }
        }

        private record CastInput(Trial trial, boolean held) {}

        private static List<Trial> makeTrials() {
            var trials = new java.util.ArrayList<Trial>();
            for (String fruit : FRUITS) trials.add(new Trial(fruit, 1, fruit.equals("nita") ? 32 : 12));
            trials.addAll(List.of(new Trial("goddy", 4, 12), new Trial("nebu", 2, 12),
                    new Trial("nita", 2, 32), new Trial("nita", 6, 12), new Trial("ope", 2, 12),
                    new Trial("pyro", 2, 12), new Trial("sonna", 4, 12), new Trial("zyra", 4, 12)));
            return List.copyOf(trials);
        }

        @SubscribeEvent
        public static void clientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || ended) return;
            Minecraft client = Minecraft.m_91087_();
            if (deadline == 0) deadline = System.nanoTime() + 600_000_000_000L;
            try {
                if (System.nanoTime() > deadline) throw new IllegalStateException("Tempo limite no cenário Forge");
                if (!askedWorld && client.f_91080_ != null && client.m_91265_() == null && client.f_91073_ == null) {
                    askedWorld = true;
                    client.f_91066_.f_92126_ = false;
                    System.out.println("SPM AUDIT preparando mundo integrado tela=" + client.f_91080_.getClass().getSimpleName());
                    CreateWorldScreen.m_232896_(client, new TitleScreen());
                }
                if (askedWorld && !startedWorld && client.f_91080_ instanceof CreateWorldScreen create) {
                    startedWorld = true;
                    var state = create.m_267748_();
                    state.m_267649_("Auditoria SPMovesets");
                    state.m_267616_(SelectedGameMode.CREATIVE);
                    state.m_267754_(Difficulty.NORMAL);
                    state.m_267759_("85114");
                    state.m_267770_(false);
                    var flat = state.m_267815_().stream()
                            .filter(preset -> preset.f_267398_().m_203565_(WorldPresets.f_226438_))
                            .findFirst().orElseThrow();
                    state.m_267576_(flat);
                    var createLevel = CreateWorldScreen.class.getDeclaredMethod("m_100972_");
                    createLevel.setAccessible(true);
                    createLevel.invoke(create);
                }
                if (client.f_91074_ == null || client.f_91073_ == null || client.f_91080_ != null) return;
                if (DISTANT && spectatorCamera == null) {
                    for (Entity candidate : client.f_91073_.m_104735_()) {
                        var name = candidate.m_7770_();
                        if (name == null || !name.getString().equals("AuditCamera")) continue;
                        spectatorCamera = candidate;
                        client.m_91118_(candidate);
                        client.f_91066_.f_92062_ = true;
                        System.out.println("SPM AUDIT CAMERA distant cerca de 37 blocos do conjurador");
                        break;
                    }
                }
                for (CastInput input; (input = INPUTS.poll()) != null;) {
                    String slot = "ABILITY_" + input.trial().slot();
                    Spmovesets.NETWORK_CHANNEL.sendToServer(new ChanneledAbilityPacket(ChanneledAbility.valueOf(slot), input.held()));
                    if (input.held()) {
                        Spmovesets.NETWORK_CHANNEL.sendToServer(new ActivateAbilityPacket(Ability.valueOf(slot)));
                        System.out.println("SPM AUDIT CAST " + input.trial().label() + " via canal Forge");
                    }
                }
                if ((nativeFinished && visualFinished && CAPTURES.isEmpty()) || failed) {
                    System.out.println("SPM AUDIT " + (failed ? "FAIL" : "PASS") + " suite");
                    ended = true;
                    client.m_91395_();
                }
            } catch (ReflectiveOperationException | RuntimeException failure) {
                failure.printStackTrace();
                System.out.println("SPM AUDIT FAIL client");
                ended = true;
                client.m_91395_();
            }
        }

        @SubscribeEvent
        public static void serverTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || failed) return;
            MinecraftServer server = event.getServer();
            var players = server.m_6846_().m_11314_();
            if (players.isEmpty()) return;
            try {
                if (++serverTicks == 20) {
                    setup(server);
                    if (VISUAL_ONLY) {
                        startVisual(server);
                    } else {
                        registerNativeTests(server);
                    }
                    ready = true;
                }
                if (!ready) return;
                if (!nativeFinished) checkNativeTests(server);
                if (nativeFinished && !visualFinished) {
                    captureFamilies(server, players.get(0));
                }
            } catch (ReflectiveOperationException | RuntimeException failure) {
                failure.printStackTrace();
                System.out.println("SPM AUDIT FAIL server");
                failed = true;
            }
        }

        private static void setup(MinecraftServer server) {
            for (String command : List.of(
                    "difficulty normal", "gamerule doMobSpawning false",
                    "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "weather clear",
                    "time set noon", "forceload add -16 -16 15 15",
                    "fill -12 149 -12 12 149 16 minecraft:smooth_stone",
                    "fill -12 150 15 12 157 15 minecraft:polished_deepslate",
                    "tp @a 0.5 150 -6.5 0 -2"
            )) command(server, command);
        }

        private static void registerNativeTests(MinecraftServer server) throws ReflectiveOperationException {
            for (String name : TEST_CLASSES) {
                var type = Class.forName("spmovesets.spmovesets.gametest." + name);
                for (var method : type.getDeclaredMethods()) {
                    if (method.isAnnotationPresent(net.minecraft.gametest.framework.GameTest.class)) {
                        GameTestRegistry.register(method, Set.of("spmovesets"));
                    }
                }
            }
            var functions = GameTestRegistry.m_127658_();
            if (functions.isEmpty()) throw new IllegalStateException("Nenhum GameTest original foi registrado");
            tests = GameTestRunner.m_127752_(functions, new BlockPos(96, 120, 96),
                    Rotation.NONE, server.m_129783_(), TICKER, 5);
            System.out.println("SPM AUDIT START nativos=" + functions.size());
        }

        private static void checkNativeTests(MinecraftServer server) {
            // Production Forge leaves the framework ticker to this isolated test fixture.
            TICKER.m_127790_();
            if (tests.stream().anyMatch(test -> !test.m_127641_())) return;
            int passed = 0;
            for (var test : tests) {
                if (test.m_127638_()) {
                    passed++;
                    System.out.println("SPM AUDIT GAMETEST PASS " + test.m_127633_());
                } else {
                    System.out.println("SPM AUDIT GAMETEST FAIL " + test.m_127633_() + " " + test.m_127642_());
                }
            }
            System.out.println("SPM AUDIT GAMETEST RESULT " + passed + "/" + tests.size());
            if (NATIVE_ONLY) {
                visualFinished = true;
                nativeFinished = true;
            } else {
                startVisual(server);
            }
        }

        private static void startVisual(MinecraftServer server) {
            command(server, "difficulty peaceful");
            command(server, "time set 12000");
            command(server, "gamerule announceAdvancements false");
            command(server, "item replace entity QuartzAudit weapon.mainhand with minecraft:air");
            if (DISTANT) command(server, "summon minecraft:armor_stand 16.5 159 -38.5 "
                    + "{CustomName:'{\"text\":\"AuditCamera\"}',Invisible:1b,Marker:1b,NoGravity:1b,Rotation:[23.0f,12.0f]}");
            System.out.println("SPM AUDIT VISUAL cases=" + TRIALS.size() + " output=" + OUTPUT);
            nativeFinished = true;
        }

        private static void captureFamilies(MinecraftServer server, net.minecraft.server.level.ServerPlayer player) {
            if (casts >= TRIALS.size()) {
                visualFinished = true;
                return;
            }
            Trial trial = TRIALS.get(casts);
            String fruit = trial.fruit();
            int releaseTick = 30 + trial.hold();
            switch (++visualTicks) {
                case 1 -> {
                    command(server, "tp QuartzAudit 0.5 150 -6.5 0 -2");
                    command(server, "summon spmovesets:training_dummy 0.5 150 2.5 {Invulnerable:1b,Tags:[\"audit_dummy\"]}");
                    for (String prior : FRUITS) {
                        if (!prior.equals(fruit)) AbilityProgress.revoke(player, prior);
                    }
                    AbilityProgress.grantFruitOnEat(player, fruit);
                    for (int slot = 2; slot <= trial.slot(); slot++) {
                        AbilityProgress.grant(player, FruitAbilityRegistry.advancementId(fruit, slot));
                    }
                    player.getCapability(Spmovesets.FRUIT_ABILITY).ifPresent(capability -> capability.setActive(true));
                    String identity = FruitUtils.getPlayerFruitType(player);
                    if (!fruit.equalsIgnoreCase(identity)) throw new IllegalStateException("Fruta esperada " + fruit + ", obtida " + identity);
                    System.out.println("SPM AUDIT FIXTURE " + trial.label() + " identidade=" + identity);
                }
                case 22 -> {
                    EnergyManager.addEnergy(player, EnergyManager.MAX_ENERGY);
                    energyBefore = EnergyManager.getEnergy(player.m_20148_());
                    minimumEnergy = energyBefore;
                    if (energyBefore < 50) throw new IllegalStateException("Energia insuficiente para o cenário " + fruit);
                }
                case 25 -> queueFrame(trial, "antes");
                case 30 -> INPUTS.add(new CastInput(trial, true));
                case 31, 33, 36, 39 -> queueFrame(trial, "pressionado");
                default -> { }
            }
            switch (visualTicks - releaseTick) {
                case -1 -> queueFrame(trial, "pre-soltura");
                case 0 -> INPUTS.add(new CastInput(trial, false));
                case 1, 3, 6, 10, 16, 24, 36, 52, 72, 104 -> queueFrame(trial, "apos-soltura");
                case 105 -> System.out.println("SPM AUDIT ENERGY " + trial.label() + " before=" + energyBefore
                        + " minimum=" + minimumEnergy);
                case 120 -> {
                    command(server, "kill @e[tag=audit_dummy]");
                    casts++;
                    visualTicks = 0;
                }
                default -> { }
            }
            if (visualTicks > 30 && visualTicks < releaseTick + 105) {
                minimumEnergy = Math.min(minimumEnergy, EnergyManager.getEnergy(player.m_20148_()));
            }
        }

        private static void queueFrame(Trial trial, String moment) {
            CAPTURES.add(String.format(Locale.ROOT, "%s-t%03d-%s", trial.label(), visualTicks, moment));
        }

        @SubscribeEvent
        public static void renderTick(TickEvent.RenderTickEvent event) {
            if (event.phase != TickEvent.Phase.END || CAPTURES.isEmpty()) return;
            var client = Minecraft.m_91087_();
            if (client.f_91073_ == null || client.f_91080_ != null) return;
            if (DISTANT && (spectatorCamera == null || client.m_91288_() != spectatorCamera)) return;
            String name = CAPTURES.poll();
            if (name == null) return;
            client.f_91065_.m_93076_().m_93795_(false);
            client.m_91300_().m_94919_();
            try (var image = Screenshot.m_92279_(client.m_91385_())) {
                Path directory = Files.createDirectories(OUTPUT);
                image.m_85066_(directory.resolve(name + ".png"));
                System.out.println("SPM AUDIT FRAME " + name);
            } catch (IOException failure) {
                failure.printStackTrace();
                failed = true;
            }
        }

        private static void command(MinecraftServer server, String command) {
            var source = server.m_129893_().m_81325_(4).m_81324_();
            server.m_129892_().m_230957_(source, command);
        }
    }
}
