package com.yuheng.leech.mixin;

import com.yuheng.leech.client.StoragePaging;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
abstract class StorageSlotsMixin {
    @Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    private void leech$storageSlots(int id, int slot, int button, SlotActionType action, PlayerEntity player, CallbackInfo ci) {
        if (StoragePaging.waiting(id)) ci.cancel();
    }
}
