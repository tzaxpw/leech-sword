package com.yuheng.leech.mixin;

import com.yuheng.leech.client.StoragePaging;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
abstract class StorageSlotsMixin {
    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    private void leech$storageSlots(int id, int slot, int button, ClickType action, Player player, CallbackInfo ci) {
        if (StoragePaging.waiting(id)) ci.cancel();
    }
}
