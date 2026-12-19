package dev.clockwork.nightmare;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Original elemental "spirit" archetypes, each with three abilities. */
public final class Spirits {
    public enum Type {
        TIME("Hour Spirit", 0xD4AF37),
        FROST("Frost Spirit", 0x7FD6FF),
        EMBER("Ember Spirit", 0xFF5A1F),
        GALE("Gale Spirit", 0x9FE8C0),
        STORM("Storm Spirit", 0xF5E050),
        SONG("Song Spirit", 0x7B5CFF),
        SHADE("Shade Spirit", 0x3A2A55),
        RADIANCE("Radiance Spirit", 0xFFFFFF),
        GRAVITY("Gravity Spirit", 0x8888AA),
        MIMIC("Mimic Spirit", 0x66CC66),
        TERRA("Terra Spirit", 0x9B7B4B),
        WARP("Warp Spirit", 0xB05CE0),
        LIFE("Life Spirit", 0x57C84D),
        KEEPER("Keeper", 0xFF8FA3);

        public final String title;
        public final int color;

        Type(String title, int color) {
            this.title = title;
            this.color = color;
        }

        public String id() { return name().toLowerCase(); }
    }

    public interface Cast { boolean run(ServerPlayer sp, ServerLevel sl); }

    public record Ability(Type type, String id, String label, int cooldown, Cast cast) {}

    private record Fx(Holder<MobEffect> effect, int ticks, int amp) {}

    public static final List<Ability> ABILITIES = new ArrayList<>();

    private static Fx fx(Holder<MobEffect> e, int ticks, int amp) { return new Fx(e, ticks, amp); }

    private static void add(Type t, String id, String label, int cd, Cast c) {
        ABILITIES.add(new Ability(t, id, label, cd, c));
    }

