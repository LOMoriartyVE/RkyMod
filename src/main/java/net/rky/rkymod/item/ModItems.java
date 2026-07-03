package net.rky.rkymod.item;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.rky.rkymod.RkyMod;


public class ModItems {


    public static final Item JAILORS_SCYTHE = registerItem("jailors_scythe", new JailorsScytheItem(
            ModToolMaterials.IRON,
            new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.IRON, 4, -2.8F))
    ));

    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(RkyMod.MOD_ID, name), item);
    }

    public static void registerModItems(){
        RkyMod.LOGGER.info("Registering Mod Items for" + RkyMod.MOD_ID );

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(JAILORS_SCYTHE);
        });
    }
}
