package com.forksandarrows.mixin;

import com.forksandarrows.config.ForksAndArrowsConfig;
import com.forksandarrows.crossbow.CrossbowProjectileTracker;
import com.forksandarrows.crossbow.CrossbowShotgunHelper;
import com.forksandarrows.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {
    @Inject(method = "createProjectile", at = @At("RETURN"))
    private void forksAndArrows$markCrossbowProjectile(
            Level level,
            LivingEntity shooter,
            ItemStack weapon,
            ItemStack projectileItem,
            boolean isCrit,
            CallbackInfoReturnable<Projectile> cir
    ) {
        if (cir.getReturnValue() instanceof CrossbowProjectileTracker tracker) {
            tracker.forksAndArrows$markFromCrossbow(CrossbowShotgunHelper.currentVolleyId());
        }
    }

    @Inject(method = "getChargeDuration", at = @At("RETURN"), cancellable = true)
    private static void forksAndArrows$addReloadPenalty(
            ItemStack stack,
            LivingEntity entity,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (EnchantmentHelper.has(stack, EnchantmentEffectComponents.PROJECTILE_SPREAD)) {
            float penaltySec = ForksAndArrowsConfig.computeReloadPenaltySeconds(
                    ForksAndArrowsConfig.get().multishotSpreadAngle
            );
            if (penaltySec > 0.0f) {
                cir.setReturnValue(cir.getReturnValue() + Math.round(penaltySec * 20.0f));
            }
        }
    }

    @Inject(method = "getChargingSounds", at = @At("RETURN"), cancellable = true)
    private static void forksAndArrows$applyTighteningChargeSound(
            ItemStack stack,
            CallbackInfoReturnable<CrossbowItem.ChargingSounds> cir
    ) {
        if (EnchantmentHelper.has(stack, EnchantmentEffectComponents.PROJECTILE_SPREAD)) {
            CrossbowItem.ChargingSounds original = cir.getReturnValue();
            if (original != null) {
                cir.setReturnValue(new CrossbowItem.ChargingSounds(
                        Optional.of(ModSounds.forSpreadAngle(ForksAndArrowsConfig.get().multishotSpreadAngle)),
                        Optional.empty(),
                        original.end()
                ));
            }
        }
    }
}
