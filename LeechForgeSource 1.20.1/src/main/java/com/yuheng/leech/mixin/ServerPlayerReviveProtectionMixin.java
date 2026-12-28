package com.yuheng.leech.mixin;

import com.yuheng.leech.handler.LeechReviveHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerReviveProtectionMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void leech$blockDamageDuringReviveProtection(DamageSource source, float amount,
                                                         CallbackInfoReturnable<Boolean> cir) {
        if (LeechReviveHandler.isProtected((ServerPlayer) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
