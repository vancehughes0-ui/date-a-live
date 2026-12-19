package dev.clockwork.nightmare;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Powers {
    public enum Power {
        QUICKENING("I - Quickening", 60),
        SLOWING_SHOT("II - Slowing Shot", 40),
        ECHO("III - Echo", 120),
        REWIND("IV - Rewind", 200),
        FORESIGHT("V - Foresight", 160),
        HINDSIGHT("VI - Hindsight", 40),
        STASIS("VII - Stasis", 300),
        LEAP_FORWARD("XI - Leap Forward", 200),
        SEND_BACK("XII - Send Back", 200);

        public final String label;
        public final int cooldown;

        Power(String label, int cooldown) {
            this.label = label;
            this.cooldown = cooldown;
        }
    }

    private record Snapshot(ServerLevel level, double x, double y, double z, float health) {}

    private static final Map<UUID, ArrayDeque<Snapshot>> HISTORY = new HashMap<>();
    private static final Map<UUID, ArrayDeque<Vec3>> MOB_HISTORY = new HashMap<>();
    private static final int MAX_SNAPSHOTS = 24;

    private Powers() {}

    public static void registerTicks() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            boolean anySpirit = false;
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                if (!SpiritState.isSpirit(sp)) {
                    HISTORY.remove(sp.getUUID());
                    continue;
                }
                anySpirit = true;
                ServerLevel sl = (ServerLevel) sp.level();
                int t = sp.tickCount;

                if (t % 5 == 0) {
                    ArrayDeque<Snapshot> q = HISTORY.computeIfAbsent(sp.getUUID(), k -> new ArrayDeque<>());
                    q.addLast(new Snapshot(sl, sp.getX(), sp.getY(), sp.getZ(), sp.getHealth()));
                    while (q.size() > MAX_SNAPSHOTS) q.removeFirst();

                    // remember where nearby creatures were, so Send Back can rewind them
                    AABB area = sp.getBoundingBox().inflate(32.0);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, area, e -> e != sp && !(e instanceof Player))) {
                        ArrayDeque<Vec3> mq = MOB_HISTORY.computeIfAbsent(e.getUUID(), k -> new ArrayDeque<>());
                        mq.addLast(new Vec3(e.getX(), e.getY(), e.getZ()));
                        while (mq.size() > MAX_SNAPSHOTS) mq.removeFirst();
                    }
                }
                if (t % 20 == 0) {
                    sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, true, false));
                }
                if (t % 4 == 0) {
                    Spirits.aura(sp, sl);
                }
            }
            if (!anySpirit && !MOB_HISTORY.isEmpty()) MOB_HISTORY.clear();
        });
    }

    public static void transform(ServerPlayer sp, ServerLevel sl) {
        SpiritState.set(sp, 1);
        SpiritState.setType(sp, 0);
        sl.playSound(null, sp.blockPosition(), ModSounds.theme(Spirits.Type.TIME), SoundSource.PLAYERS, 1.0f, 1.0f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5f, 0.5f);
        sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 0.5, 1.0, 0.5, 0.1);
        sp.sendSystemMessage(Component.literal("Midnight strikes. You are the Hour Spirit."));
        sp.getInventory().add(new ItemStack(ModItems.HOUR_PISTOL));
        for (Power p : Power.values()) {
            if (p == Power.SLOWING_SHOT) continue;
            sp.getInventory().add(new ItemStack(ModItems.BULLETS.get(p)));
        }
    }

    public static void dismiss(ServerPlayer sp) {
        SpiritState.set(sp, 0);
        SpiritState.setType(sp, 0);
        var inv = sp.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof SpiritGrant) inv.setItem(i, ItemStack.EMPTY);
        }
        sp.sendSystemMessage(Component.literal("The clock fades. You are mortal again."));
    }

    public static void cast(ServerPlayer sp, ServerLevel sl, Power power, ItemStack stack) {
        boolean ok = true;
        switch (power) {
            case QUICKENING -> {
                sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 3));
                sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 2));
                sp.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 200, 1));
            }
            case SLOWING_SHOT -> ok = slowingShot(sp, sl);
            case ECHO -> ok = echo(sp, sl);
            case REWIND -> ok = rewind(sp, sl);
            case FORESIGHT -> foresight(sp, sl);
            case HINDSIGHT -> ok = hindsight(sp, sl);
            case STASIS -> stasis(sp, sl);
            case LEAP_FORWARD -> ok = leapForward(sp, sl);
            case SEND_BACK -> ok = sendBack(sp, sl);
        }
        if (ok) {
            sl.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1f, 1f);
            if (power.cooldown > 0) sp.getCooldowns().addCooldown(stack, power.cooldown);
        }
    }

    private static LivingEntity findTarget(ServerPlayer sp, ServerLevel sl) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle();
        for (double d = 1.0; d <= 40.0; d += 0.5) {
            Vec3 p = eye.add(look.scale(d));
            BlockPos bp = BlockPos.containing(p);
            if (!sl.getBlockState(bp).getCollisionShape(sl, bp).isEmpty()) break;
            sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            AABB box = new AABB(p, p).inflate(0.6);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
                return e;
            }
        }
        sp.sendSystemMessage(Component.literal("The bullet finds nothing."));
        return null;
    }

    private static boolean slowingShot(ServerPlayer sp, ServerLevel sl) {
        LivingEntity hit = findTarget(sp, sl);
        if (hit == null) return false;
        hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 5));
        hit.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 2));
        return true;
    }

    /** Echo: past selves fire alongside you at the nearest creatures. */
    private static boolean echo(ServerPlayer sp, ServerLevel sl) {
        AABB box = sp.getBoundingBox().inflate(16.0);
        List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive() && !(e instanceof Player));
        near.sort((a, b) -> Double.compare(a.distanceToSqr(sp), b.distanceToSqr(sp)));
        if (near.isEmpty()) {
            sp.sendSystemMessage(Component.literal("Your echoes find no one."));
            return false;
        }
        for (int i = 0; i < Math.min(3, near.size()); i++) {
            LivingEntity e = near.get(i);
            e.addEffect(new MobEffectInstance(MobEffects.INSTANT_DAMAGE, 1, 1));
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3));
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 1, e.getZ(), 15, 0.3, 0.5, 0.3, 0.05);
        }
        return true;
    }

    private static boolean rewind(ServerPlayer sp, ServerLevel sl) {
        ArrayDeque<Snapshot> q = HISTORY.get(sp.getUUID());
        if (q == null || q.isEmpty()) {
            sp.sendSystemMessage(Component.literal("Not enough time has passed to rewind."));
            return false;
        }
        Snapshot s = q.peekFirst();
        if (s.level() != sl) {
            sp.sendSystemMessage(Component.literal("Time cannot be rewound across dimensions."));
            return false;
        }
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, sp.getX(), sp.getY() + 1, sp.getZ(), 30, 0.4, 0.8, 0.4, 0.2);
        sp.teleportTo(s.x(), s.y(), s.z());
        sp.setHealth(Math.max(sp.getHealth(), s.health()));
        sp.fallDistance = 0;
        q.clear();
        return true;
    }

    /** Foresight: a glimpse ahead, every living thing nearby is revealed. */
    private static void foresight(ServerPlayer sp, ServerLevel sl) {
        AABB box = sp.getBoundingBox().inflate(32.0);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
        }
        sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 200, 0));
    }

    /** Hindsight: peek into the past of what you hit. */
    private static boolean hindsight(ServerPlayer sp, ServerLevel sl) {
        LivingEntity hit = findTarget(sp, sl);
        if (hit == null) return false;
        sp.sendSystemMessage(Component.literal("Hindsight: " + hit.getName().getString()
                + " | health " + Math.round(hit.getHealth()) + "/" + Math.round(hit.getMaxHealth())
                + " | active effects: " + hit.getActiveEffects().size()));
        return true;
    }

    private static void stasis(ServerPlayer sp, ServerLevel sl) {
        AABB box = sp.getBoundingBox().inflate(8.0);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 9));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 9));
        }
        for (int i = 0; i < 48; i++) {
            double a = i / 48.0 * Math.PI * 2;
            sl.sendParticles(ParticleTypes.END_ROD, sp.getX() + Math.cos(a) * 8, sp.getY() + 0.2, sp.getZ() + Math.sin(a) * 8, 1, 0, 0.1, 0, 0);
        }
    }

    /** Leap Forward: the target is sent into the future and is out of the fight for a few seconds. */
    private static boolean leapForward(ServerPlayer sp, ServerLevel sl) {
        LivingEntity hit = findTarget(sp, sl);
        if (hit == null) return false;
        hit.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
        hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 9));
        hit.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 9));
        hit.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 4));
        sl.sendParticles(ParticleTypes.PORTAL, hit.getX(), hit.getY() + 1, hit.getZ(), 40, 0.4, 0.8, 0.4, 0.3);
        return true;
    }

    /** Send Back: the target is returned to where it stood about 5 seconds ago. */
    private static boolean sendBack(ServerPlayer sp, ServerLevel sl) {
        LivingEntity hit = findTarget(sp, sl);
        if (hit == null) return false;
        ArrayDeque<Vec3> q = MOB_HISTORY.get(hit.getUUID());
        if (q == null || q.isEmpty()) {
            sp.sendSystemMessage(Component.literal("Nothing to send it back to yet."));
            return false;
        }
        Vec3 v = q.peekFirst();
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, hit.getX(), hit.getY() + 1, hit.getZ(), 30, 0.4, 0.8, 0.4, 0.2);
        hit.randomTeleport(v.x, v.y, v.z, false);
        q.clear();
        return true;
    }
}
