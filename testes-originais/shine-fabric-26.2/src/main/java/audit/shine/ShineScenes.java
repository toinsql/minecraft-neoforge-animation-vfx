package audit.shine;

import com.bloom.client.ShineMasterToggle;
import com.bloom.client.config.BloomConfig;
import com.bloom.client.experimental.config.ExperimentalConfigManager;
import com.bloom.client.experimental.weather.LightRainController;
import com.bloom.client.experimental.weather.NetherStormController;
import com.bloom.client.render.BloomPostProcessor;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.Level;

public final class ShineScenes implements FabricClientGameTest {
    private static final Path CAPTURES = Path.of(System.getProperty("audit.captureDir", "F:/Minecraft/Auditoria VFX/Shine/Fabric-26.2"));

    @Override
    public void runTest(ClientGameTestContext test) {
        try (var world = test.worldBuilder().setUseConsistentSettings(true).adjustSettings(settings -> {
            settings.setGameMode(SelectedGameMode.CREATIVE);
            settings.setDifficulty(Difficulty.PEACEFUL);
            settings.setAllowCommands(true);
            settings.setGenerateStructures(false);
            settings.setSeed("85114");
        }).create()) {
            var server = world.getServer();
            for (String command : new String[] {
                    "gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false",
                    "time set midnight", "weather clear", "forceload add -16 -16 15 15",
                    "fill -13 110 -13 13 110 15 minecraft:deepslate_tiles",
                    "fill -11 111 9 11 120 9 minecraft:polished_deepslate",
                    "fill -11 111 8 -11 120 -6 minecraft:polished_deepslate",
                    "fill 11 111 8 11 120 -6 minecraft:polished_deepslate",
                    "fill -2 111 4 2 114 4 minecraft:black_concrete",
                    "setblock -5 112 7 minecraft:glowstone",
                    "setblock 5 112 7 minecraft:sea_lantern",
                    "setblock 0 112 7 minecraft:sea_lantern",
                    "tp @a 0.5 111 -5.5 0 0"
            }) server.runCommand(command);
            world.getClientLevel().waitForChunksRender(240);
            test.runOnClient(client -> {
                client.options.pauseOnLostFocus = false;
                if (!client.gui.hud.isHidden()) client.gui.hud.toggle();
                if (!ShineMasterToggle.enabled()) ShineMasterToggle.toggle();
            });
            captureBloom(test);

            for (String command : new String[] {
                    "time set noon", "fill -12 110 -12 12 110 17 minecraft:stone",
                    "fill -8 111 0 8 112 14 minecraft:water",
                    "fill -6 113 11 6 113 11 minecraft:sandstone",
                    "fill -8 111 -2 8 116 -2 minecraft:air",
                    "tp @a 0.5 114 -2.5 0 25"
            }) server.runCommand(command);
            world.getClientLevel().waitForChunksRender(240);
            test.waitTicks(20);
            captureAmbient(test);
            captureLightRain(test);
            captureNether(test, server);
            captureEyes(test, server);
            System.out.println("SHINE AUDIT PASS suite");
        } catch (IOException error) {
            throw new IllegalStateException("Falha ao ler imagens capturadas pelo cliente", error);
        } finally {
            test.runOnClient(client -> {
                ExperimentalConfigManager.resetPreview();
                LightRainController.stopForced();
                NetherStormController.stopForced();
                if (!ShineMasterToggle.enabled()) ShineMasterToggle.toggle();
                setBloom(true);
            });
        }
    }

    private static void captureBloom(ClientGameTestContext test) throws IOException {
        test.runOnClient(client -> setBloom(false));
        test.waitTicks(18);
        Path before = capture(test, "01-bloom-off");
        test.runOnClient(client -> setBloom(true));
        test.waitTicks(36);
        Path after = capture(test, "02-bloom-on");
        int changed = compare(before, after);
        require(changed > 250, "diferença visual insuficiente na composição do bloom");
        System.out.println("SHINE AUDIT PASS bloom ligado/desligado pixelsAlterados=" + changed);
    }

    private static void captureAmbient(ClientGameTestContext test) throws IOException {
        test.runOnClient(client -> shineOff());
        test.waitTicks(16);
        Path before = capture(test, "03-agua-shine-off");
        test.runOnClient(client -> {
            if (!ShineMasterToggle.enabled()) ShineMasterToggle.toggle();
        });
        test.waitTicks(24);
        Path after = capture(test, "04-agua-shine-on");
        System.out.println("SHINE AUDIT OBS water cena com master toggle pixelsAlterados=" + compare(before, after));
    }

