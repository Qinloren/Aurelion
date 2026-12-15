package com.zeeyeh.aurelion.hybrid.loader.fabric;

import java.io.File;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import net.fabricmc.loader.impl.game.minecraft.Hooks;

/** Source-level lifecycle adapter for Paper's main(OptionSet) server path. */
public final class FabricRuntime {
    private static ClassLoader gameLoader;
    private static boolean initialized;
    private static boolean instanceBound;

    private FabricRuntime() {
    }

    static synchronized void activate(final ClassLoader loader) {
        if (gameLoader != null) {
            throw new IllegalStateException("Fabric runtime already active");
        }
        gameLoader = loader;
    }

    public static synchronized void initializeMods() {
        if (gameLoader == null) {
            return; // Standard Paper distribution launch: Fabric was not started.
        }
        if (initialized) {
            throw new IllegalStateException("Fabric entrypoints already invoked");
        }
        final File directory = FabricLoaderImpl.INSTANCE.getGameDir().toFile();
        System.out.println("[Aurelion/Fabric] Invoking main and server entrypoints");
        Hooks.startServer(directory, null);
        initialized = true;
        System.out.println("[Aurelion/Fabric] Fabric mod initialization complete");
    }

    public static synchronized void bindServer(final Object server) {
        if (gameLoader == null) {
            return;
        }
        if (!initialized || instanceBound || server.getClass().getClassLoader() != gameLoader) {
            throw new IllegalStateException("Invalid Fabric server instance or lifecycle");
        }
        Hooks.setGameInstance(server);
        instanceBound = true;
        System.out.println("[Aurelion/Fabric] DedicatedServer instance bound");
    }
}