    static {
        // FROST
        add(Type.FROST, "frost_lance", "Frost Lance", 60, hit(ParticleTypes.SNOWFLAKE, false,
                fx(MobEffects.SLOWNESS, 100, 4), fx(MobEffects.WEAKNESS, 100, 1), fx(MobEffects.MINING_FATIGUE, 100, 1)));
        add(Type.FROST, "blizzard", "Blizzard", 160, area(7, ParticleTypes.SNOWFLAKE, false,
                fx(MobEffects.SLOWNESS, 100, 3), fx(MobEffects.BLINDNESS, 40, 0)));
        add(Type.FROST, "ice_armor", "Ice Armor", 240, self(ParticleTypes.SNOWFLAKE,
                fx(MobEffects.RESISTANCE, 200, 2), fx(MobEffects.ABSORPTION, 200, 2)));
        // EMBER
        add(Type.EMBER, "fire_bolt", "Fire Bolt", 50, hit(ParticleTypes.FLAME, true,
                fx(MobEffects.INSTANT_DAMAGE, 1, 0)));
        add(Type.EMBER, "flame_burst", "Flame Burst", 160, area(6, ParticleTypes.FLAME, true,
                fx(MobEffects.INSTANT_DAMAGE, 1, 0)));
        add(Type.EMBER, "phoenix_mend", "Phoenix Mend", 300, self(ParticleTypes.FLAME,
                fx(MobEffects.REGENERATION, 200, 2), fx(MobEffects.FIRE_RESISTANCE, 600, 0), fx(MobEffects.ABSORPTION, 200, 1)));
        // GALE
        add(Type.GALE, "updraft", "Updraft", 80, hit(ParticleTypes.CLOUD, false, fx(MobEffects.LEVITATION, 60, 1)));
        add(Type.GALE, "tailwind", "Tailwind", 200, self(ParticleTypes.CLOUD,
                fx(MobEffects.SPEED, 200, 2), fx(MobEffects.SLOW_FALLING, 400, 0), fx(MobEffects.JUMP_BOOST, 200, 1)));
        add(Type.GALE, "cyclone", "Cyclone", 180, area(6, ParticleTypes.CLOUD, false,
                fx(MobEffects.LEVITATION, 50, 0), fx(MobEffects.NAUSEA, 100, 0)));
        // STORM
        add(Type.STORM, "arc_bolt", "Arc Bolt", 50, hit(ParticleTypes.ELECTRIC_SPARK, false,
                fx(MobEffects.INSTANT_DAMAGE, 1, 1), fx(MobEffects.SLOWNESS, 20, 3)));
        add(Type.STORM, "thunderclap", "Thunderclap", 160, area(8, ParticleTypes.ELECTRIC_SPARK, false,
                fx(MobEffects.INSTANT_DAMAGE, 1, 0), fx(MobEffects.GLOWING, 60, 0)));
        add(Type.STORM, "overcharge", "Overcharge", 240, self(ParticleTypes.ELECTRIC_SPARK,
                fx(MobEffects.STRENGTH, 200, 1), fx(MobEffects.SPEED, 200, 1), fx(MobEffects.HASTE, 200, 1)));
        // SONG
        add(Type.SONG, "lullaby", "Lullaby", 200, area(10, ParticleTypes.NOTE, false,
                fx(MobEffects.SLOWNESS, 120, 4), fx(MobEffects.WEAKNESS, 120, 2)));
        add(Type.SONG, "charm_verse", "Charm Verse", 100, hit(ParticleTypes.NOTE, false,
                fx(MobEffects.SLOWNESS, 100, 6), fx(MobEffects.WEAKNESS, 100, 4), fx(MobEffects.GLOWING, 100, 0)));
        add(Type.SONG, "anthem", "Anthem", 260, allies(10, ParticleTypes.NOTE,
                fx(MobEffects.REGENERATION, 200, 1), fx(MobEffects.STRENGTH, 200, 0), fx(MobEffects.SPEED, 200, 0)));
        // SHADE
        add(Type.SHADE, "dark_pulse", "Dark Pulse", 60, hit(ParticleTypes.SMOKE, false,
                fx(MobEffects.INSTANT_DAMAGE, 1, 1), fx(MobEffects.DARKNESS, 100, 0)));
        add(Type.SHADE, "shade_veil", "Shade Veil", 240, self(ParticleTypes.SMOKE,
                fx(MobEffects.INVISIBILITY, 300, 0), fx(MobEffects.SPEED, 300, 1), fx(MobEffects.NIGHT_VISION, 300, 0)));
        add(Type.SHADE, "eclipse", "Eclipse", 220, area(8, ParticleTypes.SMOKE, false,
                fx(MobEffects.BLINDNESS, 100, 0), fx(MobEffects.DARKNESS, 140, 0), fx(MobEffects.SLOWNESS, 100, 1)));
        // RADIANCE
        add(Type.RADIANCE, "light_beam", "Light Beam", 50, hit(ParticleTypes.END_ROD, false,
                fx(MobEffects.INSTANT_DAMAGE, 1, 1), fx(MobEffects.GLOWING, 160, 0)));
        add(Type.RADIANCE, "halo_ward", "Halo Ward", 260, allies(8, ParticleTypes.END_ROD,
                fx(MobEffects.ABSORPTION, 300, 3), fx(MobEffects.RESISTANCE, 200, 1)));
        add(Type.RADIANCE, "flare", "Flare", 180, area(10, ParticleTypes.END_ROD, false,
                fx(MobEffects.GLOWING, 200, 0), fx(MobEffects.BLINDNESS, 60, 0)));
        // GRAVITY
        add(Type.GRAVITY, "weigh_down", "Weigh Down", 80, hit(ParticleTypes.ENCHANT, false,
                fx(MobEffects.SLOWNESS, 200, 6), fx(MobEffects.MINING_FATIGUE, 200, 3), fx(MobEffects.WEAKNESS, 200, 2)));
        add(Type.GRAVITY, "weightless", "Weightless", 180, area(8, ParticleTypes.ENCHANT, false,
                fx(MobEffects.LEVITATION, 80, 0)));
        add(Type.GRAVITY, "anchor", "Anchor", 260, self(ParticleTypes.ENCHANT,
                fx(MobEffects.RESISTANCE, 300, 3), fx(MobEffects.SLOWNESS, 300, 1)));
        // MIMIC
        add(Type.MIMIC, "veil_of_faces", "Veil of Faces", 240, self(ParticleTypes.WITCH,
                fx(MobEffects.INVISIBILITY, 400, 0), fx(MobEffects.SPEED, 400, 1)));
        add(Type.MIMIC, "copycat", "Copycat", 200, copycat());
        add(Type.MIMIC, "mislead", "Mislead", 120, hit(ParticleTypes.WITCH, false,
                fx(MobEffects.NAUSEA, 200, 0), fx(MobEffects.BLINDNESS, 100, 0), fx(MobEffects.SLOWNESS, 100, 1)));
        // TERRA
        add(Type.TERRA, "stone_skin", "Stone Skin", 300, self(ParticleTypes.CRIT,
                fx(MobEffects.RESISTANCE, 400, 3), fx(MobEffects.ABSORPTION, 400, 3), fx(MobEffects.SLOWNESS, 400, 0)));
        add(Type.TERRA, "quake", "Quake", 180, area(6, ParticleTypes.CRIT, false,
                fx(MobEffects.SLOWNESS, 100, 3), fx(MobEffects.INSTANT_DAMAGE, 1, 0)));
        add(Type.TERRA, "rockfall", "Rockfall", 70, hit(ParticleTypes.CRIT, false,
                fx(MobEffects.INSTANT_DAMAGE, 1, 1), fx(MobEffects.SLOWNESS, 100, 4)));
        // WARP
        add(Type.WARP, "blink", "Blink", 60, blink());
        add(Type.WARP, "rift_trap", "Rift Trap", 140, hit(ParticleTypes.PORTAL, false,
                fx(MobEffects.SLOWNESS, 100, 9), fx(MobEffects.WEAKNESS, 100, 3)));
        add(Type.WARP, "fold_barrier", "Fold Barrier", 260, allies(6, ParticleTypes.PORTAL,
                fx(MobEffects.RESISTANCE, 200, 3)));
        // LIFE
        add(Type.LIFE, "bloom", "Bloom", 240, allies(10, ParticleTypes.HAPPY_VILLAGER,
                fx(MobEffects.REGENERATION, 200, 2), fx(MobEffects.ABSORPTION, 200, 1)));
        add(Type.LIFE, "thorn_snare", "Thorn Snare", 120, hit(ParticleTypes.HAPPY_VILLAGER, false,
                fx(MobEffects.POISON, 100, 1), fx(MobEffects.SLOWNESS, 100, 3)));
        add(Type.LIFE, "wild_growth", "Wild Growth", 260, self(ParticleTypes.HAPPY_VILLAGER,
                fx(MobEffects.SATURATION, 20, 4), fx(MobEffects.REGENERATION, 100, 1)));
        // KEEPER
        add(Type.KEEPER, "mending_flame", "Mending Flame", 240, self(ParticleTypes.FLAME,
                fx(MobEffects.REGENERATION, 200, 3), fx(MobEffects.FIRE_RESISTANCE, 600, 0)));
        add(Type.KEEPER, "seal", "Seal", 140, seal());
        add(Type.KEEPER, "borrow", "Borrow", 300, borrow());
    }

