package com.yuheng.leech.storage;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

// Server only. The wire type and the entire client menu are vanilla 9x6.
public final class LeechStorageMenu extends ChestMenu {
    public static final String TITLE = "container.leech.storage.cycle";
    public static final int NEXT = 64, RECEIVED = 80, PAGE_PROPERTY = 0x4C30;
    private final LeechPersistentInventory storage;
    private int page;
    private boolean awaitingReceipt;

    private LeechStorageMenu(int id, Inventory inventory, LeechPersistentInventory storage, int page) {
        super(MenuType.GENERIC_9x6, id, inventory, storage, 6);
        this.storage = storage;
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
    public boolean clickMenuButton(Player actor, int button) {
        // Vanilla checks the menu ID. The button also identifies the source page.
        if (!(actor instanceof ServerPlayer player) || player.containerMenu != this) return false;
        if (awaitingReceipt) {
            if (button != RECEIVED + page) return false;
            awaitingReceipt = false;
            return true;
        }
        if (button != NEXT + page) return false;
        if (player.isAlive() && !player.isSpectator() && getCarried().isEmpty()
                && LeechSwordItem.isLeechSwordMainHand(player)) {
            page = (page + 1) % LeechRules.STORAGE_PAGES;
            storage.showPage(page);
            awaitingReceipt = true;
        }
        // The page number follows the full snapshot on the same ordered connection.
        // Even a refused turn gets a reply so input cannot remain locked.
        sendAllDataToRemote();
        player.connection.send(new ClientboundContainerSetDataPacket(containerId, PAGE_PROPERTY, page));
        return true;
    }

    @Override
    public void clicked(int slot, int button, ClickType action, Player player) {
        // Never interpret delayed clicks from the previous view on the new page.
        if (awaitingReceipt) {
            sendAllDataToRemote();
            return;
        }
        super.clicked(slot, button, action, player);
    }
}
