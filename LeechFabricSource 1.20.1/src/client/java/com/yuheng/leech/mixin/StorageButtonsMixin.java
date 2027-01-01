package com.yuheng.leech.mixin;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.storage.LeechStorageMenu;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
abstract class StorageButtonsMixin extends Screen {
    @Shadow protected int x;
    @Shadow protected int y;

    protected StorageButtonsMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void leech$addStorageButtons(CallbackInfo ci) {
        if (!((Object) this instanceof GenericContainerScreen screen)) return;
        var menu = screen.getScreenHandler();
        if (menu.getRows() != 6) return;
        int left = x, top = y;
        if (!(getTitle().getContent() instanceof TranslatableTextContent title)
                || !LeechStorageMenu.TITLE.equals(title.getKey()) || title.getArgs().length != 2) return;
        // Network translation arguments may arrive as strings.
        String value = String.valueOf(title.getArgs()[0]);
        if (value.length() != 1) return;
        int page = value.charAt(0) - '1';
        if (page < 0 || page >= LeechRules.STORAGE_PAGES) return;
        for (int direction : new int[]{-1, 1}) {
            int target = page + direction;
            var button = ButtonWidget.builder(Text.literal(direction < 0 ? "<" : ">"), ignored -> {
                var mc = MinecraftClient.getInstance();
                if (mc.currentScreen != screen || mc.player == null || mc.interactionManager == null
                        || mc.player.currentScreenHandler != menu || !menu.getCursorStack().isEmpty()
                        || !LeechSwordItem.isLeechSwordMainHand(mc.player)
                        || target < 0 || target >= LeechRules.STORAGE_PAGES) return;
                mc.interactionManager.clickButton(menu.syncId, target);
            }).dimensions(left + (direction < 0 ? 104 : 124), top + 3, 18, 13)
                    .tooltip(Tooltip.of(Text.translatable(direction < 0
                            ? "container.leech.previous" : "container.leech.next"))).build();
            button.active = target >= 0 && target < LeechRules.STORAGE_PAGES;
            addDrawableChild(button);
        }
    }
}
