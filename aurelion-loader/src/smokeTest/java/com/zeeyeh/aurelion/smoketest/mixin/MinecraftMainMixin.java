package com.zeeyeh.aurelion.smoketest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.server.Main", remap = false)
public abstract class MinecraftMainMixin {
    @Inject(method = "main(Ljoptsimple/OptionSet;)V", at = @At("HEAD"), require = 1, remap = false)
    private static void aurelion$smoke(final CallbackInfo ci) {
        System.out.println("[AurelionSmoke] Minecraft Main Mixin OK");
    }
}
