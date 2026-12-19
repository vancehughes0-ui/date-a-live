package dev.clockwork.nightmare;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    private static final Map<Spirits.Type, SoundEvent> THEMES = new EnumMap<>(Spirits.Type.class);

    static {
        for (Spirits.Type t : Spirits.Type.values()) {
            Identifier id = ClockworkNightmare.id("theme_" + t.id());
            THEMES.put(t, Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
        }
    }

    private ModSounds() {}

    public static SoundEvent theme(Spirits.Type t) { return THEMES.get(t); }

    public static void init() {}
}
