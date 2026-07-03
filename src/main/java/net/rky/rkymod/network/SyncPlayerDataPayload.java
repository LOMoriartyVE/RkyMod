package net.rky.rkymod.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SyncPlayerDataPayload(int level, int ex, int points) implements CustomPayload {
    public static final Id<SyncPlayerDataPayload> ID = new Id<>(Identifier.of("rkymod", "sync_player_data"));
    
    public static final PacketCodec<RegistryByteBuf, SyncPlayerDataPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, SyncPlayerDataPayload::level,
            PacketCodecs.VAR_INT, SyncPlayerDataPayload::ex,
            PacketCodecs.VAR_INT, SyncPlayerDataPayload::points,
            SyncPlayerDataPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
