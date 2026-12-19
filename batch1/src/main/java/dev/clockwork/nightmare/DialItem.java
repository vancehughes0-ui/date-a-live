package dev.clockwork.nightmare;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Right-click: become the Hour Spirit (gives your power items). Right-click again: return to normal. */
public class DialItem extends Item {
    public DialItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (SpiritState.isSpirit(sp)) {
            Powers.dismiss(sp);
        } else {
            Powers.transform(sp, sl);
        }
        return InteractionResult.SUCCESS;
    }
}
