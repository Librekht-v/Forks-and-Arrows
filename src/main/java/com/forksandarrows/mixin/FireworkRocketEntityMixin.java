package com.forksandarrows.mixin;

import com.forksandarrows.crossbow.CrossbowProjectileTracker;
import com.forksandarrows.crossbow.CrossbowShotgunHelper;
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
    private transient boolean forksAndArrows$fromCrossbow = false;
    @Unique
    private transient long forksAndArrows$volleyId = 0L;

    @Override
    public void forksAndArrows$markFromCrossbow(long volleyId) {
        this.forksAndArrows$fromCrossbow = true;
        this.forksAndArrows$volleyId = volleyId;
    }

    @Override
    public boolean forksAndArrows$isFromCrossbow() {
        return this.forksAndArrows$fromCrossbow;
    }

    @Override
    public long forksAndArrows$getVolleyId() {
        return this.forksAndArrows$volleyId;
    }

    @Redirect(
            method = "dealExplosionDamage",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"
            )
    )
    private boolean forksAndArrows$applyFireworkBonusDamageAndShotgun(
            LivingEntity target,
            ServerLevel level,
            DamageSource source,
            float amount
    ) {
        FireworkRocketEntity self = (FireworkRocketEntity) (Object) this;
        boolean isCrossbow = this.forksAndArrows$fromCrossbow || self.isShotAtAngle();
        float finalDamage = isCrossbow ? amount + CrossbowShotgunHelper.CROSSBOW_BONUS_DAMAGE : amount;

        CrossbowShotgunHelper.prepareTargetForVolleyHit(target, this.forksAndArrows$volleyId);
        boolean hurt = target.hurtServer(level, source, finalDamage);
        if (hurt) {
            CrossbowShotgunHelper.recordVolleyHit(target, this.forksAndArrows$volleyId);
        }
        return hurt;
    }
}
