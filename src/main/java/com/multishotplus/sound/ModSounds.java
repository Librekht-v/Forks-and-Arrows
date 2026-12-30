package com.multishotplus.sound;

import com.multishotplus.MultishotPlusMod;
import com.multishotplus.config.TensionLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    // UI "Apply" confirmation sounds mapped directly to the 3 folders in "crossbow sounds".
    public static final Holder.Reference<SoundEvent> CROSSBOW_TENSION_1 =
            register("crossbow_tension_1"); // 20° (20 угол)
    public static final Holder.Reference<SoundEvent> CROSSBOW_TENSION_2 =
            register("crossbow_tension_2"); // 10° (10 угол)
    public static final Holder.Reference<SoundEvent> CROSSBOW_TENSION_3 =
            register("crossbow_tension_3"); // 5°  (5 уровнь)

    private ModSounds() {
    }

    private static Holder.Reference<SoundEvent> register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(MultishotPlusMod.MOD_ID, path);
        return Registry.registerForHolder(
                BuiltInRegistries.SOUND_EVENT,
                id,
                SoundEvent.createVariableRangeEvent(id)
        );
    }

    public static void register() {
        // Ensures static sound holders are registered during mod init.
    }

    public static Holder<SoundEvent> forTensionLevel(TensionLevel level) {
        return switch (level) {
            case LEVEL_1 -> CROSSBOW_TENSION_1;
            case LEVEL_2 -> CROSSBOW_TENSION_2;
            case LEVEL_3 -> CROSSBOW_TENSION_3;
        };
    }
}
