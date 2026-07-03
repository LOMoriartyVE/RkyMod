package net.rky.rkymod.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {

    @Inject(method = "onDeath", at = @At("HEAD"))
    private void onDeath(DamageSource damageSource, CallbackInfo ci) {
        LivingEntity target = (LivingEntity) (Object) this;
        if (target.getWorld().isClient()) return;

        if (damageSource.getAttacker() instanceof PlayerEntity player) {
            if (player instanceof net.rky.rkymod.util.PlayerDataAccessor accessor) {
                int currentEx = accessor.rkymod$getModEx();
                int currentLevel = accessor.rkymod$getModLevel();
                int newEx = currentEx + 20;
                int req = 100 + (currentLevel - 1) * 50;
                while (newEx >= req) {
                    newEx -= req;
                    currentLevel++;
                    req = 100 + (currentLevel - 1) * 50;
                    accessor.rkymod$setEnchantmentPoints(accessor.rkymod$getEnchantmentPoints() + 1);
                    player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_LEVELUP, net.minecraft.sound.SoundCategory.PLAYERS, 1.0f, 1.0f);
                    player.sendMessage(net.minecraft.text.Text.literal("§d§lRK LEVEL UP!§r §aYou are now level " + currentLevel + "! §6(+1 Enchantment Point)"), false);
                }
                accessor.rkymod$setModLevel(currentLevel);
                accessor.rkymod$setModEx(newEx);
            }

            ItemStack stack = player.getMainHandStack();
            if (stack != null && !stack.isEmpty()) {
                if (net.rky.rkymod.util.ToolEnchantmentHelper.isEnchantableTool(stack)) {
                    net.rky.rkymod.component.ToolEnchantmentData weaponData = stack.get(net.rky.rkymod.component.ModDataComponentTypes.TOOL_ENCHANTMENT_DATA);
                    if (weaponData != null) {
                        int wXp = weaponData.toolXp() + 20;
                        int wLvl = weaponData.toolLevel();
                        int reqWXp = 100 + (wLvl - 1) * 50;
                        while (wXp >= reqWXp) {
                            wXp -= reqWXp;
                            wLvl++;
                            reqWXp = 100 + (wLvl - 1) * 50;
                            player.sendMessage(net.minecraft.text.Text.literal("§b§lWEAPON LEVEL UP!§r §eYour " + stack.getName().getString() + " is now level " + wLvl + "!"), false);
                        }
                        net.rky.rkymod.component.ToolEnchantmentData newWeaponData = new net.rky.rkymod.component.ToolEnchantmentData(
                            weaponData.slots(), wLvl, wXp, weaponData.tier(), weaponData.tags()
                        );
                        stack.set(net.rky.rkymod.component.ModDataComponentTypes.TOOL_ENCHANTMENT_DATA, newWeaponData);
                    }
                }

                RegistryEntry<net.minecraft.enchantment.Enchantment> explodingEnchant = player.getWorld().getRegistryManager()
                        .get(RegistryKeys.ENCHANTMENT)
                        .getEntry(net.minecraft.registry.RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.of("rkymod", "exploding")))
                        .orElse(null);

                int level = 0;
                if (explodingEnchant != null) {
                    level = net.minecraft.enchantment.EnchantmentHelper.getLevel(explodingEnchant, stack);
                }

                if (level > 0) {
                    float maxHealth = target.getMaxHealth();
                    // Level 1: 20%, Level 2: 40%, Level 3: 60%
                    float explodeDamage = maxHealth * (level * 0.20f);

                    // Spawn visual explosion & damage nearby mobs (excluding attacker)
                    if (target.getWorld() instanceof ServerWorld sw) {
                        // Spawn explosion particles
                        sw.spawnParticles(net.minecraft.particle.ParticleTypes.EXPLOSION, target.getX(), target.getY() + 0.5, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                        sw.spawnParticles(net.minecraft.particle.ParticleTypes.SMALL_FLAME, target.getX(), target.getY() + 0.5, target.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
                        
                        // Play explosion sound
                        sw.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 1.0f, 1.2f);

                        // Damage nearby entities
                        double radius = 4.0;
                        for (LivingEntity nearby : sw.getEntitiesByClass(LivingEntity.class, target.getBoundingBox().expand(radius), e -> e != player && e != target && e.isAlive())) {
                            nearby.damage(player.getDamageSources().playerAttack(player), explodeDamage);
                        }
                    }
                }
            }
        }
    }

    @Inject(method = "takeKnockback", at = @At("HEAD"), cancellable = true)
    private void onTakeKnockback(double strength, double x, double z, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (net.rky.rkymod.util.StunManager.isStunned(entity)) {
            ci.cancel();
        }
    }
}
