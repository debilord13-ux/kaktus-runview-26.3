package dev.kaktus.runview;

import net.fabricmc.api.ClientModInitializer;

public final class RunViewClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RunViewConfig.load();
        RunViewState.reset();
    }
}
