package com.forksandarrows.mixin;

import com.forksandarrows.config.ForksAndArrowsConfig;
import com.forksandarrows.crossbow.CrossbowProjectileTracker;
import com.forksandarrows.crossbow.CrossbowShotgunHelper;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {
    @Shadow
    private boolean startSoundPlayed;

    @Shadow
    private boolean midLoadSoundPlayed;

    @Shadow
    private static boolean tryLoadProjectiles(LivingEntity shooter, ItemStack weapon) {
        throw new AssertionError();
    }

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

    @Inject(method = "onUseTick", at = @At("HEAD"), cancellable = true)
    private void forksAndArrows$playNaturalReloadSounds(
            Level level,
            LivingEntity entity,
            ItemStack stack,
            int remainingUseDuration,
            CallbackInfo ci
    ) {
        if (level.isClientSide() || !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PROJECTILE_SPREAD)) {
            return;
        }
        int chargeTicks = CrossbowItem.getChargeDuration(stack, entity);
        if (chargeTicks <= 0) {
            return;
        }

        float progress = (float) (stack.getUseDuration(entity) - remainingUseDuration) / (float) chargeTicks;
        if (progress < 0.2f) {
            this.startSoundPlayed = false;
            this.midLoadSoundPlayed = false;
        }

        SoundEvent startSound;
        SoundEvent midSound;
        float pullPitch;
        float endPitch;

        if (chargeTicks <= 13) {
            startSound = SoundEvents.CROSSBOW_QUICK_CHARGE_3.value();
            midSound = null;
            pullPitch = Mth.clamp(10.5f / chargeTicks, 0.84f, 1.02f);
            endPitch = 1.0f;
        } else if (chargeTicks <= 18) {
            startSound = SoundEvents.CROSSBOW_QUICK_CHARGE_2.value();
            midSound = null;
            pullPitch = Mth.clamp(15.0f / chargeTicks, 0.85f, 1.05f);
            endPitch = 1.0f;
        } else if (chargeTicks <= 23) {
            startSound = SoundEvents.CROSSBOW_QUICK_CHARGE_1.value();
            midSound = null;
            pullPitch = Mth.clamp(20.0f / chargeTicks, 0.86f, 1.05f);
            endPitch = 1.0f;
        } else {
            // Vanilla 2-stage pull feels much more natural on slow/heavy draws (1.20–1.90s).
            startSound = SoundEvents.CROSSBOW_LOADING_START.value();
            midSound = SoundEvents.CROSSBOW_LOADING_MIDDLE.value();
            pullPitch = Mth.clamp(1.00f - ((chargeTicks - 25.0f) / 13.0f) * 0.20f, 0.78f, 1.04f);
            endPitch = Mth.clamp(1.00f - Math.max(0.0f, (chargeTicks - 25.0f) / 13.0f) * 0.10f, 0.90f, 1.00f);
        }

        if (progress >= 0.2f && !this.startSoundPlayed) {
            this.startSoundPlayed = true;
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    startSound, SoundSource.PLAYERS, 0.5f, pullPitch);
        }
        if (progress >= 0.5f && !this.midLoadSoundPlayed) {
            this.midLoadSoundPlayed = true;
            if (midSound != null) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        midSound, SoundSource.PLAYERS, 0.5f, pullPitch);
            }
        }
        if (progress >= 1.0f && !CrossbowItem.isCharged(stack) && tryLoadProjectiles(entity, stack)) {
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.CROSSBOW_LOADING_END.value(), entity.getSoundSource(), 1.0f, endPitch);
        }

        ci.cancel();
    }
}
