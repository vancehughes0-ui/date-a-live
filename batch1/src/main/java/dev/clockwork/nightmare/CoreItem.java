package dev.clockwork.nightmare;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Right-click to become a spirit; right-click again to return to normal. */
public class CoreItem extends Item {
    private final Spirits.Type type;

    public CoreItem(Properties properties, Spirits.Type type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (SpiritState.isSpirit(sp)) {
            Powers.dismiss(sp);
        } else {
            Spirits.transform(sp, sl, type);
        }
        return InteractionResult.SUCCESS;
    }
}
