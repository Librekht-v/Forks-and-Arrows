package com.forksandarrows.sound;

import com.forksandarrows.ForksAndArrowsMod;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    // Raw tier sounds used by the config screen "Apply" button
    public static final Holder.Reference<SoundEvent> CROSSBOW_TIGHTEN_20_15 =
            register("crossbow_tighten_20_15");
    public static final Holder.Reference<SoundEvent> CROSSBOW_TIGHTEN_14_10 =
            register("crossbow_tighten_14_10");
    public static final Holder.Reference<SoundEvent> CROSSBOW_TIGHTEN_9_5 =
            register("crossbow_tighten_9_5");
    public static final Holder.Reference<SoundEvent> CROSSBOW_TIGHTEN_4_3 =
            register("crossbow_tighten_4_3");

    private ModSounds() {
    }

    private static Holder.Reference<SoundEvent> register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(ForksAndArrowsMod.MOD_ID, path);
        return Registry.registerForHolder(
                BuiltInRegistries.SOUND_EVENT,
                id,
                SoundEvent.createVariableRangeEvent(id)
        );
    }

    public static void register() {
        // Ensures static sound holders are registered during mod init.
    }

    public static Holder<SoundEvent> forSpreadAngle(float angle) {
        if (angle >= 14.5f) {
            return CROSSBOW_TIGHTEN_20_15;
        }
        if (angle >= 9.5f) {
            return CROSSBOW_TIGHTEN_14_10;
        }
        if (angle >= 4.5f) {
            return CROSSBOW_TIGHTEN_9_5;
        }
        return CROSSBOW_TIGHTEN_4_3;
    }
}
