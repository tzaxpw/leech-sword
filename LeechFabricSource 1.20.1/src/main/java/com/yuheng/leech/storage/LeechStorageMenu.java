package com.yuheng.leech.storage;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.network.packet.s2c.play.ScreenHandlerPropertyUpdateS2CPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

// Server only. The wire type and the entire client menu are vanilla 9x6.
public final class LeechStorageMenu extends GenericContainerScreenHandler {
    public static final String TITLE = "container.leech.storage.cycle";
    public static final int NEXT = 64, RECEIVED = 80, PAGE_PROPERTY = 0x4C30;
    private final LeechPersistentInventory storage;
    private int page;
    private boolean awaitingReceipt;

    private LeechStorageMenu(int id, PlayerInventory inventory, LeechPersistentInventory storage, int page) {
        super(ScreenHandlerType.GENERIC_9X6, id, inventory, storage, 6);
        this.storage = storage;
        this.page = page;
    }

    public static void openFirst(ServerPlayerEntity player) {
        if (player.currentScreenHandler == player.playerScreenHandler) open(player, 0);
    }

    private static boolean open(ServerPlayerEntity player, int page) {
        if (!player.isAlive() || player.isSpectator() || !LeechSwordItem.isLeechSwordMainHand(player)
                || !player.currentScreenHandler.getCursorStack().isEmpty()) return false;

        var state = LeechStorageState.get(player.getServer());
        var storage = new LeechPersistentInventory(state.getInventory(player.getUuid()), state, page);
        return player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (id, inventory, owner) -> new LeechStorageMenu(id, inventory, storage, page),
                Text.translatable(TITLE, page + 1, LeechRules.STORAGE_PAGES))).isPresent();
    }

    @Override
    public boolean onButtonClick(PlayerEntity actor, int button) {
        // Vanilla checks the menu ID. The button also identifies the source page.
        if (!(actor instanceof ServerPlayerEntity player) || player.currentScreenHandler != this) return false;
        if (awaitingReceipt) {
            if (button != RECEIVED + page) return false;
            awaitingReceipt = false;
            return true;
        }
        if (button != NEXT + page) return false;
        if (player.isAlive() && !player.isSpectator() && getCursorStack().isEmpty()
                && LeechSwordItem.isLeechSwordMainHand(player)) {
            page = (page + 1) % LeechRules.STORAGE_PAGES;
            storage.showPage(page);
            awaitingReceipt = true;
        }
        // The page number follows the full snapshot on the same ordered connection.
        // Even a refused turn gets a reply so input cannot remain locked.
        syncState();
        player.networkHandler.sendPacket(new ScreenHandlerPropertyUpdateS2CPacket(syncId, PAGE_PROPERTY, page));
        return true;
    }

    @Override
    public void onSlotClick(int slot, int button, SlotActionType action, PlayerEntity player) {
        // Never interpret delayed clicks from the previous view on the new page.
        if (awaitingReceipt) {
            syncState();
            return;
        }
        super.onSlotClick(slot, button, action, player);
    }
}
