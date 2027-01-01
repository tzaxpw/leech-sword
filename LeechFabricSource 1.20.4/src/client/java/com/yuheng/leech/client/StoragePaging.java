package com.yuheng.leech.client;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.mixin.StorageTitleAccessor;
import com.yuheng.leech.storage.LeechStorageMenu;
import java.lang.ref.WeakReference;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.lwjgl.glfw.GLFW;

public final class StoragePaging {
    private static WeakReference<GenericContainerScreen> pending = new WeakReference<>(null);
    private static int queued;

    private StoragePaging() {}

    public static boolean keyboard(long window, int key, int scan, int action) {
        return LeechClient.openStorageKey != null && LeechClient.openStorageKey.matchesKey(key, scan)
                && handle(window, action);
    }

    public static boolean mouse(long window, int button, int action) {
        return LeechClient.openStorageKey != null && LeechClient.openStorageKey.matchesMouse(button)
                && handle(window, action);
    }

    private static boolean handle(long window, int action) {
        var mc = MinecraftClient.getInstance();
        if (window != mc.getWindow().getHandle() || !(mc.currentScreen instanceof GenericContainerScreen screen)
                || mc.player == null || mc.player.currentScreenHandler != screen.getScreenHandler()
                || screen.getScreenHandler().getRows() != 6
                || !(screen.getTitle().getContent() instanceof TranslatableTextContent title)
                || !LeechStorageMenu.TITLE.equals(title.getKey()) || title.getArgs().length != 2) return false;

        // Consume release and repeat too, but only physical presses request a page.
        LeechClient.openStorageKey.setPressed(false);
        while (LeechClient.openStorageKey.wasPressed()) { /* discard buffered opening clicks */ }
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

    private static boolean canTurn(MinecraftClient mc) {
        return mc.player != null && mc.interactionManager != null && mc.player.isAlive()
                && !mc.player.isSpectator() && LeechSwordItem.isLeechSwordMainHand(mc.player)
                && mc.player.currentScreenHandler.getCursorStack().isEmpty();
    }

    private static void request(GenericContainerScreen screen, int page) {
        if (page < 0 || page >= LeechRules.STORAGE_PAGES) return;
        pending = new WeakReference<>(screen);
        MinecraftClient.getInstance().interactionManager.clickButton(
                screen.getScreenHandler().syncId, LeechStorageMenu.NEXT + page);
    }

    public static boolean waiting(int id) {
        var screen = pending.get();
        return screen != null && MinecraftClient.getInstance().currentScreen == screen
                && screen.getScreenHandler().syncId == id;
    }

    public static boolean receive(ScreenHandler menu, int property, int page) {
        if (property != LeechStorageMenu.PAGE_PROPERTY) return false;
        var screen = pending.get();
        if (screen == null || screen.getScreenHandler() != menu) {
            // A late response must never reach vanilla's empty chest property list.
            return menu instanceof net.minecraft.screen.GenericContainerScreenHandler chest && chest.getRows() == 6;
        }
        pending.clear();
        var mc = MinecraftClient.getInstance();
        if (page < 0 || page >= LeechRules.STORAGE_PAGES || mc.interactionManager == null
                || mc.player == null || mc.player.currentScreenHandler != menu) return true;
        ((StorageTitleAccessor) screen).leech$setTitle(Text.translatable(
                LeechStorageMenu.TITLE, page + 1, LeechRules.STORAGE_PAGES));
        mc.interactionManager.clickButton(menu.syncId, LeechStorageMenu.RECEIVED + page);
        if (queued > 0 && mc.currentScreen == screen && canTurn(mc)) {
            queued--;
            request(screen, page);
        }
        return true;
    }
}
