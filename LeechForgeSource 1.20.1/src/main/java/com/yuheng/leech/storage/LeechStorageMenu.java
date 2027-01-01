package com.yuheng.leech.storage;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

// Server only. The wire type and the entire client menu are vanilla 9x6.
public final class LeechStorageMenu extends ChestMenu {
    public static final String TITLE = "container.leech.storage.page";
    private final int page;

    private LeechStorageMenu(int id, Inventory inventory, LeechPersistentInventory storage, int page) {
        super(MenuType.GENERIC_9x6, id, inventory, storage, 6);
        this.page = page;
    }

    public static void openFirst(ServerPlayer player) {
        if (player.containerMenu == player.inventoryMenu) open(player, 0);
    }

    private static boolean open(ServerPlayer player, int page) {
        if (!player.isAlive() || player.isSpectator() || !LeechSwordItem.isLeechSwordMainHand(player)
                || !player.containerMenu.getCarried().isEmpty()) return false;

        var state = LeechStorageState.get(player.getServer());
        var storage = new LeechPersistentInventory(state.getInventory(player.getUUID()), state, page);
        return player.openMenu(new SimpleMenuProvider(
                (id, inventory, owner) -> new LeechStorageMenu(id, inventory, storage, page),
                Component.translatable(TITLE, page + 1, LeechRules.STORAGE_PAGES))).isPresent();
    }

    @Override
    public boolean clickMenuButton(Player actor, int target) {
        // Vanilla validates the sync ID before dispatch. Never repoint slots on a live menu.
        if (!(actor instanceof ServerPlayer player) || player.containerMenu != this
                || target < 0 || target >= LeechRules.STORAGE_PAGES || Math.abs(target - page) != 1) return false;
        return open(player, target);
    }
}
