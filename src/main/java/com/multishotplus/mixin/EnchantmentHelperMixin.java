package com.multishotplus.mixin;

import com.multishotplus.config.MultishotPlusConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @Inject(method = "processProjectileSpread", at = @At("RETURN"), cancellable = true)
    private static void multishotPlus$applyConfiguredSpread(
            ServerLevel level,
            ItemStack weapon,
            Entity shooter,
            float baseSpread,
            CallbackInfoReturnable<Float> cir
    ) {
        if (weapon.is(Items.CROSSBOW) && cir.getReturnValue() > 0.0f) {
            cir.setReturnValue(MultishotPlusConfig.get().tensionLevel().spreadAngle() / 2.0f);
        }
    }
}
