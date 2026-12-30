package com.multishotplus.client;

import net.fabricmc.api.ClientModInitializer;

public class MultishotPlusClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CrossbowTooltipHandler.register();
    }
}
