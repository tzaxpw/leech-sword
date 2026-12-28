package com.yuheng.leech.mixin;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerEntityAirMovementMixin {
    @Inject(method = "getFlyingSpeed", at = @At("HEAD"), cancellable = true, require = 1)
    private void leech$useSwordSpeedForAirJump(CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;
        if (!player.level().isClientSide) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (player != client.player || client.screen != null
                || player.onGround() || player.isPassenger()
                || player.getAbilities().flying || player.isFallFlying()
                || player.isInWater() || player.isInLava()
                || !client.options.keyJump.isDown()
                || !LeechSwordItem.isLeechSwordInEitherHand(player)) {
            return;
        }

        cir.setReturnValue(LeechRules.airAcceleration(player.getSpeed()));
    }
}
