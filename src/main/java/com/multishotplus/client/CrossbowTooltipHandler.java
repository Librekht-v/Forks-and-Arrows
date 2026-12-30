package com.multishotplus.client;

import com.multishotplus.config.MultishotPlusConfig;
import com.multishotplus.config.TensionLevel;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;
import java.util.Locale;

public final class CrossbowTooltipHandler {
    private static final int DARK_GRAY_RGB = TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY).getValue();

    private CrossbowTooltipHandler() {
    }

    public static void register() {
        ItemTooltipCallback.EVENT.register(CrossbowTooltipHandler::appendCrossbowTooltip);
    }

    private static void appendCrossbowTooltip(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipFlag flag,
            List<Component> lines
    ) {
        if (!flag.isAdvanced() || !stack.is(Items.CROSSBOW)) {
            return;
        }

        int qcLevel = getQuickChargeLevel(stack);
        boolean hasMultishot = EnchantmentHelper.has(stack, EnchantmentEffectComponents.PROJECTILE_SPREAD);
        TensionLevel activeTension = hasMultishot ? MultishotPlusConfig.get().tensionLevel() : TensionLevel.LEVEL_1;
        String reloadStr = String.format(Locale.ROOT, "%.2f", activeTension.reloadSeconds(qcLevel));

        // Insert green reload line (matching vanilla sword attribute color) right above durability / F3+H lines.
        Component reloadLine = Component.translatable("tooltip.multishot_plus.reload", reloadStr)
                .withStyle(ChatFormatting.DARK_GREEN);
        int reloadInsertIndex = findInsertIndex(lines);
        lines.add(reloadInsertIndex, reloadLine);

        // Insert indented gray grouping line directly under the Multishot enchantment line.
        if (hasMultishot) {
            Component groupingLine = Component.literal("  ")
                    .append(Component.translatable("tooltip.multishot_plus.grouping", activeTension.roman()))
                    .withStyle(ChatFormatting.GRAY);
            int multishotIdx = findMultishotLineIndex(lines);
            if (multishotIdx >= 0) {
                lines.add(multishotIdx + 1, groupingLine);
            } else {
                lines.add(Math.min(reloadInsertIndex, lines.size()), groupingLine);
            }
        }
    }

    private static int findMultishotLineIndex(List<Component> lines) {
        for (int i = 0; i < lines.size(); i++) {
            if (containsTranslationKey(lines.get(i), "enchantment.minecraft.multishot")) {
                return i;
            }
        }
        return -1;
    }

    private static boolean containsTranslationKey(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents tc && key.equals(tc.getKey())) {
            return true;
        }
        for (Component sibling : component.getSiblings()) {
            if (containsTranslationKey(sibling, key)) {
                return true;
            }
        }
        return false;
    }

    private static int getQuickChargeLevel(ItemStack stack) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            if (entry.getKey().is(Enchantments.QUICK_CHARGE)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    private static int findInsertIndex(List<Component> lines) {
        int idx = lines.size();
        while (idx > 0) {
            Component line = lines.get(idx - 1);
            if (isDarkGrayLine(line) || isDurabilityLine(line)) {
                idx--;
            } else {
                break;
            }
        }
        return idx;
    }

    private static boolean isDurabilityLine(Component component) {
        return component.getContents() instanceof TranslatableContents tc
                && "item.durability".equals(tc.getKey());
    }

    private static boolean isDarkGrayLine(Component component) {
        Style style = component.getStyle();
        TextColor color = style.getColor();
        return color != null && color.getValue() == DARK_GRAY_RGB;
    }
}
