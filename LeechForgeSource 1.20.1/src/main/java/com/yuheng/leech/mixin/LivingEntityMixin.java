package com.yuheng.leech.mixin;

import com.yuheng.leech.handler.LeechReviveHandler;
import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    // Scale the original hit once, before armor and absorption. No second damage event.
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float leech$reduceHit(float amount) {
        if (amount > 0 && (Object) this instanceof ServerPlayer player
                && player.isUsingItem() && LeechSwordItem.isLeechSwordActiveItem(player)) {
            return amount * LeechRules.DAMAGE_TAKEN;
        }
        return amount;
    }

    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void leech$tryRevive(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;

        if (entity instanceof ServerPlayer player && LeechReviveHandler.tryRevive(player)) {
            // Returning true prevents death without consuming an item or running
            // vanilla totem status effects. Injecting before the vanilla source
            // exclusions also permits /kill, void, and other bypass damage.
            cir.setReturnValue(true);
        }
    }
}
