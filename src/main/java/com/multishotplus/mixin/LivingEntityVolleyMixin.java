package com.multishotplus.mixin;

import com.multishotplus.crossbow.VolleyHitTracker;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntity.class)
public abstract class LivingEntityVolleyMixin implements VolleyHitTracker {
    @Unique
    private transient long multishotPlus$lastVolleyId = 0L;
    @Unique
    private transient long multishotPlus$lastVolleyTick = Long.MIN_VALUE;

    @Override
    public long multishotPlus$getLastVolleyId() {
        return this.multishotPlus$lastVolleyId;
    }

    @Override
    public long multishotPlus$getLastVolleyTick() {
        return this.multishotPlus$lastVolleyTick;
    }

    @Override
    public void multishotPlus$setLastVolley(long volleyId, long gameTime) {
        this.multishotPlus$lastVolleyId = volleyId;
        this.multishotPlus$lastVolleyTick = gameTime;
    }
}
