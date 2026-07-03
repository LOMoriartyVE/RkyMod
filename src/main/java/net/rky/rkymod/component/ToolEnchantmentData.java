package net.rky.rkymod.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

public record ToolEnchantmentData(
    List<EnchantmentSlot> slots,
    int toolLevel,
    int toolXp,
    String tier,
    List<String> tags
) {
    public static final Codec<ToolEnchantmentData> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            EnchantmentSlot.CODEC.listOf().fieldOf("slots").forGetter(ToolEnchantmentData::slots),
            Codec.INT.optionalFieldOf("toolLevel", 1).forGetter(ToolEnchantmentData::toolLevel),
            Codec.INT.optionalFieldOf("toolXp", 0).forGetter(ToolEnchantmentData::toolXp),
            Codec.STRING.optionalFieldOf("tier", "Common").forGetter(ToolEnchantmentData::tier),
            Codec.STRING.listOf().optionalFieldOf("tags", new ArrayList<>()).forGetter(ToolEnchantmentData::tags)
        ).apply(instance, ToolEnchantmentData::new)
    );

    // Legacy constructor for compatibility
    public ToolEnchantmentData(List<EnchantmentSlot> slots) {
        this(slots, 1, 0, "Common", new ArrayList<>());
    }
}
