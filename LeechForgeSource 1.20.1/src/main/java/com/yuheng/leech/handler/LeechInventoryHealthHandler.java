package com.yuheng.leech.handler;

import com.yuheng.leech.core.LeechRules;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

public final class LeechInventoryHealthHandler {
    private static final UUID HEALTH_UUID = UUID.fromString("8f6c8c4a-0b7d-4e6b-9f11-9a6d2c4e1f77");

    // MULTIPLY_TOTAL composes with every native modifier, including temporary ones.
    private static final AttributeModifier DOUBLE_HEALTH = new AttributeModifier(
            HEALTH_UUID, "Leech inventory health", LeechRules.HEALTH_MULTIPLIER - 1,
            AttributeModifier.Operation.MULTIPLY_TOTAL);

    private LeechInventoryHealthHandler() {
    }

    public static void updatePlayer(Player player) {
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }

        sync(maxHealth, LeechPlayer.hasLeechSword(player));
        // Base-value changes can lower the cap even while a sword is present.
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    public static void onPlayerDataLoaded(ServerPlayer player, CompoundTag nbt) {
        // Vanilla loads Health before the inventory and may clamp it before the
        // temporary sword modifier can be applied. Recover only that saved HP.
        float capBefore = player.getMaxHealth();
        float savedHealth = nbt.getFloat("Health");
        boolean wasClamped = nbt.contains("Health", Tag.TAG_ANY_NUMERIC)
                && savedHealth > capBefore && player.getHealth() == capBefore;
        updatePlayer(player);
        if (wasClamped && player.getMaxHealth() > capBefore) {
            player.setHealth(savedHealth);
        }
    }

    static void sync(AttributeInstance health, boolean hasSword) {
        AttributeModifier current = health.getModifier(HEALTH_UUID);
        if (hasSword && current == DOUBLE_HEALTH) return;
        // Old saves can have an ADDITION modifier with the same UUID.
        if (current != null) health.removeModifier(HEALTH_UUID);
        if (hasSword) health.addTransientModifier(DOUBLE_HEALTH);
    }

    // Called only when vanilla recomputes a dirty attribute. The client receives
    // the modifier via vanilla sync, so check its ID and operation, not identity.
    public static double applyFloor(AttributeInstance attribute, double value) {
        if (value >= LeechRules.HEALTH_FLOOR || attribute.getAttribute() != Attributes.MAX_HEALTH) {
            return value;
        }
        AttributeModifier modifier = attribute.getModifier(HEALTH_UUID);
        return modifier != null && modifier.getOperation() == DOUBLE_HEALTH.getOperation()
                ? LeechRules.HEALTH_FLOOR : value;
    }
}
