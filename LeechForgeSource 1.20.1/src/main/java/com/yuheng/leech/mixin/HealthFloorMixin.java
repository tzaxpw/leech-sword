package com.yuheng.leech.mixin;

import com.yuheng.leech.handler.LeechInventoryHealthHandler;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(AttributeInstance.class)
abstract class HealthFloorMixin {
    // After all multipliers (even a zero factor), before the attribute's own cap.
    @ModifyArg(method = "calculateValue", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/attributes/Attribute;sanitizeValue(D)D"), index = 0)
    private double leech$floorMaxHealth(double value) {
        return LeechInventoryHealthHandler.applyFloor((AttributeInstance) (Object) this, value);
    }
}
