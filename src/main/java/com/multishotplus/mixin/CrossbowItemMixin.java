package com.multishotplus.mixin;

import com.multishotplus.config.MultishotPlusConfig;
import com.multishotplus.config.TensionLevel;
import com.multishotplus.crossbow.CrossbowProjectileTracker;
import com.multishotplus.crossbow.CrossbowShotgunHelper;
import com.multishotplus.sound.ModSounds;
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
    private void multishotPlus$markCrossbowProjectile(
            Level level,
            LivingEntity shooter,
            ItemStack weapon,
            ItemStack projectileItem,
            boolean isCrit,
            CallbackInfoReturnable<Projectile> cir
    ) {
        if (cir.getReturnValue() instanceof CrossbowProjectileTracker tracker) {
            tracker.multishotPlus$markFromCrossbow(CrossbowShotgunHelper.currentVolleyId());
        }
    }

    @Inject(method = "getChargeDuration", at = @At("RETURN"), cancellable = true)
    private static void multishotPlus$addReloadPenalty(
            ItemStack stack,
            LivingEntity entity,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (EnchantmentHelper.has(stack, EnchantmentEffectComponents.PROJECTILE_SPREAD)) {
            int penaltyTicks = MultishotPlusConfig.get().tensionLevel().penaltyTicks();
            if (penaltyTicks > 0) {
                cir.setReturnValue(cir.getReturnValue() + penaltyTicks);
            }
        }
    }

    @Inject(method = "onUseTick", at = @At("HEAD"), cancellable = true)
    private void multishotPlus$playNaturalReloadSounds(
            Level level,
            LivingEntity entity,
            ItemStack stack,
            int remainingUseDuration,
            CallbackInfo ci
    ) {
        if (level.isClientSide() || !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PROJECTILE_SPREAD)) {
            return;
        }
        // Grouping I (20°) keeps 100% untouched vanilla crossbow sounds.
        if (MultishotPlusConfig.get().tensionLevel() == TensionLevel.LEVEL_1) {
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
        float startPitch;
        float midPitch;
        float endPitch;

        if (chargeTicks <= 13) {
            startSound = SoundEvents.CROSSBOW_QUICK_CHARGE_3.value();
            midSound = null;
            startPitch = Mth.clamp(10.5f / chargeTicks, 0.84f, 1.02f);
            midPitch = startPitch;
            endPitch = 1.0f;
        } else if (chargeTicks <= 18) {
            startSound = SoundEvents.CROSSBOW_QUICK_CHARGE_2.value();
            midSound = null;
            startPitch = Mth.clamp(15.0f / chargeTicks, 0.85f, 1.05f);
            midPitch = startPitch;
            endPitch = 1.0f;
        } else if (chargeTicks <= 23) {
            startSound = SoundEvents.CROSSBOW_QUICK_CHARGE_1.value();
            midSound = null;
            startPitch = Mth.clamp(20.0f / chargeTicks, 0.86f, 1.05f);
            midPitch = startPitch;
            endPitch = 1.0f;
        } else {
            // Excludes loading_start and loading_middle1; uses quick_charge_1 + loading_middle2/3/4 (CROSSBOW_TENSION_3).
            startSound = SoundEvents.CROSSBOW_QUICK_CHARGE_1.value();
            midSound = ModSounds.CROSSBOW_TENSION_3.value();
            startPitch = Mth.clamp(1.00f - ((chargeTicks - 24.0f) / 15.0f) * 0.10f, 0.90f, 1.00f);
            midPitch = Mth.clamp(0.98f - ((chargeTicks - 24.0f) / 15.0f) * 0.12f, 0.85f, 0.98f);
            endPitch = Mth.clamp(1.00f - ((chargeTicks - 24.0f) / 15.0f) * 0.06f, 0.94f, 1.00f);
        }

        if (progress >= 0.2f && !this.startSoundPlayed) {
            this.startSoundPlayed = true;
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    startSound, SoundSource.PLAYERS, 0.5f, startPitch);
        }
        if (progress >= 0.5f && !this.midLoadSoundPlayed) {
            this.midLoadSoundPlayed = true;
            if (midSound != null) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        midSound, SoundSource.PLAYERS, 0.5f, midPitch);
            }
        }
        if (progress >= 1.0f && !CrossbowItem.isCharged(stack) && tryLoadProjectiles(entity, stack)) {
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.CROSSBOW_LOADING_END.value(), entity.getSoundSource(), 1.0f, endPitch);
        }

        ci.cancel();
    }
}
