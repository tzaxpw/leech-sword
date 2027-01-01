package com.yuheng.leech.storage;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

// Server only. The wire type and the entire client menu are vanilla 9x6.
public final class LeechStorageMenu extends GenericContainerScreenHandler {
    public static final String TITLE = "container.leech.storage.page";
    private final int page;

    private LeechStorageMenu(int id, PlayerInventory inventory, LeechPersistentInventory storage, int page) {
        super(ScreenHandlerType.GENERIC_9X6, id, inventory, storage, 6);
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
    public boolean onButtonClick(PlayerEntity actor, int target) {
        // Vanilla validates the sync ID before dispatch. Never repoint slots on a live menu.
        if (!(actor instanceof ServerPlayerEntity player) || player.currentScreenHandler != this
                || target < 0 || target >= LeechRules.STORAGE_PAGES || Math.abs(target - page) != 1) return false;
        return open(player, target);
    }
}
