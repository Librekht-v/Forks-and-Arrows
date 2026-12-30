package com.multishotplus.mixin;

import com.multishotplus.crossbow.CrossbowProjectileTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Consumer;

@Mixin(Arrow.class)
public abstract class ArrowMixin {
    @Redirect(
            method = "doPostHurtEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/alchemy/PotionContents;forEachEffect(Ljava/util/function/Consumer;F)V"
            )
    )
    private void multishotPlus$applyCrossbowInstantEffects(
            PotionContents contents,
            Consumer<MobEffectInstance> consumer,
            float durationScale,
            LivingEntity target
    ) {
        Arrow self = (Arrow) (Object) this;
        ItemStack weapon = self.getWeaponItem();
        boolean isCrossbow = (self instanceof CrossbowProjectileTracker tracker && tracker.multishotPlus$isFromCrossbow())
                || (weapon != null && weapon.is(Items.CROSSBOW));
        if (!isCrossbow) {
            contents.forEachEffect(consumer, durationScale);
            return;
        }

        contents.forEachEffect(effect -> {
            MobEffect mobEffect = effect.getEffect().value();
            if (mobEffect.isInstantaneous()) {
                if (target.level() instanceof ServerLevel serverLevel
                        && target.isAlive()
                        && target.isAffectedByPotions()
                        && target.canBeAffected(effect)) {
                    int previousInvulnerableTime = target.invulnerableTime;
                    Vec3 previousDeltaMovement = target.getDeltaMovement();
                    target.invulnerableTime = 0;
                    try {
                        mobEffect.applyInstantaneousEffect(
                                serverLevel,
                                self,
                                self.getOwner(),
                                target,
                                effect.getAmplifier(),
                                1.0
                        );
                    } finally {
                        target.setDeltaMovement(previousDeltaMovement);
                        if (target.invulnerableTime < previousInvulnerableTime) {
                            target.invulnerableTime = previousInvulnerableTime;
                        }
                    }
                }
                return;
            }
            consumer.accept(effect);
        }, durationScale);
    }
}