    private Spirits() {}

    public static List<Ability> abilitiesOf(Type t) {
        List<Ability> out = new ArrayList<>();
        for (Ability a : ABILITIES) if (a.type() == t) out.add(a);
        return out;
    }

    // ---------- helpers ----------
    private static void apply(LivingEntity e, Fx... fx) {
        for (Fx f : fx) e.addEffect(new MobEffectInstance(f.effect(), f.ticks(), f.amp()));
    }

    private static void burst(ServerLevel sl, ParticleOptions pt, Entity e) {
        sl.sendParticles(pt, e.getX(), e.getY() + 1.0, e.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
    }

    private static LivingEntity target(ServerPlayer sp, ServerLevel sl, ParticleOptions trail) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle();
        for (double d = 1.0; d <= 40.0; d += 0.5) {
            Vec3 p = eye.add(look.scale(d));
            BlockPos bp = BlockPos.containing(p);
            if (!sl.getBlockState(bp).getCollisionShape(sl, bp).isEmpty()) break;
            sl.sendParticles(trail, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            AABB box = new AABB(p, p).inflate(0.6);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
                return e;
            }
        }
        sp.sendSystemMessage(Component.literal("Nothing in your sights."));
        return null;
    }

    private static Cast hit(ParticleOptions pt, boolean fire, Fx... fx) {
        return (sp, sl) -> {
            LivingEntity t = target(sp, sl, pt);
            if (t == null) return false;
            apply(t, fx);
            if (fire) t.setRemainingFireTicks(100);
            burst(sl, pt, t);
            return true;
        };
    }

