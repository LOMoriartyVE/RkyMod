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

		net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(
				net.minecraft.server.command.CommandManager.literal("giveep")
					.requires(source -> source.hasPermissionLevel(2))
					.then(net.minecraft.server.command.CommandManager.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
						.executes(context -> {
							int amount = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "amount");
							net.minecraft.server.network.ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
							if (player instanceof net.rky.rkymod.util.PlayerDataAccessor accessor) {
								accessor.rkymod$setEnchantmentPoints(accessor.rkymod$getEnchantmentPoints() + amount);
								context.getSource().sendFeedback(() -> net.minecraft.text.Text.literal("Gave " + amount + " Enchantment Point(s) to " + player.getName().getString()), true);
							}
							return 1;
						})
					)
					.executes(context -> {
						net.minecraft.server.network.ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
						if (player instanceof net.rky.rkymod.util.PlayerDataAccessor accessor) {
							accessor.rkymod$setEnchantmentPoints(accessor.rkymod$getEnchantmentPoints() + 1);
							context.getSource().sendFeedback(() -> net.minecraft.text.Text.literal("Gave 1 Enchantment Point to " + player.getName().getString()), true);
						}
						return 1;
					})
			);

			dispatcher.register(
				net.minecraft.server.command.CommandManager.literal("give")
					.requires(source -> source.hasPermissionLevel(2))
					.then(net.minecraft.server.command.CommandManager.literal("EP")
						.then(net.minecraft.server.command.CommandManager.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
							.executes(context -> {
								int amount = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "amount");
								net.minecraft.server.network.ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
								if (player instanceof net.rky.rkymod.util.PlayerDataAccessor accessor) {
									accessor.rkymod$setEnchantmentPoints(accessor.rkymod$getEnchantmentPoints() + amount);
									context.getSource().sendFeedback(() -> net.minecraft.text.Text.literal("Gave " + amount + " Enchantment Point(s) to " + player.getName().getString()), true);
								}
								return 1;
							})
						)
						.executes(context -> {
							net.minecraft.server.network.ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
							if (player instanceof net.rky.rkymod.util.PlayerDataAccessor accessor) {
								accessor.rkymod$setEnchantmentPoints(accessor.rkymod$getEnchantmentPoints() + 1);
								context.getSource().sendFeedback(() -> net.minecraft.text.Text.literal("Gave 1 Enchantment Point to " + player.getName().getString()), true);
							}
							return 1;
						})
					)
			);
		});
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
