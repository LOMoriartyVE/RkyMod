package net.rky.rkymod.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record UpgradeEnchantmentPayload(int slotIndex, String enchantmentId) implements CustomPayload {
    public static final CustomPayload.Id<UpgradeEnchantmentPayload> ID = 
        new CustomPayload.Id<>(Identifier.of("rkymod", "upgrade_enchantment"));
    
    public static final PacketCodec<RegistryByteBuf, UpgradeEnchantmentPayload> CODEC = 
        PacketCodec.of(
            (value, buf) -> {
                buf.writeInt(value.slotIndex);
                buf.writeString(value.enchantmentId);
            },
            buf -> new UpgradeEnchantmentPayload(buf.readInt(), buf.readString())
        );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
