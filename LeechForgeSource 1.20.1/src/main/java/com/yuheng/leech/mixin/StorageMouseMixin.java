package com.yuheng.leech.mixin;

import com.yuheng.leech.client.StoragePaging;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class StorageMouseMixin {
    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void leech$storageMouse(long window, int button, int action, int mods, CallbackInfo ci) {
        if (StoragePaging.mouse(window, button, action)) ci.cancel();
    }
}
