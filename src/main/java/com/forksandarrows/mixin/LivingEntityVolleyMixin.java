package com.forksandarrows.mixin;

import com.forksandarrows.crossbow.VolleyHitTracker;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntity.class)
public abstract class LivingEntityVolleyMixin implements VolleyHitTracker {
    @Unique
    private transient long forksAndArrows$lastVolleyId = 0L;
    @Unique
    private transient long forksAndArrows$lastVolleyTick = Long.MIN_VALUE;

    @Override
    public long forksAndArrows$getLastVolleyId() {
        return this.forksAndArrows$lastVolleyId;
    }

    @Override
    public long forksAndArrows$getLastVolleyTick() {
        return this.forksAndArrows$lastVolleyTick;
    }

    @Override
    public void forksAndArrows$setLastVolley(long volleyId, long gameTime) {
        this.forksAndArrows$lastVolleyId = volleyId;
        this.forksAndArrows$lastVolleyTick = gameTime;
    }
}
