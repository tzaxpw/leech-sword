package com.yuheng.leech.mixin;

import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
abstract class ClientPlayerEntityMovementMixin {
    // Only the slowdown and sprint-start checks ignore the sword; the BLOCK pose stays active.
    @Redirect(method = {"aiStep", "canStartSprinting"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z", ordinal = 0),
            require = 2, allow = 2)
    private boolean leech$ignoreSwordUseForMovement(LocalPlayer player) {
        return player.isUsingItem() && !LeechSwordItem.isLeechSwordActiveItem(player);
    }
}
