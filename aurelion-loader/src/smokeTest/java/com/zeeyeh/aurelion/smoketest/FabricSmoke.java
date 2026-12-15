package com.zeeyeh.aurelion.smoketest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricSmoke implements PreLaunchEntrypoint, ModInitializer, DedicatedServerModInitializer {
    @Override
    public void onPreLaunch() {
        System.out.println("[AurelionSmoke] preLaunch OK");
    }

    @Override
    public void onInitialize() {
        if (!FabricLoader.getInstance().isModLoaded("minecraft")) {
            throw new IllegalStateException("Missing minecraft builtin mod");
        }
        System.out.println("[AurelionSmoke] main OK");
    }

    @Override
    public void onInitializeServer() {
        System.out.println("[AurelionSmoke] server OK");
    }
}
