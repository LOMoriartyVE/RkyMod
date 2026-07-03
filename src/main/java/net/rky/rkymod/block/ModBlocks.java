package net.rky.rkymod.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.rky.rkymod.RkyMod;

public class ModBlocks {
    public static final Block JAILORS_CHAIN = Registry.register(
            Registries.BLOCK,
            Identifier.of(RkyMod.MOD_ID, "jailors_chain"),
            new Block(AbstractBlock.Settings.create().nonOpaque().noCollision())
    );

    public static void registerModBlocks() {
        RkyMod.LOGGER.info("Registering Mod Blocks for " + RkyMod.MOD_ID);
    }
}
