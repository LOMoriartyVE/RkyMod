package net.rky.rkymod.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.SwordItem;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.rky.rkymod.component.EnchantmentSlot;
import net.rky.rkymod.component.ModDataComponentTypes;
import net.rky.rkymod.component.ToolEnchantmentData;
import net.rky.rkymod.item.JailorsScytheItem;
import net.rky.rkymod.client.ClientPlayerData;

import java.util.ArrayList;
import java.util.List;

public class ToolEnchantmentHelper {

    public static boolean isEnchantableTool(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof SwordItem || item instanceof MiningToolItem || item instanceof RangedWeaponItem;
    }

    public static ToolEnchantmentData generateDefaultData(ItemStack stack, Random random) {
        List<EnchantmentSlot> slots = new ArrayList<>();
        
        // Determine number of slots: 1 to 3
        int numSlots = 1 + random.nextInt(3);
        // Jailor's Scythe always gets 3 slots
        if (stack.getItem() instanceof JailorsScytheItem) {
            numSlots = 3;
        }

        // Pools of possible enchantments
        List<String> pool = new ArrayList<>();
        if (stack.getItem() instanceof RangedWeaponItem) {
            pool.add("minecraft:power");
            pool.add("minecraft:punch");
            pool.add("minecraft:flame");
            pool.add("minecraft:infinity");
            pool.add("minecraft:quick_charge");
            pool.add("minecraft:multishot");
            pool.add("minecraft:piercing");
            pool.add("minecraft:unbreaking");
        } else {
            if (!(stack.getItem() instanceof JailorsScytheItem)) {
                pool.add("rkymod:chain");
            }
            pool.add("rkymod:critical_hit");
            pool.add("rkymod:exploding");
            pool.add("rkymod:freezing");
            pool.add("rkymod:radiance");
            pool.add("minecraft:sharpness");
            pool.add("minecraft:fire_aspect");
            pool.add("minecraft:knockback");
            pool.add("minecraft:looting");
            pool.add("minecraft:smite");
            pool.add("minecraft:bane_of_arthropods");
            pool.add("minecraft:sweeping_edge");
            pool.add("minecraft:unbreaking");
        }

        for (int s = 0; s < numSlots; s++) {
            List<String> options = new ArrayList<>();
            List<String> tempPool = new ArrayList<>(pool);
            for (int i = 0; i < 4; i++) {
                if (tempPool.isEmpty()) break;
                int idx = random.nextInt(tempPool.size());
                options.add(tempPool.remove(idx));
            }
            slots.add(new EnchantmentSlot(options, "", 0));
        }

        // Tiers and tags initialization
        String tier = "Common";
        List<String> tags = new ArrayList<>();
        if (stack.getItem() instanceof JailorsScytheItem) {
            tier = "Gilded";
            tags.add("Unique");
        } else {
            int rng = random.nextInt(10);
            if (rng == 0) {
                tier = "Gilded";
                tags.add("Custom");
            } else if (rng < 3) {
                tier = "Powerful";
            } else {
                tier = "Common";
            }
        }

        return new ToolEnchantmentData(slots, 1, 0, tier, tags);
    }

    public static RegistryEntry<Enchantment> getEnchantmentEntry(World world, String idStr) {
        Identifier id = Identifier.of(idStr);
        RegistryKey<Enchantment> key = RegistryKey.of(RegistryKeys.ENCHANTMENT, id);
        return world.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(key).orElse(null);
    }

    public static boolean canApplyEnchantment(ItemStack stack, String enchantmentId) {
        if (enchantmentId.isEmpty()) return true;
        ToolEnchantmentData data = stack.get(ModDataComponentTypes.TOOL_ENCHANTMENT_DATA);
        if (data == null) return true;

        boolean hasFreezing = false;
        boolean hasFireAspect = false;

        for (EnchantmentSlot slot : data.slots()) {
            if (slot.selectedId().equals("rkymod:freezing")) hasFreezing = true;
            if (slot.selectedId().equals("minecraft:fire_aspect")) hasFireAspect = true;
        }

        if (enchantmentId.equals("rkymod:freezing") && hasFireAspect) return false;
        if (enchantmentId.equals("minecraft:fire_aspect") && hasFreezing) return false;

        return true;
    }

