package com.yuheng.leech.handler;

import com.yuheng.leech.LeechMod;
import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.mixin.LivingEntityAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;

public final class LeechCombat {
    public static final ResourceKey<DamageType> LEECH_TRUE = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            LeechMod.id("leech_true")
    );

    private LeechCombat() {
    }

    private static DamageSource trueDamage(Player player) {
        return new DamageSource(
                player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(LEECH_TRUE),
                player,
                player
        );
    }

    public static void onHit(Player player, LivingEntity target) {
        // Slowness II, 120 ticks. Amplifier 1 means level II.
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LeechRules.SLOW_TICKS, LeechRules.SLOW_AMPLIFIER));

        if (target.isAlive()
                && !(target instanceof ServerPlayer defender && LeechReviveHandler.isProtected(defender))) {
            LeechInventoryHealthHandler.updatePlayer(player);
            float extraTrueDamage = LeechRules.trueDamage(
                    player.getAttributeValue(Attributes.MAX_HEALTH), target.getMaxHealth());
            LivingEntityAccessor accessor = (LivingEntityAccessor) target;
            int normalHitIFrames = target.invulnerableTime;
            float normalHitLastDamage = accessor.leech$getLastDamageTaken();

            // Temporarily clear the just-applied normal hit i-frames so the extra true damage is not eaten.
            target.invulnerableTime = 0;
            target.hurtTime = 0;

            target.hurt(trueDamage(player), extraTrueDamage);

            // Restore an invulnerability window after the extra hit.
            // Without restoring lastHurt, fast clicks can leak damage through vanilla's
            // "larger damage during i-frames" rule, making click speed equal DPS.
            target.invulnerableTime = Math.max(target.invulnerableTime, Math.max(normalHitIFrames, LeechRules.HIT_WINDOW));
            accessor.leech$setLastDamageTaken(
                    Math.max(accessor.leech$getLastDamageTaken(), normalHitLastDamage + extraTrueDamage)
            );
        }
    }
}