    private static Cast area(double r, ParticleOptions pt, boolean fire, Fx... fx) {
        return (sp, sl) -> {
            AABB box = sp.getBoundingBox().inflate(r);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
                apply(e, fx);
                if (fire) e.setRemainingFireTicks(100);
                burst(sl, pt, e);
            }
            for (int i = 0; i < 48; i++) {
                double a = i / 48.0 * Math.PI * 2;
                sl.sendParticles(pt, sp.getX() + Math.cos(a) * r, sp.getY() + 0.3, sp.getZ() + Math.sin(a) * r, 1, 0, 0.1, 0, 0);
            }
            return true;
        };
    }

    private static Cast self(ParticleOptions pt, Fx... fx) {
        return (sp, sl) -> {
            apply(sp, fx);
            burst(sl, pt, sp);
            return true;
        };
    }

    private static Cast allies(double r, ParticleOptions pt, Fx... fx) {
        return (sp, sl) -> {
            apply(sp, fx);
            burst(sl, pt, sp);
            AABB box = sp.getBoundingBox().inflate(r);
            for (Player p : sl.getEntitiesOfClass(Player.class, box, p -> p != sp && p.isAlive())) {
                apply(p, fx);
                burst(sl, pt, p);
            }
            return true;
        };
    }

    private static Cast blink() {
        return (sp, sl) -> {
            Vec3 eye = sp.getEyePosition();
            Vec3 look = sp.getLookAngle();
            Vec3 dest = sp.position();
            for (double d = 1.0; d <= 12.0; d += 0.5) {
                Vec3 p = eye.add(look.scale(d));
                BlockPos bp = BlockPos.containing(p);
                if (!sl.getBlockState(bp).getCollisionShape(sl, bp).isEmpty()) break;
                dest = new Vec3(p.x, p.y - sp.getEyeHeight(), p.z);
            }
            sl.sendParticles(ParticleTypes.PORTAL, sp.getX(), sp.getY() + 1, sp.getZ(), 30, 0.3, 0.6, 0.3, 0.2);
            sp.teleportTo(dest.x, dest.y, dest.z);
            sp.fallDistance = 0;
            return true;
        };
    }

    private static Cast copycat() {
        return (sp, sl) -> {
            LivingEntity t = target(sp, sl, ParticleTypes.WITCH);
            if (t == null) return false;
            List<MobEffectInstance> copy = new ArrayList<>(t.getActiveEffects());
            if (copy.isEmpty()) {
                sp.sendSystemMessage(Component.literal("It has no effects to copy."));
                return false;
            }
            for (MobEffectInstance m : copy) sp.addEffect(new MobEffectInstance(m));
            return true;
        };
    }

    private static Cast seal() {
        return (sp, sl) -> {
            LivingEntity t = target(sp, sl, ParticleTypes.FLAME);
            if (t == null) return false;
            apply(t, fx(MobEffects.WEAKNESS, 160, 3), fx(MobEffects.SLOWNESS, 160, 2));
            sp.heal(8.0f);
            burst(sl, ParticleTypes.FLAME, t);
            return true;
        };
    }

    private static Cast borrow() {
        return (sp, sl) -> {
            List<Ability> pool = new ArrayList<>();
            for (Ability a : ABILITIES) if (!a.id().equals("borrow")) pool.add(a);
            Ability pick = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
            sp.sendSystemMessage(Component.literal("Borrowed: " + pick.label()));
            return pick.cast().run(sp, sl);
        };
    }

    // ---------- transformation ----------
    public static ParticleOptions auraParticle(Type t) {
        return switch (t) {
            case FROST -> ParticleTypes.SNOWFLAKE;
            case EMBER, KEEPER -> ParticleTypes.FLAME;
            case GALE -> ParticleTypes.CLOUD;
            case STORM -> ParticleTypes.ELECTRIC_SPARK;
            case SONG -> ParticleTypes.NOTE;
            case RADIANCE -> ParticleTypes.END_ROD;
            case GRAVITY -> ParticleTypes.ENCHANT;
            case MIMIC -> ParticleTypes.WITCH;
            case TERRA -> ParticleTypes.CRIT;
            case WARP -> ParticleTypes.PORTAL;
            case LIFE -> ParticleTypes.HAPPY_VILLAGER;
            default -> ParticleTypes.SMOKE;
        };
    }

    public static void aura(ServerPlayer sp, ServerLevel sl) {
        Type t = Type.values()[SpiritState.getType(sp)];
        sl.sendParticles(auraParticle(t), sp.getX(), sp.getY() + 1.0, sp.getZ(), 3, 0.35, 0.6, 0.35, 0.01);
    }

    public static void transform(ServerPlayer sp, ServerLevel sl, Type type) {
        SpiritState.set(sp, 1);
        SpiritState.setType(sp, type.ordinal());
        sl.playSound(null, sp.blockPosition(), ModSounds.theme(type), SoundSource.PLAYERS, 1.0f, 1.0f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.2f, 0.7f);
        sl.sendParticles(auraParticle(type), sp.getX(), sp.getY() + 1.0, sp.getZ(), 50, 0.5, 1.0, 0.5, 0.1);
        sp.sendSystemMessage(Component.literal("You become the " + type.title + "."));
        for (Ability a : abilitiesOf(type)) {
            sp.getInventory().add(new ItemStack(ModItems.ABILITY_ITEMS.get(a.id())));
        }
    }

    public static void cast(ServerPlayer sp, ServerLevel sl, Ability a, ItemStack stack) {
        if (a.cast().run(sp, sl)) {
            sl.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1f, 1f);
            if (a.cooldown() > 0) sp.getCooldowns().addCooldown(stack, a.cooldown());
        }
    }
}
