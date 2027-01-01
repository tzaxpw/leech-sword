package com.yuheng.leech.mixin;

import com.yuheng.leech.client.StoragePaging;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
abstract class StoragePageMixin {
    @Inject(method = "setData", at = @At("HEAD"), cancellable = true)
    private void leech$storagePage(int property, int page, CallbackInfo ci) {
        if (StoragePaging.receive((AbstractContainerMenu) (Object) this, property, page)) ci.cancel();
    }
}
