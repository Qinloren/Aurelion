package com.zeeyeh.aurelion.hybrid.bootstrap;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.launch.knot.Knot;
import net.fabricmc.loader.impl.util.SystemProperties;

/** Aurelion's system-classloader entry point. Do not load Paper classes here. */
public final class AurelionLauncher {
    private AurelionLauncher() {
    }

    public static void main(final String[] args) {
        System.setProperty(SystemProperties.SKIP_MC_PROVIDER, "true");
        System.setProperty(SystemProperties.DEVELOPMENT, "false");
        System.setProperty(SystemProperties.NO_GUI, "true");
        System.out.println("[Aurelion/Fabric] Starting Knot (server)");
        Knot.launch(args, EnvType.SERVER);
    }
}
