package com.yuheng.leech.handler;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class LeechPlayer {
    private LeechPlayer() {
    }

    public static boolean hasLeechSword(Player player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).getItem() instanceof LeechSwordItem) {
                return true;
            }
        }
        return false;
    }

    public static void applyAirJump(Player player) {
        Vec3 velocity = player.getDeltaMovement();
        player.setDeltaMovement(velocity.x, LeechRules.UPWARD_SPEED, velocity.z);
        player.fallDistance = 0;
    }
}
