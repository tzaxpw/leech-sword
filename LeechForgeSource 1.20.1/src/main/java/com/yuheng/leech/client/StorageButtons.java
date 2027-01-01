package com.yuheng.leech.client;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.storage.LeechStorageMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.client.event.ScreenEvent;

final class StorageButtons {
    static void init(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof ContainerScreen screen) || screen.getMenu().getRowCount() != 6) return;
        var menu = screen.getMenu();
        int left = screen.getGuiLeft(), top = screen.getGuiTop();
        if (!(screen.getTitle().getContents() instanceof TranslatableContents title)
                || !LeechStorageMenu.TITLE.equals(title.getKey()) || title.getArgs().length != 2) return;
        // Network translation arguments may arrive as strings.
        String value = String.valueOf(title.getArgs()[0]);
        if (value.length() != 1) return;
        int page = value.charAt(0) - '1';
        if (page < 0 || page >= LeechRules.STORAGE_PAGES) return;
        for (int direction : new int[]{-1, 1}) {
            int target = page + direction;
            var button = Button.builder(Component.literal(direction < 0 ? "<" : ">"), ignored -> {
                var mc = Minecraft.getInstance();
                if (mc.screen != screen || mc.player == null || mc.gameMode == null
                        || mc.player.containerMenu != menu || !menu.getCarried().isEmpty()
                        || !LeechSwordItem.isLeechSwordMainHand(mc.player)
                        || target < 0 || target >= LeechRules.STORAGE_PAGES) return;
                mc.gameMode.handleInventoryButtonClick(menu.containerId, target);
            }).bounds(left + (direction < 0 ? 104 : 124), top + 3, 18, 13)
                    .tooltip(Tooltip.create(Component.translatable(direction < 0
                            ? "container.leech.previous" : "container.leech.next"))).build();
            button.active = target >= 0 && target < LeechRules.STORAGE_PAGES;
            event.addListener(button);
        }
    }
}
