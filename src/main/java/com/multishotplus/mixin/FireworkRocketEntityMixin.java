package com.multishotplus.mixin;

import com.multishotplus.crossbow.CrossbowProjectileTracker;
import com.multishotplus.crossbow.CrossbowShotgunHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityMixin implements CrossbowProjectileTracker {
    @Unique
    private transient boolean multishotPlus$fromCrossbow = false;
    @Unique
    private transient long multishotPlus$volleyId = 0L;

    @Override
    public void multishotPlus$markFromCrossbow(long volleyId) {
        this.multishotPlus$fromCrossbow = true;
        this.multishotPlus$volleyId = volleyId;
    }

    @Override
    public boolean multishotPlus$isFromCrossbow() {
        return this.multishotPlus$fromCrossbow;
    }

    @Override
    public long multishotPlus$getVolleyId() {
        return this.multishotPlus$volleyId;
    }

    @Redirect(
            method = "dealExplosionDamage",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"
            )
    )
    private boolean multishotPlus$applyFireworkBonusDamageAndShotgun(
            LivingEntity target,
            ServerLevel level,
            DamageSource source,
            float amount
    ) {
        FireworkRocketEntity self = (FireworkRocketEntity) (Object) this;
        boolean isCrossbow = this.multishotPlus$fromCrossbow || self.isShotAtAngle();
        float finalDamage = isCrossbow ? amount + CrossbowShotgunHelper.CROSSBOW_BONUS_DAMAGE : amount;

        CrossbowShotgunHelper.prepareTargetForVolleyHit(target, this.multishotPlus$volleyId);
        boolean hurt = target.hurtServer(level, source, finalDamage);
        if (hurt) {
            CrossbowShotgunHelper.recordVolleyHit(target, this.multishotPlus$volleyId);
        }
        return hurt;
    }
}
