package net.rky.rkymod.mixin.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.util.Identifier;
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

    private static final Identifier EP_TEXTURE = Identifier.of("rkymod", "textures/gui/enchantment_point.png");

    @Inject(method = "renderStatusBars", at = @At("HEAD"))
    private void shiftStatusBarsUp(DrawContext context, CallbackInfo ci) {
        context.getMatrices().push();
        context.getMatrices().translate(0, -8, 0);
    }

    @Inject(method = "renderStatusBars", at = @At("TAIL"))
    private void restoreStatusBars(DrawContext context, CallbackInfo ci) {
        context.getMatrices().pop();
    }

    @Inject(method = "renderExperienceBar", at = @At("TAIL"))
    private void renderModExBar(DrawContext context, int x, CallbackInfo ci) {
        if (client.player == null || client.player.isSpectator()) return;

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();

        // 1. Draw Mod Level Purple Experience Bar
        int barLeft = width / 2 - 91;
        int barTop = height - 37;

        // Background: 1-pixel black outline with grey fill
        context.fill(barLeft, barTop, barLeft + 182, barTop + 5, 0xFF000000);
        context.fill(barLeft + 1, barTop + 1, barLeft + 181, barTop + 4, 0xFF2A2A35);

        int req = ClientPlayerData.getRequiredXP();
        if (req > 0) {
            int filledWidth = (ClientPlayerData.ex * 180) / req;
            if (filledWidth > 180) filledWidth = 180;
            if (filledWidth > 0) {
                // Purple/magenta progress fill
                context.fill(barLeft + 1, barTop + 1, barLeft + 1 + filledWidth, barTop + 4, 0xFFCC55FF);
                // Highlight line inside progress
                context.fill(barLeft + 1, barTop + 1, barLeft + 1 + filledWidth, barTop + 2, 0xFFE599FF);
            }
        }

        // 2. Draw Mod Level Number above the purple bar (like vanilla level number)
        String lvlStr = String.valueOf(ClientPlayerData.level);
        int lvlStrWidth = client.textRenderer.getWidth(lvlStr);
        int lx = width / 2 - lvlStrWidth / 2;
        int ly = height - 46;

        // Drop shadow outlines
        context.drawText(client.textRenderer, lvlStr, lx + 1, ly, 0, false);
        context.drawText(client.textRenderer, lvlStr, lx - 1, ly, 0, false);
        context.drawText(client.textRenderer, lvlStr, lx, ly + 1, 0, false);
        context.drawText(client.textRenderer, lvlStr, lx, ly - 1, 0, false);
        // Vibrant magenta text
        context.drawText(client.textRenderer, lvlStr, lx, ly, 0xFFCC55FF, false);

        // 3. Draw Enchantment Points with custom EnchantmentPoint texture next to the bar
        int points = ClientPlayerData.points;
        String epText = String.valueOf(points);
        int epX = width / 2 + 96;
        int epY = height - 38;

        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 100);
        context.drawTexture(EP_TEXTURE, epX, epY - 2, 0, 0, 12, 12, 12, 12);
        context.drawText(client.textRenderer, epText, epX + 15, epY, 0xFFFFAA00, true);
        context.getMatrices().pop();
    }
}
