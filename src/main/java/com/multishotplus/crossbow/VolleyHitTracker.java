package com.multishotplus.crossbow;

public interface VolleyHitTracker {
    long multishotPlus$getLastVolleyId();

    long multishotPlus$getLastVolleyTick();

    void multishotPlus$setLastVolley(long volleyId, long gameTime);
}
