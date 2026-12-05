package dev.vfxlab;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;

public final class CopperFlameSword extends SwordItem {
    CopperFlameSword(Properties properties) {
        super(Tiers.IRON, properties.attributes(createAttributes(Tiers.IRON, 2, -2.4F)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack sword = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.isInWaterOrBubble()) {
            return InteractionResultHolder.pass(sword);
        }
        if (player instanceof ServerPlayer actor && !FlameCombo.start(actor, sword)) {
            return InteractionResultHolder.fail(sword);
        }
        // Timeline and swing belong to the server. Do not predict an extra swing on use.
        return InteractionResultHolder.consume(sword);
    }
}
