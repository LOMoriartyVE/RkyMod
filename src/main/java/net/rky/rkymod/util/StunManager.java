package net.rky.rkymod.util;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class StunManager {
    private static final List<StunEntry> entries = new CopyOnWriteArrayList<>();

    public static class StunEntry {
        public final LivingEntity entity;
        public int ticksLeft;

        public StunEntry(LivingEntity entity, int ticksLeft) {
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    public static void stun(LivingEntity entity, int ticks) {
        if (entity == null || !entity.isAlive()) return;

        if (entity instanceof MobEntity mob) {
            mob.setAiDisabled(true);
        }
        // Apply slowness V (amplifier 4) as a secondary fallback
        entity.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, ticks, 4, false, false));

        // Add to entries
        entries.add(new StunEntry(entity, ticks));
    }

    public static boolean isStunned(LivingEntity entity) {
        for (StunEntry entry : entries) {
            if (entry.entity == entity) {
                return true;
            }
        }
        return false;
    }

    public static void unstun(LivingEntity entity) {
        for (StunEntry entry : entries) {
            if (entry.entity == entity) {
                if (entry.entity instanceof MobEntity mob) {
                    mob.setAiDisabled(false);
                }
                entry.entity.removeStatusEffect(StatusEffects.SLOWNESS);
                entries.remove(entry);
            }
        }
    }

    public static void tick() {
        for (StunEntry entry : entries) {
            if (entry.entity == null || !entry.entity.isAlive()) {
                entries.remove(entry);
                continue;
            }
            entry.ticksLeft--;
            if (entry.ticksLeft <= 0) {
                if (entry.entity instanceof MobEntity mob) {
                    mob.setAiDisabled(false);
                }
                entry.entity.removeStatusEffect(StatusEffects.SLOWNESS);
                entries.remove(entry);
            }
        }
    }
}
