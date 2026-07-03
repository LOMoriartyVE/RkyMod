package net.rky.rkymod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.rky.rkymod.component.EnchantmentSlot;
import net.rky.rkymod.component.ModDataComponentTypes;
import net.rky.rkymod.component.ToolEnchantmentData;
import net.rky.rkymod.network.UpgradeEnchantmentPayload;
import net.rky.rkymod.network.InitToolEnchantmentsPayload;
import net.rky.rkymod.util.ToolEnchantmentHelper;
import net.rky.rkymod.item.JailorsScytheItem;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ToolEnchantmentScreen extends Screen {
    private ToolEnchantmentData data;

    // Inspection state for side panel
    private int inspectedSlotIndex = -1;
    private String inspectedEnchantId = "";

    private static final Identifier EP_TEXTURE = Identifier.of("rkymod", "textures/gui/enchantment_point.png");

    public ToolEnchantmentScreen(ItemStack stack) {
        super(Text.literal("Tool Enchantment Screen"));
    }

    @Override
    protected void init() {
        super.init();
        if (this.client != null && this.client.player != null) {
            ItemStack freshStack = this.client.player.getMainHandStack();
            if (freshStack != null && !freshStack.isEmpty() && !freshStack.contains(ModDataComponentTypes.TOOL_ENCHANTMENT_DATA)) {
                ClientPlayNetworking.send(new InitToolEnchantmentsPayload());
            }
        }
        refreshData();
    }

    private void refreshData() {
        if (this.client != null && this.client.player != null) {
            ItemStack freshStack = this.client.player.getMainHandStack();
            if (freshStack != null && !freshStack.isEmpty()) {
                this.data = freshStack.get(ModDataComponentTypes.TOOL_ENCHANTMENT_DATA);
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        refreshData();

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        int panelWidth = 300; // Increased width
        int panelHeight = 320;
        int left = centerX - panelWidth / 2;
        int top = centerY - panelHeight / 2;

        ItemStack freshStack = (this.client != null && this.client.player != null) 
                ? this.client.player.getMainHandStack() 
                : ItemStack.EMPTY;

        // 1. Draw Player ModLevel & Enchantment Points HUD on top left of screen
        drawPlayerStatsHUD(context);

        if (this.data == null) {
            context.fill(left, top, left + panelWidth, top + panelHeight, 0xEE14141A);
            context.fill(left, top, left + panelWidth, top + 2, 0xFF8844AA);
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Initializing Sockets...").formatted(net.minecraft.util.Formatting.GRAY), centerX, centerY, 0xFFFFFFFF);
            return;
        }

        // 2. Draw Main Panel Card
        context.fill(left, top, left + panelWidth, top + panelHeight, 0xEE14141A); // card body
        context.fill(left, top, left + panelWidth, top + 2, 0xFF8844AA); // purple top highlight
        context.fill(left, top + panelHeight - 2, left + panelWidth, top + panelHeight, 0x55888888); // outline
        context.fill(left, top, left + 2, top + panelHeight, 0x55888888);
        context.fill(left + panelWidth - 2, top, left + panelWidth, top + panelHeight, 0x55888888);

        // 3. Weapon Rarity & Name (Top Left)
        String rarity = data.tier().toUpperCase();
        int rarityColor = 0xFFCCCCCC;
        if (data.tier().equalsIgnoreCase("Gilded")) {
            rarityColor = 0xFFFFCC00; // Gold
        } else if (data.tier().equalsIgnoreCase("Powerful")) {
            rarityColor = 0xFFFF55FF; // Magenta/Purple
        }
        context.drawText(this.textRenderer, Text.literal(rarity).formatted(net.minecraft.util.Formatting.BOLD), left + 15, top + 15, rarityColor, true);

        String itemName = freshStack.getName().getString().toUpperCase();
        context.drawText(this.textRenderer, Text.literal(itemName).formatted(net.minecraft.util.Formatting.BOLD), left + 15, top + 26, 0xFFFFFFFF, true);

        // 4. Weapon Level & Tags
        int infoY = top + 42;
        context.drawText(this.textRenderer, Text.literal("Tool Level: " + data.toolLevel()).formatted(net.minecraft.util.Formatting.AQUA), left + 15, infoY, 0xFF55FFFF, false);
        infoY += 11;
        if (!data.tags().isEmpty()) {
            String tagsStr = String.join(", ", data.tags()).toUpperCase();
            context.drawText(this.textRenderer, Text.literal("♦ " + tagsStr).formatted(net.minecraft.util.Formatting.LIGHT_PURPLE), left + 15, infoY, 0xFFFF77FF, false);
            infoY += 11;
        }

        context.drawText(this.textRenderer, Text.literal("⚔ Melee Damage").formatted(net.minecraft.util.Formatting.GRAY), left + 15, infoY, 0xFFBBBBBB, false);
        infoY += 11;
        if (freshStack.getItem() instanceof JailorsScytheItem) {
            context.drawText(this.textRenderer, Text.literal("◇ Souls gathering").formatted(net.minecraft.util.Formatting.GRAY), left + 15, infoY, 0xFFBBBBBB, false);
            infoY += 11;
            context.drawText(this.textRenderer, Text.literal("◆ Chains (Special)").formatted(net.minecraft.util.Formatting.LIGHT_PURPLE), left + 15, infoY, 0xFFAA55FF, false);
        }

        // 5. Render Large Tool Icon (Top Right)
        context.getMatrices().push();
        context.getMatrices().translate(left + panelWidth - 55, top + 45, 0);
        context.getMatrices().scale(6.0f, 6.0f, 6.0f);
        context.drawItem(freshStack, -8, -8);
        context.getMatrices().pop();

        // 6. Horizontal Stats Column Row (Power, Speed, Area/Arrow)
        int barY = top + 130;
        int barWidth = 70; // Increased bar width slightly
        int power = 5;
        int speed = 5;
        int areaOrArrow = 4;
        boolean isBow = freshStack.getItem() instanceof RangedWeaponItem;

        if (freshStack.getItem() instanceof JailorsScytheItem) {
            power = 4;
            speed = 3;
            areaOrArrow = 6;
        } else if (isBow) {
            power = 6;
            speed = 4;
            areaOrArrow = 5;
        }

        // Power Column
        context.drawText(this.textRenderer, Text.literal("POWER").formatted(net.minecraft.util.Formatting.BOLD), left + 20, barY, 0xFFAA5555, false);
        context.fill(left + 20, barY + 10, left + 20 + barWidth, barY + 13, 0xFF222222);
        context.fill(left + 20, barY + 10, left + 20 + (power * barWidth / 10), barY + 13, 0xFFEE5555);

        // Speed Column
        context.drawText(this.textRenderer, Text.literal("SPEED").formatted(net.minecraft.util.Formatting.BOLD), left + 115, barY, 0xFF55AA55, false);
        context.fill(left + 115, barY + 10, left + 115 + barWidth, barY + 13, 0xFF222222);
        context.fill(left + 115, barY + 10, left + 115 + (speed * barWidth / 10), barY + 13, 0xFF55FF55);

        // Area/Arrow Column
        String rangeName = isBow ? "ARROW" : "AREA";
        int rangeColor = isBow ? 0xFFFFAA00 : 0xFF55AAAA;
        context.drawText(this.textRenderer, Text.literal(rangeName).formatted(net.minecraft.util.Formatting.BOLD), left + 210, barY, rangeColor, false);
        context.fill(left + 210, barY + 10, left + 210 + barWidth, barY + 13, 0xFF222222);
        context.fill(left + 210, barY + 10, left + 210 + (areaOrArrow * barWidth / 10), barY + 13, rangeColor);

        // 7. Render Enchantments Title
        context.drawText(this.textRenderer, Text.literal("Enchantments").formatted(net.minecraft.util.Formatting.UNDERLINE), left + 15, top + 165, 0xFFCC88FF, true);

        // 8. Render Sockets & Options (Centered, 44x44 Sockets, 24x24 Options)
        int slotStartX = left + 43; // Re-centered starting position for width 300 and spacing 85
        int slotStartY = top + 205;
        int slotSpacing = 85;

        for (int i = 0; i < data.slots().size(); i++) {
            EnchantmentSlot slot = data.slots().get(i);
            int sx = slotStartX + i * slotSpacing;
            int sy = slotStartY;

            // Slot is size 44x44
            if (slot.selectedId().isEmpty()) {
                // Empty Socket diamond boundary (rotated by 45)
                context.getMatrices().push();
                context.getMatrices().translate(sx + 22, sy + 22, 0);
                context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45));
                context.fill(-22, -22, 22, 22, 0xFF333333);
                context.fill(-21, -21, 21, 21, 0xFF181818);
                context.getMatrices().pop();

                // Draw the 4 options around it as small diamonds (size 24x24)
                drawOptionDiamond(context, sx + 10, sy - 24, 0, slot, i, mouseX, mouseY); // Top
                drawOptionDiamond(context, sx + 44, sy + 10, 1, slot, i, mouseX, mouseY); // Right
                drawOptionDiamond(context, sx + 10, sy + 44, 2, slot, i, mouseX, mouseY); // Bottom
                drawOptionDiamond(context, sx - 24, sy + 10, 3, slot, i, mouseX, mouseY); // Left

                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Empty"), sx + 22, sy + 70, 0xFF888888);
            } else {
                // Occupied Socket: draw background diamond with enchantment color
                int col = getEnchantColor(slot.selectedId());
                context.getMatrices().push();
                context.getMatrices().translate(sx + 22, sy + 22, 0);
                context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45));

                // Draw outline and background diamond (size 44x44)
                context.fill(-22, -22, 22, 22, 0xFF333333); // outline
                context.fill(-21, -21, 21, 21, col | 0xFF000000); // colored body

                // Rotate back by -45 degrees so the image is UPRIGHT (not rotated!)
                context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45));

                // Draw texture upright (size 28x28 inside the slot!)
                Identifier textureId = getEnchantmentTexture(slot.selectedId());
                if (client != null && client.getResourceManager().getResource(textureId).isPresent()) {
                    RenderSystem.setShaderTexture(0, textureId);
                    context.drawTexture(textureId, -14, -14, 0, 0, 28, 28, 28, 28);
                }

                context.getMatrices().pop();

                // Draw Level
                String lvlStr = "I";
                if (slot.level() == 2) lvlStr = "II";
                if (slot.level() >= 3) lvlStr = "III";
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(lvlStr).formatted(net.minecraft.util.Formatting.BOLD), sx + 22, sy + 16, 0xFFFFFFFF);

                // Draw Upgrade state text below
                if (slot.level() < 3) {
                    boolean hover = mouseX >= sx && mouseX <= sx + 44 && mouseY >= sy && mouseY <= sy + 44;
                    int btnColor = hover ? 0xFFAA55FF : 0xFF8844AA;
                    context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("UPGRADE").formatted(net.minecraft.util.Formatting.BOLD), sx + 22, sy + 70, btnColor);
                } else {
                    context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("MAX").formatted(net.minecraft.util.Formatting.BOLD), sx + 22, sy + 70, 0xFF55FF55);
                }

                // Tooltip
                if (mouseX >= sx && mouseX <= sx + 44 && mouseY >= sy && mouseY <= sy + 44) {
                    List<Text> tooltip = new ArrayList<>();
                    tooltip.add(Text.literal(getEnchantName(slot.selectedId())).formatted(net.minecraft.util.Formatting.LIGHT_PURPLE, net.minecraft.util.Formatting.BOLD));
                    tooltip.add(Text.literal("Level " + slot.level()).formatted(net.minecraft.util.Formatting.GRAY));
                    context.drawTooltip(this.textRenderer, tooltip, mouseX, mouseY);
                }
            }
        }

        // 9. Render Info Side Panel on Left
        drawInfoSidePanel(context, left, top);

        // Instructions
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("L to close | Right-click to reset").formatted(net.minecraft.util.Formatting.DARK_GRAY), centerX, top + panelHeight - 12, 0xFF888888);
    }

    private void drawPlayerStatsHUD(DrawContext context) {
        int sx = 10;
        int sy = 10;
        int barWidth = 120;

        context.fill(sx, sy, sx + 140, sy + 65, 0xEE14141A);
        context.fill(sx, sy, sx + 140, sy + 2, 0xFF8844AA);
        context.fill(sx, sy + 63, sx + 140, sy + 65, 0x55888888);
        context.fill(sx, sy, sx + 2, sy + 65, 0x55888888);
        context.fill(sx + 138, sy, sx + 140, sy + 65, 0x55888888);

        context.drawText(this.textRenderer, Text.literal("PLAYER STATS").formatted(net.minecraft.util.Formatting.BOLD, net.minecraft.util.Formatting.LIGHT_PURPLE), sx + 10, sy + 8, 0xFFCC88FF, true);
        context.drawText(this.textRenderer, Text.literal("Mod Level: " + ClientPlayerData.level).formatted(net.minecraft.util.Formatting.WHITE), sx + 10, sy + 22, 0xFFFFFFFF, false);

        // Draw XP bar
        context.fill(sx + 10, sy + 34, sx + 10 + barWidth, sy + 38, 0xFF222222);
        int req = ClientPlayerData.getRequiredXP();
        if (req > 0) {
            int filled = (ClientPlayerData.ex * barWidth) / req;
            if (filled > barWidth) filled = barWidth;
            context.fill(sx + 10, sy + 34, sx + 10 + filled, sy + 38, 0xFFC05DF2);
        }

        // Draw Enchantment Points with custom EP texture
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 100);
        context.drawTexture(EP_TEXTURE, sx + 6, sy + 45, 0, 0, 12, 12, 12, 12);
        context.drawText(this.textRenderer, Text.literal("Points: " + ClientPlayerData.points).formatted(net.minecraft.util.Formatting.GOLD), sx + 22, sy + 48, 0xFFFFAA00, true);
        context.getMatrices().pop();
    }

    private void drawOptionDiamond(DrawContext context, int x, int y, int optIdx, EnchantmentSlot slot, int slotIdx, int mouseX, int mouseY) {
        if (optIdx >= slot.options().size()) return;
        String enchantId = slot.options().get(optIdx);

        int cx = x + 12;
        int cy = y + 12;

        boolean hover = mouseX >= x && mouseX <= x + 24 && mouseY >= y && mouseY <= y + 24;
        int color = getEnchantColor(enchantId);

        context.getMatrices().push();
        context.getMatrices().translate(cx, cy, 0);
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45));

        // Draw option outline and body (size 24x24)
        context.fill(-12, -12, 12, 12, hover ? 0xFFFFFFFF : 0xFF666666);
        context.fill(-11, -11, 11, 11, color | 0xFF000000);

        // Rotate back by -45 degrees so the option image is UPRIGHT (not rotated!)
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45));

        // Draw option texture upright (size 16x16 inside!)
        Identifier textureId = getEnchantmentTexture(enchantId);
        if (client != null && client.getResourceManager().getResource(textureId).isPresent()) {
            RenderSystem.setShaderTexture(0, textureId);
            context.drawTexture(textureId, -8, -8, 0, 0, 16, 16, 16, 16);
        }

        context.getMatrices().pop();

        if (hover) {
            List<Text> tooltip = new ArrayList<>();
            tooltip.add(Text.literal(getEnchantName(enchantId)).formatted(net.minecraft.util.Formatting.GOLD));
            tooltip.add(Text.literal("Click to inspect").formatted(net.minecraft.util.Formatting.GRAY));
            context.drawTooltip(this.textRenderer, tooltip, mouseX, mouseY);
        }
    }

    private void drawInfoSidePanel(DrawContext context, int mainLeft, int mainTop) {
        if (inspectedEnchantId.isEmpty()) return;

        int sideWidth = 160; // Increased width
        int sideLeft = mainLeft - sideWidth - 5; // 5px gap
        int sideHeight = 320;

        // Card structure
        context.fill(sideLeft, mainTop, sideLeft + sideWidth, mainTop + sideHeight, 0xEE14141A);
        context.fill(sideLeft, mainTop, sideLeft + sideWidth, mainTop + 2, 0xFFFFCC00); // gold top accent
        context.fill(sideLeft, mainTop + sideHeight - 2, sideLeft + sideWidth, mainTop + sideHeight, 0x55888888);
        context.fill(sideLeft, mainTop, sideLeft + 2, mainTop + sideHeight, 0x55888888);
        context.fill(sideLeft + sideWidth - 2, mainTop, sideLeft + sideWidth, mainTop + sideHeight, 0x55888888);

        // Enchantment Name and rot45/-45 Diamond Image beside it (left side of title)
        String name = getEnchantName(inspectedEnchantId);
        int color = getEnchantColor(inspectedEnchantId);

        // Draw diamond icon
        int cx = sideLeft + 20;
        int cy = mainTop + 20;
        context.getMatrices().push();
        context.getMatrices().translate(cx, cy, 0);
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45));
        context.fill(-10, -10, 10, 10, 0xFF333333);
        context.fill(-9, -9, 9, 9, color | 0xFF000000);
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45));
        Identifier textureId = getEnchantmentTexture(inspectedEnchantId);
        if (client != null && client.getResourceManager().getResource(textureId).isPresent()) {
            RenderSystem.setShaderTexture(0, textureId);
            context.drawTexture(textureId, -7, -7, 0, 0, 14, 14, 14, 14);
        }
        context.getMatrices().pop();

        // Draw Title text shifted right to accommodate diamond icon
        context.drawText(this.textRenderer, Text.literal(name).formatted(net.minecraft.util.Formatting.BOLD, net.minecraft.util.Formatting.YELLOW), sideLeft + 35, mainTop + 16, 0xFFFFCC00, true);

        // Description textwrapping
        List<String> descLines = wrapDescription(getEnchantDescription(inspectedEnchantId), sideWidth - 25);
        int dy = mainTop + 35;
        for (String line : descLines) {
            context.drawText(this.textRenderer, Text.literal(line).formatted(net.minecraft.util.Formatting.GRAY), sideLeft + 10, dy, 0xFFAAAAAA, false);
            dy += 10;
        }

        // Tiers section
        dy += 10;
        context.drawText(this.textRenderer, Text.literal("TIERS:").formatted(net.minecraft.util.Formatting.UNDERLINE, net.minecraft.util.Formatting.GOLD), sideLeft + 10, dy, 0xFFFFCC00, false);
        dy += 12;

        EnchantmentSlot slot = data.slots().get(inspectedSlotIndex);
        int currentLvl = slot.selectedId().equals(inspectedEnchantId) ? slot.level() : 0;

        for (int l = 1; l <= 3; l++) {
            boolean unlocked = l <= currentLvl;
            net.minecraft.util.Formatting formatColor = unlocked ? net.minecraft.util.Formatting.GREEN : (l == currentLvl + 1 ? net.minecraft.util.Formatting.WHITE : net.minecraft.util.Formatting.DARK_GRAY);
            context.drawText(this.textRenderer, Text.literal("Tier " + l + ": " + getTierDesc(inspectedEnchantId, l)).formatted(formatColor), sideLeft + 10, dy, 0xFFFFFFFF, false);
            dy += 10;

            // Cost: EP Texture and Number next to it
            context.getMatrices().push();
            context.getMatrices().translate(0, 0, 100);
            context.drawTexture(EP_TEXTURE, sideLeft + 10, dy - 1, 0, 0, 12, 12, 12, 12);
            context.drawText(this.textRenderer, "x " + l, sideLeft + 26, dy + 1, formatColor.getColorValue(), false);
            context.getMatrices().pop();

            dy += 14;
        }

        // Fire and Freeze conflict warning
        if (!ToolEnchantmentHelper.canApplyEnchantment(client.player.getMainHandStack(), inspectedEnchantId)) {
            context.drawText(this.textRenderer, Text.literal("FIRE & FREEZE CONFLICT").formatted(net.minecraft.util.Formatting.RED, net.minecraft.util.Formatting.BOLD), sideLeft + 10, mainTop + sideHeight - 65, 0xFFFF5555, false);
        }

        // Button logic
        int btnY = mainTop + sideHeight - 45;
        boolean isMax = currentLvl >= 3;
        boolean canAfford = ClientPlayerData.points >= (currentLvl + 1);
        boolean conflicted = !ToolEnchantmentHelper.canApplyEnchantment(client.player.getMainHandStack(), inspectedEnchantId);
        boolean active = !isMax && canAfford && !conflicted;

        int btnColor = active ? 0xFF8844AA : 0xFF333333;
        context.fill(sideLeft + 15, btnY, sideLeft + sideWidth - 15, btnY + 22, btnColor);

        if (isMax) {
            String maxTxt = "MAXED";
            int tw = this.textRenderer.getWidth(maxTxt);
            context.drawText(this.textRenderer, maxTxt, sideLeft + sideWidth / 2 - tw / 2, btnY + 7, 0xFF888888, true);
        } else if (conflicted) {
            String blockTxt = "BLOCKED";
            int tw = this.textRenderer.getWidth(blockTxt);
            context.drawText(this.textRenderer, blockTxt, sideLeft + sideWidth / 2 - tw / 2, btnY + 7, 0xFF888888, true);
        } else {
            // Draw UPGRADE + EP Texture + Cost Number
            String upgradeTxt = "UPGRADE ";
            int uWidth = this.textRenderer.getWidth(upgradeTxt);
            int totalW = uWidth + 12 + 12; // UPGRADE text + EP icon + "xX" text width
            int startX = sideLeft + sideWidth / 2 - totalW / 2;

            context.drawText(this.textRenderer, upgradeTxt, startX, btnY + 7, active ? 0xFFFFFFFF : 0xFF888888, true);
            
            context.getMatrices().push();
            context.getMatrices().translate(0, 0, 100);
            context.drawTexture(EP_TEXTURE, startX + uWidth, btnY + 5, 0, 0, 12, 12, 12, 12);
            context.drawText(this.textRenderer, "x" + (currentLvl + 1), startX + uWidth + 14, btnY + 7, active ? 0xFFFFFFFF : 0xFF888888, true);
            context.getMatrices().pop();
        }
    }

    private List<String> wrapDescription(String desc, int maxWidth) {
        List<String> list = new ArrayList<>();
        String[] words = desc.split(" ");
        StringBuilder currentLine = new StringBuilder();
        for (String word : words) {
            if (this.textRenderer.getWidth(currentLine.toString() + " " + word) > maxWidth) {
                list.add(currentLine.toString());
                currentLine = new StringBuilder(word);
            } else {
                if (currentLine.length() > 0) currentLine.append(" ");
                currentLine.append(word);
            }
        }
        if (currentLine.length() > 0) list.add(currentLine.toString());
        return list;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.data == null) return super.mouseClicked(mouseX, mouseY, button);

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        int panelWidth = 300;
        int panelHeight = 320;
        int left = centerX - panelWidth / 2;
        int top = centerY - panelHeight / 2;

        int slotStartX = left + 43;
        int slotStartY = top + 205;
        int slotSpacing = 85;

        // 1. Check side panel button clicks first
        if (!inspectedEnchantId.isEmpty()) {
            int sideWidth = 160;
            int sideLeft = left - sideWidth - 5;
            int sideHeight = 320;
            int btnY = top + sideHeight - 45;

            if (mouseX >= sideLeft + 15 && mouseX <= sideLeft + sideWidth - 15 && mouseY >= btnY && mouseY <= btnY + 22) {
                EnchantmentSlot slot = data.slots().get(inspectedSlotIndex);
                int currentLvl = slot.selectedId().equals(inspectedEnchantId) ? slot.level() : 0;
                boolean conflicted = !ToolEnchantmentHelper.canApplyEnchantment(client.player.getMainHandStack(), inspectedEnchantId);
                
                if (currentLvl < 3 && ClientPlayerData.points >= (currentLvl + 1) && !conflicted) {
                    sendUpgradePacket(inspectedSlotIndex, inspectedEnchantId);
                }
                return true;
            }
        }

        // 2. Check main sockets
        for (int i = 0; i < data.slots().size(); i++) {
            EnchantmentSlot slot = data.slots().get(i);
            int sx = slotStartX + i * slotSpacing;
            int sy = slotStartY;

            if (slot.selectedId().isEmpty()) {
                // Top option
                if (checkClick(sx + 10, sy - 24, mouseX, mouseY)) {
                    inspectedSlotIndex = i;
                    inspectedEnchantId = slot.options().get(0);
                    return true;
                }
                // Right option
                if (slot.options().size() > 1 && checkClick(sx + 44, sy + 10, mouseX, mouseY)) {
                    inspectedSlotIndex = i;
                    inspectedEnchantId = slot.options().get(1);
                    return true;
                }
                // Bottom option
                if (slot.options().size() > 2 && checkClick(sx + 10, sy + 44, mouseX, mouseY)) {
                    inspectedSlotIndex = i;
                    inspectedEnchantId = slot.options().get(2);
                    return true;
                }
                // Left option
                if (slot.options().size() > 3 && checkClick(sx - 24, sy + 10, mouseX, mouseY)) {
                    inspectedSlotIndex = i;
                    inspectedEnchantId = slot.options().get(3);
                    return true;
                }
            } else {
                // Occupied slot center click (size 44x44)
                if (mouseX >= sx && mouseX <= sx + 44 && mouseY >= sy && mouseY <= sy + 44) {
                    if (button == 1) { // Right click -> Reset / Refund
                        sendUpgradePacket(i, "");
                        if (inspectedSlotIndex == i) {
                            inspectedEnchantId = "";
                        }
                    } else if (button == 0) { // Left click -> Inspect
                        inspectedSlotIndex = i;
                        inspectedEnchantId = slot.selectedId();
                    }
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean checkClick(int x, int y, double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + 24 && mouseY >= y && mouseY <= y + 24;
    }

    private void sendUpgradePacket(int slotIndex, String enchantmentId) {
        if (this.client != null && this.client.player != null) {
            ClientPlayNetworking.send(new UpgradeEnchantmentPayload(slotIndex, enchantmentId));
            
            ItemStack freshStack = this.client.player.getMainHandStack();
            if (freshStack != null && !freshStack.isEmpty()) {
                ToolEnchantmentHelper.upgradeToolEnchantment(freshStack, slotIndex, enchantmentId, this.client.player.getWorld(), this.client.player);
            }
            refreshData();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_L) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private int getEnchantColor(String id) {
        if (id.contains("chain")) return 0xFFAA00AA;
        if (id.contains("critical_hit")) return 0xFFDD3355;
        if (id.contains("exploding")) return 0xFFCC7722;
        if (id.contains("freezing")) return 0xFF55AABB;
        if (id.contains("radiance")) return 0xFFEEDD44;
        if (id.contains("sharpness")) return 0xFFFF3333;
        if (id.contains("fire_aspect")) return 0xFFFFAA00;
        if (id.contains("knockback")) return 0xFF3333FF;
        if (id.contains("looting")) return 0xFFFFFF33;
        if (id.contains("unbreaking")) return 0xFF888888;
        if (id.contains("power")) return 0xFFFF3333;
        if (id.contains("punch")) return 0xFF3333FF;
        if (id.contains("flame")) return 0xFFFFAA00;
        if (id.contains("infinity")) return 0xFF55FFFF;
        return 0xFF00AA00;
    }

    private String getEnchantName(String id) {
        if (id.contains("critical_hit")) return "Critical Hit";
        if (id.contains("exploding")) return "Exploding";
        if (id.contains("freezing")) return "Freezing";
        if (id.contains("radiance")) return "Radiance";
        if (id.contains("chain")) return "Chain";
        if (id.contains("sharpness")) return "Sharpness";
        if (id.contains("fire_aspect")) return "Fire Aspect";
        if (id.contains("knockback")) return "Knockback";
        if (id.contains("looting")) return "Looting";
        if (id.contains("unbreaking")) return "Unbreaking";
        if (id.contains("power")) return "Power";
        if (id.contains("punch")) return "Punch";
        if (id.contains("flame")) return "Flame";
        if (id.contains("infinity")) return "Infinity";
        return id.substring(id.indexOf(':') + 1);
    }

    private String getEnchantDescription(String id) {
        if (id.contains("critical_hit")) return "Chance to inflict critical hits dealing triple damage.";
        if (id.contains("exploding")) return "Defeated enemies blow up, dealing a portion of their max health as damage.";
        if (id.contains("freezing")) return "Freezes enemies on strike, slowing them down significantly.";
        if (id.contains("radiance")) return "Chance to spawn a circular healing area on hit.";
        if (id.contains("chain")) return "Chain targets together to prevent them from moving.";
        if (id.contains("sharpness")) return "Slightly increases overall base melee damage.";
        if (id.contains("fire_aspect")) return "Sets struck targets on fire for a period of time.";
        return "Enhances weapon abilities and attacks.";
    }

    private String getTierDesc(String id, int tier) {
        if (id.contains("critical_hit")) {
            if (tier == 1) return "10% triple dmg";
            if (tier == 2) return "15% triple dmg";
            return "20% triple dmg";
        }
        if (id.contains("exploding")) {
            if (tier == 1) return "20% max HP dmg";
            if (tier == 2) return "40% max HP dmg";
            return "60% max HP dmg";
        }
        if (id.contains("freezing")) {
            if (tier == 1) return "Slowness II";
            if (tier == 2) return "Slowness III";
            return "Slowness IV";
        }
        if (id.contains("radiance")) {
            if (tier == 1) return "Heal 3 hearts";
            if (tier == 2) return "Heal 5 hearts";
            return "Heal 7 hearts";
        }
        if (id.contains("chain")) {
            if (tier == 1) return "2 mobs, 1s duration";
            if (tier == 2) return "3 mobs, 2s duration";
            return "4 mobs, 3s duration";
        }
        if (id.contains("fire_aspect")) {
            if (tier == 1) return "4s burning";
            if (tier == 2) return "8s burning";
            return "12s burning";
        }
        return "Tier " + tier + " upgrade";
    }

    private Identifier getEnchantmentTexture(String id) {
        String name = id;
        int colon = id.indexOf(':');
        if (colon != -1) {
            name = id.substring(colon + 1);
        }
        return Identifier.of("rkymod", "textures/gui/enchantments/" + name.toLowerCase() + ".png");
    }
}
