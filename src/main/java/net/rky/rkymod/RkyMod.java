package net.rky.rkymod;

import net.fabricmc.api.ModInitializer;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.util.Identifier;
import net.rky.rkymod.block.ModBlocks;
import net.rky.rkymod.item.ModItems;
import net.rky.rkymod.util.ChainManager;
import net.rky.rkymod.util.StunManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RkyMod implements ModInitializer {
	public static final String MOD_ID = "rkymod";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Rky Mod Initialized");
		ModBlocks.registerModBlocks();
		net.rky.rkymod.component.ModDataComponentTypes.registerDataComponents();
		ModItems.registerModItems();

		// Register Network Payload
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(
				net.rky.rkymod.network.UpgradeEnchantmentPayload.ID, 
				net.rky.rkymod.network.UpgradeEnchantmentPayload.CODEC
		);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(
				net.rky.rkymod.network.InitToolEnchantmentsPayload.ID, 
				net.rky.rkymod.network.InitToolEnchantmentsPayload.CODEC
		);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(
				net.rky.rkymod.network.SyncPlayerDataPayload.ID, 
				net.rky.rkymod.network.SyncPlayerDataPayload.CODEC
		);

		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			net.minecraft.server.network.ServerPlayerEntity player = handler.getPlayer();
			if (player instanceof net.rky.rkymod.util.PlayerDataAccessor accessor) {
				accessor.rkymod$sync();
			}
		});

		// Register Network Receiver
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(
				net.rky.rkymod.network.UpgradeEnchantmentPayload.ID,
				(payload, context) -> {
					context.server().execute(() -> {
						net.minecraft.server.network.ServerPlayerEntity player = context.player();
						if (player != null) {
							net.minecraft.item.ItemStack stack = player.getMainHandStack();
							if (net.rky.rkymod.util.ToolEnchantmentHelper.isEnchantableTool(stack)) {
								net.rky.rkymod.util.ToolEnchantmentHelper.upgradeToolEnchantment(stack, payload.slotIndex(), payload.enchantmentId(), player.getWorld(), player);
							}
						}
					});
				}
		);

		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(
				net.rky.rkymod.network.InitToolEnchantmentsPayload.ID,
				(payload, context) -> {
					context.server().execute(() -> {
						net.minecraft.server.network.ServerPlayerEntity player = context.player();
						if (player != null) {
							net.minecraft.item.ItemStack stack = player.getMainHandStack();
							if (net.rky.rkymod.util.ToolEnchantmentHelper.isEnchantableTool(stack)) {
								if (!stack.contains(net.rky.rkymod.component.ModDataComponentTypes.TOOL_ENCHANTMENT_DATA)) {
									net.rky.rkymod.component.ToolEnchantmentData defaultData = net.rky.rkymod.util.ToolEnchantmentHelper.generateDefaultData(stack, player.getRandom());
									stack.set(net.rky.rkymod.component.ModDataComponentTypes.TOOL_ENCHANTMENT_DATA, defaultData);
								}
							}
						}
					});
				}
		);

		ServerTickEvents.START_SERVER_TICK.register(server -> {
			StunManager.tick();
			ChainManager.tick();
		});
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
