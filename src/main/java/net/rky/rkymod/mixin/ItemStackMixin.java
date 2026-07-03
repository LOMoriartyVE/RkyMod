package net.rky.rkymod.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(ItemStack.class)
public class ItemStackMixin {

    @Inject(method = "hasGlint", at = @At("HEAD"), cancellable = true)
    private void onHasGlint(CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.contains(net.rky.rkymod.component.ModDataComponentTypes.TOOL_ENCHANTMENT_DATA)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "postHit", at = @At("HEAD"))
    private void onPostHit(LivingEntity target, PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (!target.getWorld().isClient()) {
            net.minecraft.server.world.ServerWorld sw = (net.minecraft.server.world.ServerWorld) target.getWorld();
            
            // 1. Chain (and built-in special check for Jailor's Scythe)
            RegistryEntry<net.minecraft.enchantment.Enchantment> chainEnchant = player.getWorld().getRegistryManager()
                    .get(RegistryKeys.ENCHANTMENT)
                    .getEntry(net.minecraft.registry.RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.of("rkymod", "chain")))
                    .orElse(null);

            int chainLevel = 0;
            if (chainEnchant != null) {
                chainLevel = net.minecraft.enchantment.EnchantmentHelper.getLevel(chainEnchant, stack);
            }
            if (stack.getItem() instanceof net.rky.rkymod.item.JailorsScytheItem && chainLevel == 0) {
                chainLevel = 1;
            }

            if (chainLevel > 0 && player.getRandom().nextFloat() < 0.30f) {
                int maxMobs = chainLevel + 1;
                if (maxMobs > 4) maxMobs = 4;

                int durationTicks = chainLevel * 20;
                double searchRange = 16.0;

                List<LivingEntity> chainedMobs = new ArrayList<>();
                chainedMobs.add(target);

                while (chainedMobs.size() < maxMobs) {
                    LivingEntity current = chainedMobs.get(chainedMobs.size() - 1);
                    LivingEntity closest = null;
                    double closestDist = Double.MAX_VALUE;

                    for (LivingEntity other : sw.getEntitiesByClass(LivingEntity.class, current.getBoundingBox().expand(searchRange), e -> e != player && e != current && !chainedMobs.contains(e) && e.isAlive())) {
                        double dist = current.squaredDistanceTo(other);
                        if (dist < closestDist) {
                            closestDist = dist;
                            closest = other;
                        }
                    }

                    if (closest != null && Math.sqrt(closestDist) <= searchRange) {
                        chainedMobs.add(closest);
                    } else {
                        break;
                    }
                }

                for (int i = 0; i < chainedMobs.size(); i++) {
                    LivingEntity mob = chainedMobs.get(i);
                    net.rky.rkymod.util.StunManager.stun(mob, durationTicks);
                }
                net.rky.rkymod.util.ChainManager.spawnChainSequence(sw, chainedMobs, durationTicks);
            }

            // 2. Critical Hit
            RegistryEntry<net.minecraft.enchantment.Enchantment> critEnchant = player.getWorld().getRegistryManager()
                    .get(RegistryKeys.ENCHANTMENT)
                    .getEntry(net.minecraft.registry.RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.of("rkymod", "critical_hit")))
                    .orElse(null);

            int critLevel = 0;
            if (critEnchant != null) {
                critLevel = net.minecraft.enchantment.EnchantmentHelper.getLevel(critEnchant, stack);
            }

            if (critLevel > 0) {
                float chance = critLevel == 1 ? 0.10f : critLevel == 2 ? 0.15f : 0.20f;
                if (player.getRandom().nextFloat() < chance) {
                    float baseDamage = (float) player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE);
                    // Triple damage total: deal an additional 2x base damage!
                    target.damage(player.getDamageSources().playerAttack(player), baseDamage * 2.0f);

                    // Critical effects
                    sw.spawnParticles(net.minecraft.particle.ParticleTypes.CRIT, target.getX(), target.getBodyY(0.5), target.getZ(), 15, 0.5, 0.5, 0.5, 0.15);
                    sw.playSound(null, target.getX(), target.getY(), target.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, net.minecraft.sound.SoundCategory.PLAYERS, 1.2f, 0.9f);
                }
            }

            // 3. Freezing
            RegistryEntry<net.minecraft.enchantment.Enchantment> freezeEnchant = player.getWorld().getRegistryManager()
                    .get(RegistryKeys.ENCHANTMENT)
                    .getEntry(net.minecraft.registry.RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.of("rkymod", "freezing")))
                    .orElse(null);

            int freezeLevel = 0;
            if (freezeEnchant != null) {
                freezeLevel = net.minecraft.enchantment.EnchantmentHelper.getLevel(freezeEnchant, stack);
            }

            if (freezeLevel > 0) {
                // amplifier: level 1 -> 1 (Slowness II, -30%), level 2 -> 2 (Slowness III, -45%), level 3 -> 3 (Slowness IV, -60%)
                target.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.SLOWNESS, 60, freezeLevel, false, true));
                
                // Snowflake particles
                sw.spawnParticles(net.minecraft.particle.ParticleTypes.SNOWFLAKE, target.getX(), target.getBodyY(0.5), target.getZ(), 15, 0.4, 0.5, 0.4, 0.05);
                sw.playSound(null, target.getX(), target.getY(), target.getZ(), net.minecraft.sound.SoundEvents.BLOCK_POWDER_SNOW_HIT, net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 1.2f);
            }

            // 4. Radiance
            RegistryEntry<net.minecraft.enchantment.Enchantment> radianceEnchant = player.getWorld().getRegistryManager()
                    .get(RegistryKeys.ENCHANTMENT)
                    .getEntry(net.minecraft.registry.RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.of("rkymod", "radiance")))
                    .orElse(null);

            int radianceLevel = 0;
            if (radianceEnchant != null) {
                radianceLevel = net.minecraft.enchantment.EnchantmentHelper.getLevel(radianceEnchant, stack);
            }

            if (radianceLevel > 0 && player.getRandom().nextFloat() < 0.20f) {
                float healAmount = radianceLevel == 1 ? 6.0f : radianceLevel == 2 ? 10.0f : 14.0f; // 3, 5, 7 hearts
                
                // Find all allies within 4 blocks radius
                List<LivingEntity> allies = sw.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(4.0), e -> e == player || (e instanceof PlayerEntity) || !(e instanceof net.minecraft.entity.mob.Monster));
                for (LivingEntity ally : allies) {
                    ally.heal(healAmount);
                }

                // Healing particles & sound
                sw.spawnParticles(net.minecraft.particle.ParticleTypes.HEART, player.getX(), player.getBodyY(0.5), player.getZ(), 8, 0.8, 0.2, 0.8, 0.02);
                sw.spawnParticles(net.minecraft.particle.ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY(), player.getZ(), 20, 1.0, 0.1, 1.0, 0.05);
                sw.playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.sound.SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, net.minecraft.sound.SoundCategory.PLAYERS, 1.0f, 0.8f);
            }
        }
    }
}
