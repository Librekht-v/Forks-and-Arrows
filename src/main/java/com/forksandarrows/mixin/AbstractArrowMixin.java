package com.forksandarrows.mixin;

import com.forksandarrows.crossbow.CrossbowProjectileTracker;
import com.forksandarrows.crossbow.CrossbowShotgunHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin implements CrossbowProjectileTracker {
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
            method = "onHitEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
            )
    )
    private boolean forksAndArrows$applyBonusDamageAndShotgun(Entity target, DamageSource source, float amount) {
        AbstractArrow self = (AbstractArrow) (Object) this;
        ItemStack weapon = self.getWeaponItem();
        boolean isCrossbow = this.forksAndArrows$fromCrossbow || (weapon != null && weapon.is(Items.CROSSBOW));
        float finalDamage = isCrossbow ? amount + CrossbowShotgunHelper.CROSSBOW_BONUS_DAMAGE : amount;

        CrossbowShotgunHelper.prepareTargetForVolleyHit(target, this.forksAndArrows$volleyId);
        boolean hurt = target.hurtOrSimulate(source, finalDamage);
        if (hurt) {
            CrossbowShotgunHelper.recordVolleyHit(target, this.forksAndArrows$volleyId);
        }
        return hurt;
    }
}
