package net.rky.rkymod.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record InitToolEnchantmentsPayload() implements CustomPayload {
    public static final Id<InitToolEnchantmentsPayload> ID = new Id<>(Identifier.of("rkymod", "init_tool_enchantments"));
    public static final PacketCodec<RegistryByteBuf, InitToolEnchantmentsPayload> CODEC = PacketCodec.unit(new InitToolEnchantmentsPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
