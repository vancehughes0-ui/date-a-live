package dev.clockwork.nightmare;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** An item that casts one power when right-clicked (only while you are the Hour Spirit). */
public class PowerItem extends Item implements SpiritGrant {
    private final Powers.Power power;

    public PowerItem(Properties properties, Powers.Power power) {
        super(properties);
        this.power = power;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (!SpiritState.isSpirit(sp)) {
            sp.sendSystemMessage(Component.literal("Only the Hour Spirit can use this. Use the Midnight Dial first."));
            return InteractionResult.SUCCESS;
        }
        Powers.cast(sp, sl, power, sp.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }
}
