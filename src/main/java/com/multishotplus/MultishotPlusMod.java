package com.multishotplus;

import com.multishotplus.config.MultishotPlusConfig;
import com.multishotplus.config.TensionLevel;
import com.multishotplus.item.TridentRangeModifier;
import com.multishotplus.sound.ModSounds;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MultishotPlusMod implements ModInitializer {
    public static final String MOD_ID = "multishot_plus";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        MultishotPlusConfig.load();
        TridentRangeModifier.init();
        ModSounds.register();
        TensionLevel level = MultishotPlusConfig.get().tensionLevel();
        LOGGER.info("Multishot Plus initialized (trident reach=3.45, tension={} [{} deg, +{}t])",
                level.roman(), level.spreadAngle(), level.penaltyTicks());
    }
}
