package com.forksandarrows;

import com.forksandarrows.config.ForksAndArrowsConfig;
import com.forksandarrows.fuel.ModFuels;
import com.forksandarrows.item.TridentRangeModifier;
import com.forksandarrows.sound.ModSounds;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForksAndArrowsMod implements ModInitializer {
    public static final String MOD_ID = "forks_and_arrows";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ForksAndArrowsConfig.load();
        TridentRangeModifier.init();
        ModFuels.register();
        ModSounds.register();
        LOGGER.info("Forks&Arrows initialized (trident reach=3.45, crossbow spread={} deg, reload penalty=+{}s)",
                ForksAndArrowsConfig.get().multishotSpreadAngle,
                ForksAndArrowsConfig.computeReloadPenaltySeconds(ForksAndArrowsConfig.get().multishotSpreadAngle));
    }
}
