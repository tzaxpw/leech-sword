package com.yuheng.leech.mixin;

import com.yuheng.leech.handler.LeechInventoryHealthHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerHealthLoadMixin {
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void leech$restoreSavedHealth(CompoundTag nbt, CallbackInfo ci) {
        LeechInventoryHealthHandler.onPlayerDataLoaded((ServerPlayer) (Object) this, nbt);
    }
}
