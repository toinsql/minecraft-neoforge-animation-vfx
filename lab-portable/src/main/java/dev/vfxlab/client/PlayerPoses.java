package dev.vfxlab.client;

import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.MirrorModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.enums.PlayState;
import dev.vfxlab.AbilityCue;
import dev.vfxlab.ComboCue;
import dev.vfxlab.VfxLab;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

final class PlayerPoses {
    private static final ResourceLocation LAYER = VfxLab.id("ability_pose");

    private PlayerPoses() {}

    static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1500, PoseController::new);
    }

    static void play(AbstractClientPlayer player, AbilityCue cue, long age) {
        play(player, cue.effect().path(), age);
    }

    static void play(AbstractClientPlayer player, String clip, float age) {
        trigger(player, clip, Math.max(0, age), false);
    }

    static void playStorm(AbstractClientPlayer player, ComboCue cue, long age) {
        trigger(player, "storm_combo", age, cue.leftHanded());
    }

    static void sampleStorm(AbstractClientPlayer player, ComboCue cue, float age, float partialTick) {
        trigger(player, "storm_combo", age - partialTick, cue.leftHanded());
    }

    private static void trigger(AbstractClientPlayer player, String clip, float offset, boolean leftHanded) {
        if (PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof PoseController controller) {
            boolean storm = clip.equals("storm_combo");
            controller.mirror.enabled = storm && leftHanded;
            controller.setFirstPersonMode(storm ? FirstPersonMode.THIRD_PERSON_MODEL : FirstPersonMode.NONE);
            controller.setFirstPersonFollowsCamera(storm);
            if (storm) controller.setFirstPersonConfiguration(
                    new FirstPersonConfiguration(true, true, !leftHanded, leftHanded));
            controller.triggerAnimation(VfxLab.id(clip), offset);
        }
    }

    static void stop(AbstractClientPlayer player) {
        if (PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof PlayerAnimationController controller) {
            controller.stopTriggeredAnimation();
        }
    }

    private static final class PoseController extends PlayerAnimationController {
        private final MirrorModifier mirror = new MirrorModifier();

        private PoseController(AbstractClientPlayer player) {
            super(player, (controller, state, setter) -> PlayState.STOP);
            mirror.enabled = false;
            addModifierLast(mirror);
        }
    }
}
