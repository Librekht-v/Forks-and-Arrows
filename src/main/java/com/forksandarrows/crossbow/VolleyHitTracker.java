package com.forksandarrows.crossbow;

public interface VolleyHitTracker {
    long forksAndArrows$getLastVolleyId();

    long forksAndArrows$getLastVolleyTick();

    void forksAndArrows$setLastVolley(long volleyId, long gameTime);
}
