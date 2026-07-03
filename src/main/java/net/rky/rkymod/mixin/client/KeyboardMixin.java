package net.rky.rkymod.mixin.client;

import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.rky.rkymod.client.ToolEnchantmentScreen;
import net.rky.rkymod.util.ToolEnchantmentHelper;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void onKey(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        if (client.player == null) return;

        // action == 1 means GLFW_PRESS
        if (action == 1 && key == GLFW.GLFW_KEY_L) {
            // Check if current screen is null (no menu open)
            if (client.currentScreen == null) {
                ItemStack stack = client.player.getMainHandStack();
                if (ToolEnchantmentHelper.isEnchantableTool(stack)) {
                    client.setScreen(new ToolEnchantmentScreen(stack));
                    ci.cancel(); // Cancel default behavior (opening advancements screen)
                }
            }
        }
    }
}