    public static int getCostOrRefund(int currentLevel, boolean isUpgrade) {
        if (isUpgrade) {
            // Level 0 -> 1 costs 1 point
            // Level 1 -> 2 costs 2 points
            // Level 2 -> 3 costs 3 points
            return currentLevel + 1;
        } else {
            // Refund total spent points:
            // Level 1: 1
            // Level 2: 1 + 2 = 3
            // Level 3: 1 + 2 + 3 = 6
            return currentLevel * (currentLevel + 1) / 2;
        }
    }

    public static void upgradeToolEnchantment(ItemStack stack, int slotIndex, String enchantmentId, World world, PlayerEntity player) {
        ToolEnchantmentData data = stack.get(ModDataComponentTypes.TOOL_ENCHANTMENT_DATA);
        if (data == null) {
            data = generateDefaultData(stack, world.getRandom());
        }

        List<EnchantmentSlot> slots = new ArrayList<>(data.slots());
        if (slotIndex < 0 || slotIndex >= slots.size()) return;

        EnchantmentSlot slot = slots.get(slotIndex);
        EnchantmentSlot newSlot = null;

        if (enchantmentId.isEmpty()) {
            // Reset / Refund
            if (!slot.selectedId().isEmpty()) {
                int refund = getCostOrRefund(slot.level(), false);
                if (player != null) {
                    if (player instanceof PlayerDataAccessor acc) {
                        acc.rkymod$setEnchantmentPoints(acc.rkymod$getEnchantmentPoints() + refund);
                    } else if (world.isClient()) {
                        ClientPlayerData.points += refund;
                    }
                }
                newSlot = new EnchantmentSlot(slot.options(), "", 0);
            }
        } else {
            // Upgrade or select
            if (!canApplyEnchantment(stack, enchantmentId)) return;

            int cost = getCostOrRefund(slot.level(), true);
            int playerPoints = 0;
            if (player instanceof PlayerDataAccessor acc) {
                playerPoints = acc.rkymod$getEnchantmentPoints();
            } else if (world.isClient()) {
                playerPoints = ClientPlayerData.points;
            }

            if (playerPoints < cost) return; // Insufficient points

            if (slot.selectedId().isEmpty()) {
                if (slot.options().contains(enchantmentId)) {
                    newSlot = new EnchantmentSlot(slot.options(), enchantmentId, 1);
                }
            } else if (slot.selectedId().equals(enchantmentId)) {
                if (slot.level() < 3) {
                    newSlot = new EnchantmentSlot(slot.options(), enchantmentId, slot.level() + 1);
                }
            }

            if (newSlot != null) {
                if (player != null) {
                    if (player instanceof PlayerDataAccessor acc) {
                        acc.rkymod$setEnchantmentPoints(playerPoints - cost);
                    } else if (world.isClient()) {
                        ClientPlayerData.points -= cost;
                    }
                }
            }
        }

        if (newSlot != null) {
            slots.set(slotIndex, newSlot);
            ToolEnchantmentData newData = new ToolEnchantmentData(slots, data.toolLevel(), data.toolXp(), data.tier(), data.tags());
            stack.set(ModDataComponentTypes.TOOL_ENCHANTMENT_DATA, newData);
            applySlotEnchantmentsToStack(stack, world, newData);
        }
    }

    public static void applySlotEnchantmentsToStack(ItemStack stack, World world, ToolEnchantmentData data) {
        stack.apply(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT, (component) -> {
            ItemEnchantmentsComponent.Builder builder = new ItemEnchantmentsComponent.Builder(component);
            
            // Clear any previously generated options from vanilla enchantments
            for (EnchantmentSlot slot : data.slots()) {
                for (String opt : slot.options()) {
                    RegistryEntry<Enchantment> entry = getEnchantmentEntry(world, opt);
                    if (entry != null) {
                        builder.set(entry, 0);
                    }
                }
                if (!slot.selectedId().isEmpty()) {
                    RegistryEntry<Enchantment> entry = getEnchantmentEntry(world, slot.selectedId());
                    if (entry != null) {
                        builder.set(entry, 0);
                    }
                }
            }

            // Set the selected ones
            for (EnchantmentSlot slot : data.slots()) {
                if (!slot.selectedId().isEmpty()) {
                    RegistryEntry<Enchantment> entry = getEnchantmentEntry(world, slot.selectedId());
                    if (entry != null) {
                        builder.set(entry, slot.level());
                    }
                }
            }

            return builder.build();
        });
    }
}
