package net.rky.rkymod;

import net.fabricmc.api.ClientModInitializer;

public class RkyModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
                net.rky.rkymod.network.SyncPlayerDataPayload.ID,
                (payload, context) -> {
                    context.client().execute(() -> {
                        net.rky.rkymod.client.ClientPlayerData.level = payload.level();
                        net.rky.rkymod.client.ClientPlayerData.ex = payload.ex();
                        net.rky.rkymod.client.ClientPlayerData.points = payload.points();
                    });
                }
        );
    }
}
