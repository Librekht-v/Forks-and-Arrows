package com.forksandarrows.mixin;

import com.forksandarrows.crossbow.CrossbowShotgunHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {
    @Inject(method = "shoot", at = @At("HEAD"))
    private void forksAndArrows$beginVolley(
            ServerLevel level,
            LivingEntity shooter,
            InteractionHand hand,
            ItemStack weapon,
            List<ItemStack> projectiles,
            float speed,
            float uncertainty,
            boolean crit,
            LivingEntity target,
            CallbackInfo ci
    ) {
        if (weapon.is(Items.CROSSBOW) && projectiles.size() > 1) {
            CrossbowShotgunHelper.beginVolley();
        }
    }

    @Inject(method = "shoot", at = @At("RETURN"))
    private void forksAndArrows$endVolley(
            ServerLevel level,
            LivingEntity shooter,
            InteractionHand hand,
            ItemStack weapon,
            List<ItemStack> projectiles,
            float speed,
            float uncertainty,
            boolean crit,
            LivingEntity target,
            CallbackInfo ci
    ) {
        CrossbowShotgunHelper.endVolley();
    }
}
