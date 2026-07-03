package net.rky.rkymod.component;

import net.minecraft.component.ComponentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.rky.rkymod.RkyMod;

public class ModDataComponentTypes {
    public static final ComponentType<ToolEnchantmentData> TOOL_ENCHANTMENT_DATA = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(RkyMod.MOD_ID, "tool_enchantment_data"),
            ComponentType.<ToolEnchantmentData>builder().codec(ToolEnchantmentData.CODEC).build()
    );

    public static void registerDataComponents() {
        RkyMod.LOGGER.info("Registering Data Component Types for " + RkyMod.MOD_ID);
    }
}
