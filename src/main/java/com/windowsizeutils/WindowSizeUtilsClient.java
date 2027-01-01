package com.windowsizeutils;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

public class WindowSizeUtilsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        WindowSizeConfig.load();
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> WindowSizeManager.applySavedSettingsOnStartup());
    }
}
