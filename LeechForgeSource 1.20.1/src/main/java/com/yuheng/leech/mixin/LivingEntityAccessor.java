package com.yuheng.leech.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lastHurt")
    float leech$getLastDamageTaken();

    @Accessor("lastHurt")
    void leech$setLastDamageTaken(float value);
}
