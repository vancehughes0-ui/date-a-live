package dev.clockwork.nightmare;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class ClockworkNightmare implements ModInitializer {
    public static final String MOD_ID = "clockwork_nightmare";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        SpiritState.init();
        ModSounds.init();
        ModItems.init();
        Powers.registerTicks();
    }
}
