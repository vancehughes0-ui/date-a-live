package dev.clockwork.nightmare;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class AbilityItem extends Item implements SpiritGrant {
    private final Spirits.Ability ability;

    public AbilityItem(Properties properties, Spirits.Ability ability) {
        super(properties);
        this.ability = ability;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (!SpiritState.isSpirit(sp) || SpiritState.getType(sp) != ability.type().ordinal()) {
            sp.sendSystemMessage(Component.literal("This belongs to the " + ability.type().title + ". Use its core first."));
            return InteractionResult.SUCCESS;
        }
        Spirits.cast(sp, sl, ability, sp.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }
}