    private static void captureLightRain(ClientGameTestContext test) {
        test.runOnClient(client -> {
            var config = ExperimentalConfigManager.get();
            config.enabled = true;
            config.lightRainEnabled = true;
            config.lightRainNaturalEvents = false;
            config.lightRainFadeInSeconds = 0.5;
            config.lightRainFadeOutSeconds = 0.5;
            ExperimentalConfigManager.preview(config);
            LightRainController.startForced();
        });
        test.waitTicks(32);
        float intensity = test.computeOnClient(client -> LightRainController.intensity(client.level));
        require(intensity > 0.3F, "chuva leve forçada sem intensidade " + intensity);
        capture(test, "05-chuva-leve");
        test.runOnClient(client -> LightRainController.stopForced());
        test.waitTicks(40);
        require(test.computeOnClient(client -> LightRainController.intensity(client.level)) < 0.01F,
                "chuva leve permaneceu ativa após desligar");
        System.out.println("SHINE AUDIT PASS chuva leve iniciou, renderizou e dissipou intensidade=" + intensity);
    }

    private static void captureNether(ClientGameTestContext test, TestServerContext server) {
        server.runCommand("execute in minecraft:the_nether run tp @a 0.5 119 0.5 0 0");
        test.waitFor(client -> client.level != null && client.level.dimension().equals(Level.NETHER), 400);
        server.runCommand("execute in minecraft:the_nether run fill -7 119 -5 7 124 8 minecraft:air");
        server.runCommand("execute in minecraft:the_nether run fill -7 118 -5 7 118 8 minecraft:netherrack");
        test.waitTicks(20);
        capture(test, "06-nether-sem-temporal");
        test.runOnClient(client -> {
            require(LightRainController.intensity(client.level) == 0, "chuva do Overworld atravessou a dimensão");
            var config = ExperimentalConfigManager.get();
            config.enabled = true;
            config.netherStormEnabled = true;
            config.netherStormFadeSeconds = 1.0;
            config.netherStormMinSeconds = 1800;
            config.netherStormMaxSeconds = 1800;
            ExperimentalConfigManager.preview(config);
            NetherStormController.startForced();
        });
        test.waitTicks(72);
        float intensity = test.computeOnClient(client -> NetherStormController.intensity(client.level));
        require(intensity > 0.05F, "tempestade do Nether sem intensidade " + intensity);
        capture(test, "07-nether-com-temporal");
        server.runCommand("execute in minecraft:the_end run tp @a 100.5 53 0.5 90 0");
        test.waitFor(client -> client.level != null && client.level.dimension().equals(Level.END), 400);
        require(test.computeOnClient(client -> NetherStormController.intensity(client.level)) == 0,
                "tempestade do Nether atravessou para o End");
        test.waitTicks(22);
        capture(test, "08-end");
        System.out.println("SHINE AUDIT PASS dimensões Overworld, Nether e End intensidadeNether=" + intensity);
    }

    private static void shineOff() {
        if (ShineMasterToggle.enabled()) ShineMasterToggle.toggle();
    }

    private static void captureEyes(ClientGameTestContext test, TestServerContext server) {
        server.runCommand("difficulty normal");
        String end = "execute in minecraft:the_end run ";
        for (String command : new String[] {
                "forceload add 96 -16 111 15", "fill 96 83 -8 106 83 7 minecraft:polished_blackstone",
                "fill 96 84 6 106 91 6 minecraft:polished_blackstone",
                "summon minecraft:enderman 100.5 84 1.5 {NoAI:1b,Silent:1b,Rotation:[180.0f,0.0f]}",
                "tp @a 100.5 84 -4.5 0 0"
        }) server.runCommand(end + command);
        test.waitFor(client -> {
            for (var entity : client.level.entitiesForRendering()) {
                if (entity instanceof EnderMan) return true;
            }
            return false;
        }, 160);
        test.waitTicks(12);
        capture(test, "09-olhos-escuro");
        server.runCommand(end + "setblock 104 85 2 minecraft:lantern");
        test.waitTicks(18);
        capture(test, "10-olhos-lanterna");
        server.runCommand("difficulty peaceful");
        System.out.println("SHINE AUDIT OBS olhos de Enderman com duas condições de iluminação");
    }

    private static Path capture(ClientGameTestContext test, String name) {
        return test.takeScreenshot(TestScreenshotOptions.of(name).withDestinationDir(CAPTURES));
    }

    private static int compare(Path first, Path second) throws IOException {
        var a = ImageIO.read(first.toFile());
        var b = ImageIO.read(second.toFile());
        require(a != null && b != null && a.getWidth() == b.getWidth() && a.getHeight() == b.getHeight(),
                "capturas incompatíveis");
        int changed = 0;
        int[] shifts = {0, 8, 16};
        for (int y = a.getHeight() / 8; y < a.getHeight() * 7 / 8; y++) {
            for (int x = a.getWidth() / 8; x < a.getWidth() * 7 / 8; x++) {
                int left = a.getRGB(x, y), right = b.getRGB(x, y);
                int delta = 0;
                for (int shift : shifts) {
                    delta += Math.abs((left >>> shift & 255) - (right >>> shift & 255));
                }
                if (delta > 15) changed++;
            }
        }
        return changed;
    }

    private static void require(boolean condition, String description) {
        if (!condition) throw new IllegalStateException(description);
    }

    private static void setBloom(boolean enabled) {
        if (BloomConfig.get().enabled != enabled) BloomPostProcessor.toggleFromKeybind();
    }
}
