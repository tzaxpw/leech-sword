package com.yuheng.leech.mixin;

import com.yuheng.leech.client.StoragePaging;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class StorageKeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void leech$storageKeyboard(long window, int key, int scan, int action, int mods, CallbackInfo ci) {
        if (StoragePaging.keyboard(window, key, scan, action)) ci.cancel();
    }
}
