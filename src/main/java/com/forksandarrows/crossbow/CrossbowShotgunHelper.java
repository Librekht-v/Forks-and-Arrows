package com.forksandarrows.crossbow;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.concurrent.atomic.AtomicLong;

public final class CrossbowShotgunHelper {
    public static final float CROSSBOW_BONUS_DAMAGE = 2.0f;
    private static final long VOLLEY_WINDOW_TICKS = 10L;

    private static final AtomicLong VOLLEY_COUNTER = new AtomicLong(1L);
    private static final ThreadLocal<Long> ACTIVE_VOLLEY_ID = new ThreadLocal<>();

    private CrossbowShotgunHelper() {
    }

    public static void beginVolley() {
        ACTIVE_VOLLEY_ID.set(VOLLEY_COUNTER.getAndIncrement());
    }

    public static void endVolley() {
        ACTIVE_VOLLEY_ID.remove();
    }

    public static long currentVolleyId() {
        Long id = ACTIVE_VOLLEY_ID.get();
        return id != null ? id : 0L;
    }

    public static void prepareTargetForVolleyHit(Entity target, long volleyId) {
        if (volleyId == 0L) {
            return;
        }
        if (target instanceof LivingEntity living && living instanceof VolleyHitTracker tracker) {
            long gameTime = living.level().getGameTime();
            if (tracker.forksAndArrows$getLastVolleyId() == volleyId
                    && (gameTime - tracker.forksAndArrows$getLastVolleyTick()) <= VOLLEY_WINDOW_TICKS) {
                living.invulnerableTime = 0;
            }
        }
    }

    public static void recordVolleyHit(Entity target, long volleyId) {
        if (volleyId == 0L) {
            return;
        }
        if (target instanceof LivingEntity living && living instanceof VolleyHitTracker tracker) {
            tracker.forksAndArrows$setLastVolley(volleyId, living.level().getGameTime());
        }
    }
}
