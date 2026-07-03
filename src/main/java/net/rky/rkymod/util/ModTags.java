package net.rky.rkymod.util;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.rky.rkymod.RkyMod;

public class ModTags {
    public  static class Blocks {
        public static final TagKey<Block> MINECRAFT_DUNGEONS = createTag("Minecraft_Dungeons");


        private static TagKey<Block> createTag(String name){
            return TagKey.of(RegistryKeys.BLOCK, Identifier.of(RkyMod.MOD_ID, name));
        }

    }

    public static class Items {
        public static final TagKey<Item> ITEMS = createTag("items");

        private static TagKey<Item> createTag(String name){
            return TagKey.of(RegistryKeys.ITEM, Identifier.of(RkyMod.MOD_ID, name));
        }
    }
}
