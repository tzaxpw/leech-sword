package com.yuheng.leech.client;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.mixin.StorageTitleAccessor;
import com.yuheng.leech.storage.LeechStorageMenu;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.lwjgl.glfw.GLFW;

public final class StoragePaging {
    private static WeakReference<ContainerScreen> pending = new WeakReference<>(null);
    private static int queued;

    private StoragePaging() {}

    public static boolean keyboard(long window, int key, int scan, int action) {
        return LeechClient.STORAGE != null && LeechClient.STORAGE.matches(key, scan)
                && handle(window, action);
    }

    public static boolean mouse(long window, int button, int action) {
        return LeechClient.STORAGE != null && LeechClient.STORAGE.matchesMouse(button)
                && handle(window, action);
    }

    private static boolean handle(long window, int action) {
        var mc = Minecraft.getInstance();
        if (window != mc.getWindow().getWindow() || !(mc.screen instanceof ContainerScreen screen)
                || mc.player == null || mc.player.containerMenu != screen.getMenu()
                || screen.getMenu().getRowCount() != 6
                || !(screen.getTitle().getContents() instanceof TranslatableContents title)
                || !LeechStorageMenu.TITLE.equals(title.getKey()) || title.getArgs().length != 2) return false;

        // Consume release and repeat too, but only physical presses request a page.
        LeechClient.STORAGE.setDown(false);
        while (LeechClient.STORAGE.consumeClick()) { /* discard buffered opening clicks */ }
        if (action != GLFW.GLFW_PRESS || !canTurn(mc)) return true;
        if (pending.get() == screen) {
            queued = Math.min(queued + 1, 32);
        } else {
            queued = 0;
            String value = String.valueOf(title.getArgs()[0]);
            if (value.length() == 1) request(screen, value.charAt(0) - '1');
        }
        return true;
    }

    private static boolean canTurn(Minecraft mc) {
        return mc.player != null && mc.gameMode != null && mc.player.isAlive()
                && !mc.player.isSpectator() && LeechSwordItem.isLeechSwordMainHand(mc.player)
                && mc.player.containerMenu.getCarried().isEmpty();
    }

    private static void request(ContainerScreen screen, int page) {
        if (page < 0 || page >= LeechRules.STORAGE_PAGES) return;
        pending = new WeakReference<>(screen);
        Minecraft.getInstance().gameMode.handleInventoryButtonClick(
                screen.getMenu().containerId, LeechStorageMenu.NEXT + page);
    }

    public static boolean waiting(int id) {
        var screen = pending.get();
        return screen != null && Minecraft.getInstance().screen == screen
                && screen.getMenu().containerId == id;
    }

    public static boolean receive(AbstractContainerMenu menu, int property, int page) {
        if (property != LeechStorageMenu.PAGE_PROPERTY) return false;
        var screen = pending.get();
        if (screen == null || screen.getMenu() != menu) {
            // A late response must never reach vanilla's empty chest property list.
            return menu instanceof net.minecraft.world.inventory.ChestMenu chest && chest.getRowCount() == 6;
        }
        pending.clear();
        var mc = Minecraft.getInstance();
        if (page < 0 || page >= LeechRules.STORAGE_PAGES || mc.gameMode == null
                || mc.player == null || mc.player.containerMenu != menu) return true;
        ((StorageTitleAccessor) screen).leech$setTitle(Component.translatable(
                LeechStorageMenu.TITLE, page + 1, LeechRules.STORAGE_PAGES));
        mc.gameMode.handleInventoryButtonClick(menu.containerId, LeechStorageMenu.RECEIVED + page);
        if (queued > 0 && mc.screen == screen && canTurn(mc)) {
            queued--;
            request(screen, page);
        }
        return true;
    }
}
