package com.multishotplus.config;

public enum TensionLevel {
    LEVEL_1(1, "I", 20, 0),    // 20 deg (vanilla): +0.00s -> 1.25 / 1.00 / 0.75 / 0.50 s
    LEVEL_2(2, "II", 10, 7),   // 10 deg:           +0.35s -> 1.60 / 1.35 / 1.10 / 0.85 s
    LEVEL_3(3, "III", 5, 14);  // 5 deg:            +0.70s -> 1.95 / 1.70 / 1.45 / 1.20 s

    public static final int BASE_CHARGE_TICKS = 25;
    public static final int QUICK_CHARGE_REDUCTION_TICKS = 5;

    private final int levelNumber;
    private final String roman;
    private final int spreadAngle;
    private final int penaltyTicks;

    TensionLevel(int levelNumber, String roman, int spreadAngle, int penaltyTicks) {
        this.levelNumber = levelNumber;
        this.roman = roman;
        this.spreadAngle = spreadAngle;
        this.penaltyTicks = penaltyTicks;
    }

    public int levelNumber() {
        return this.levelNumber;
    }

    public String roman() {
        return this.roman;
    }

    public int spreadAngle() {
        return this.spreadAngle;
    }

    public int penaltyTicks() {
        return this.penaltyTicks;
    }

    public float penaltySeconds() {
        return this.penaltyTicks / 20.0f;
    }

    public int totalTicks(int quickChargeLevel) {
        int qc = Math.max(0, quickChargeLevel);
        return Math.max(0, BASE_CHARGE_TICKS - qc * QUICK_CHARGE_REDUCTION_TICKS + this.penaltyTicks);
    }

    public float reloadSeconds(int quickChargeLevel) {
        return totalTicks(quickChargeLevel) / 20.0f;
    }

    /** Slider order left-to-right: 0 -> LEVEL_3 (5°), 1 -> LEVEL_2 (10°), 2 -> LEVEL_1 (20°). */
    public int sliderIndex() {
        return switch (this) {
            case LEVEL_3 -> 0;
            case LEVEL_2 -> 1;
            case LEVEL_1 -> 2;
        };
    }

    public static TensionLevel fromSliderIndex(int index) {
        if (index <= 0) {
            return LEVEL_3;
        }
        if (index == 1) {
            return LEVEL_2;
        }
        return LEVEL_1;
    }

    public static TensionLevel fromAngle(float angle) {
        if (Float.isNaN(angle) || Float.isInfinite(angle)) {
            return LEVEL_1;
        }
        if (angle <= 7.5f) {
            return LEVEL_3;
        }
        if (angle <= 15.0f) {
            return LEVEL_2;
        }
        return LEVEL_1;
    }
}
