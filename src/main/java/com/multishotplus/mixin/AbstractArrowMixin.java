package com.multishotplus.mixin;

import com.multishotplus.crossbow.CrossbowProjectileTracker;
import com.multishotplus.crossbow.CrossbowShotgunHelper;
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
            method = "onHitEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
            )
    )
    private boolean multishotPlus$applyBonusDamageAndShotgun(Entity target, DamageSource source, float amount) {
        AbstractArrow self = (AbstractArrow) (Object) this;
        ItemStack weapon = self.getWeaponItem();
        boolean isCrossbow = this.multishotPlus$fromCrossbow || (weapon != null && weapon.is(Items.CROSSBOW));
        float finalDamage = isCrossbow ? amount + CrossbowShotgunHelper.CROSSBOW_BONUS_DAMAGE : amount;

        CrossbowShotgunHelper.prepareTargetForVolleyHit(target, this.multishotPlus$volleyId);
        boolean hurt = target.hurtOrSimulate(source, finalDamage);
        if (hurt) {
            CrossbowShotgunHelper.recordVolleyHit(target, this.multishotPlus$volleyId);
        }
        return hurt;
    }
}
