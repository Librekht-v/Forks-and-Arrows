package com.multishotplus.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.multishotplus.config.MultishotPlusConfig;
import com.multishotplus.config.TensionLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    private static final float SHAKE_Y_MULTIPLIER = 1.0f;
    private static final float SHAKE_X_MULTIPLIER = 0.5f;

    @Inject(
            method = "submitArmWithItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V",
                    ordinal = 0,
                    shift = At.Shift.AFTER
            ),
            slice = @Slice(
                    from = @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/item/CrossbowItem;getChargeDuration(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)I"
                    )
            )
    )
    private void multishotPlus$applyCrossbowShake(
            AbstractClientPlayer player,
            float partialTick,
            float pitch,
            InteractionHand hand,
            float swingProgress,
            ItemStack stack,
            float equipProgress,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int light,
            CallbackInfo ci
    ) {
        int chargeTicks = CrossbowItem.getChargeDuration(stack, player);
        if (chargeTicks <= 0) {
            return;
        }
        float timeUsed = (float) stack.getUseDuration(player) - ((float) player.getUseItemRemainingTicks() - partialTick + 1.0f);
        float chargeProgress = Math.min(1.0f, timeUsed / (float) chargeTicks);
        if (chargeProgress <= 0.1f) {
            return;
        }

        float ramp = chargeProgress - 0.1f;
        float waveY = Mth.sin((timeUsed - 0.1f) * 1.3f);
        float waveX = Mth.sin((timeUsed - 0.1f) * 1.95f + 1.1f);

        boolean hasMultishot = EnchantmentHelper.has(stack, EnchantmentEffectComponents.PROJECTILE_SPREAD);
        TensionLevel level = MultishotPlusConfig.get().tensionLevel();
        float timeFactor = chargeTicks / 25.0f;
        float tensionBoost;
        if (!hasMultishot || level == TensionLevel.LEVEL_1) {
            tensionBoost = Math.max(0.70f, timeFactor);
        } else if (level == TensionLevel.LEVEL_2) {
            tensionBoost = 1.35f * Math.max(0.85f, timeFactor);
        } else {
            tensionBoost = 1.80f * Math.max(0.95f, timeFactor);
        }

        float vanillaY = waveY * ramp * 0.004f;
        float targetY = waveY * ramp * 0.004f * tensionBoost * SHAKE_Y_MULTIPLIER;
        float targetX = waveX * ramp * 0.0018f * tensionBoost * SHAKE_X_MULTIPLIER;
        poseStack.translate(targetX, targetY - vanillaY, 0.0f);
    }
}
