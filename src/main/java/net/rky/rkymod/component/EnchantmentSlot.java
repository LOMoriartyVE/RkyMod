package net.rky.rkymod.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

public record EnchantmentSlot(
    List<String> options,
    String selectedId,
    int level
) {
    public static final Codec<EnchantmentSlot> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            Codec.STRING.listOf().fieldOf("options").forGetter(EnchantmentSlot::options),
            Codec.STRING.fieldOf("selectedId").forGetter(EnchantmentSlot::selectedId),
            Codec.INT.fieldOf("level").forGetter(EnchantmentSlot::level)
        ).apply(instance, EnchantmentSlot::new)
    );
}
