package net.rky.rkymod.mixin.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.rky.rkymod.client.ClientPlayerData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "renderExperienceBar", at = @At("TAIL"))
    private void renderModExBar(DrawContext context, int x, CallbackInfo ci) {
        if (client.player == null || client.player.isSpectator()) return;

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();

        // 1. Draw Mod Level Purple Line
        int barWidth = 182;
        int barLeft = width / 2 - 91;
        int barTop = height - 32 - 4; // Right above the vanilla XP bar

        // Dark background
        context.fill(barLeft, barTop, barLeft + barWidth, barTop + 2, 0xFF1E1E24);
        
        int req = ClientPlayerData.getRequiredXP();
        if (req > 0) {
            int filledWidth = (ClientPlayerData.ex * barWidth) / req;
            if (filledWidth > barWidth) filledWidth = barWidth;
            if (filledWidth > 0) {
                // Purple line
                context.fill(barLeft, barTop, barLeft + filledWidth, barTop + 2, 0xFFC05DF2);
            }
        }

        // 2. Draw Enchantment Points (Icon + Text) above the level number
        int points = ClientPlayerData.points;
        String text = String.valueOf(points);
        int textWidth = client.textRenderer.getWidth(text);
        
        int iconX = width / 2 - (textWidth + 14) / 2;
        int iconY = height - 52;

        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 100);
        context.drawItem(new ItemStack(Items.AMETHYST_SHARD), iconX, iconY);
        context.drawText(client.textRenderer, text, iconX + 16, iconY + 4, 0xFFE088FF, true);
        context.getMatrices().pop();
    }
}
