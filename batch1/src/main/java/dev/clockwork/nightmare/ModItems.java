package dev.clockwork.nightmare;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class ModItems {
    public static final Item MIDNIGHT_DIAL = register("midnight_dial",
            p -> new DialItem(p.stacksTo(1).rarity(Rarity.EPIC)));
    public static final Item HOUR_PISTOL = register("hour_pistol",
            p -> new PowerItem(p.stacksTo(1).rarity(Rarity.RARE), Powers.Power.SLOWING_SHOT));

    public static final Map<Powers.Power, Item> BULLETS = new EnumMap<>(Powers.Power.class);
    public static final Map<Spirits.Type, Item> CORES = new EnumMap<>(Spirits.Type.class);
    public static final Map<String, Item> ABILITY_ITEMS = new HashMap<>();

    static {
        for (Powers.Power pw : Powers.Power.values()) {
            if (pw == Powers.Power.SLOWING_SHOT) continue;
            BULLETS.put(pw, register(pw.name().toLowerCase() + "_bullet",
                    p -> new PowerItem(p.stacksTo(1).rarity(Rarity.RARE), pw)));
        }
        for (Spirits.Type t : Spirits.Type.values()) {
            if (t == Spirits.Type.TIME) continue;
            CORES.put(t, register(t.id() + "_core", p -> new CoreItem(p.stacksTo(1).rarity(Rarity.EPIC), t)));
        }
        for (Spirits.Ability a : Spirits.ABILITIES) {
            ABILITY_ITEMS.put(a.id(), register(a.id(), p -> new AbilityItem(p.stacksTo(1).rarity(Rarity.RARE), a)));
        }
    }

    private ModItems() {}

    private static Item register(String name, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ClockworkNightmare.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
            output.accept(MIDNIGHT_DIAL);
            output.accept(HOUR_PISTOL);
            BULLETS.values().forEach(output::accept);
            CORES.values().forEach(output::accept);
            ABILITY_ITEMS.values().forEach(output::accept);
        });
    }
}
