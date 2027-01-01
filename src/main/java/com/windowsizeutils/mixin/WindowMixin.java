package com.windowsizeutils.mixin;

import com.mojang.blaze3d.platform.Window;
import com.windowsizeutils.WindowSizeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class WindowMixin {
    @Inject(method = "setMode", at = @At("TAIL"))
    private void windowsizeutils$onSetMode(CallbackInfo ci) {
        WindowSizeManager.onWindowModeChanged((Window) (Object) this);
    }
}
