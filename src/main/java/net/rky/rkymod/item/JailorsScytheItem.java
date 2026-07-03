package net.rky.rkymod.item;

import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.List;

public class JailorsScytheItem extends SwordItem {

    public JailorsScytheItem(ToolMaterial toolMaterial, Settings settings) {
        super(toolMaterial, settings);
    }



    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.literal("Unique Melee Weapon").formatted(Formatting.GRAY, Formatting.ITALIC));
        tooltip.add(Text.empty());

        // Stats: Power: 4/10, Speed: 3/10, Area: 6/10
        tooltip.add(Text.literal("§cPower: §6■■■■§8■■■■■■"));
        tooltip.add(Text.literal("§eSpeed: §6■■■§8■■■■■■■"));
        tooltip.add(Text.literal("§aArea:  §6■■■■■■§8■■■■"));

        tooltip.add(Text.empty());
        tooltip.add(Text.literal("§9+2 Soul Gathering"));
        tooltip.add(Text.empty());
        tooltip.add(Text.literal("Special Ability: Chains").formatted(Formatting.DARK_PURPLE));
        tooltip.add(Text.literal("Has a chance to bind and chain mobs.").formatted(Formatting.LIGHT_PURPLE));
    }
}
