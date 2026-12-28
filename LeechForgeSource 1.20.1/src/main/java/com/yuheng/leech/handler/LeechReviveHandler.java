package com.yuheng.leech.handler;

import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.storage.LeechStorageState;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import static com.yuheng.leech.core.LeechRules.*;

public final class LeechReviveHandler {
    private static final Map<ServerPlayer, Integer> PROTECTION_END_TICKS = new WeakHashMap<>();
    // Negative seconds denote protection; positive seconds denote cooldown.
    private static final Map<ServerPlayer, Integer> DISPLAY_SECONDS = new WeakHashMap<>();

    private LeechReviveHandler() {
    }

    public static boolean tryRevive(ServerPlayer player) {
        if (!LeechPlayer.hasLeechSword(player)) {
            return false;
        }

        MinecraftServer server = player.getServer();
        LeechStorageState state = LeechStorageState.get(server);
        if (state.getReviveCooldownTicks(player.getUUID()) > 0) {
            return false;
        }

        // Ensure the inventory health modifier exists before setHealth clamps the value.
        LeechInventoryHealthHandler.updatePlayer(player);
        // Restore full health, including the sword, equipment, and effect modifiers.
        player.setHealth(player.getMaxHealth());
        state.setReviveCooldownTicks(player.getUUID(), COOLDOWN);
        PROTECTION_END_TICKS.put(player, server.getTickCount() + PROTECTION);
        showRevivalNotice(player);
        updateActionBar(player, -secondsCeil(PROTECTION));
        return true;
    }

    public static boolean isProtected(ServerPlayer player) {
        return protectionTicks(player) > 0;
    }

    private static int protectionTicks(ServerPlayer player) {
        Integer endTick = PROTECTION_END_TICKS.get(player);
        if (endTick == null) {
            return 0;
        }
        int remainingTicks = endTick - player.getServer().getTickCount();
        if (remainingTicks <= 0) {
            PROTECTION_END_TICKS.remove(player);
            return 0;
        }
        return remainingTicks;
    }

    private static void showRevivalNotice(ServerPlayer player) {
        // Use the smaller vanilla subtitle below the crosshair, with no large title.
        // 2 ticks in + 30 ticks visible + 8 ticks out = 2 seconds at 20 TPS.
        player.connection.send(new ClientboundSetTitlesAnimationPacket(2, 30, 8));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal("REVIVED!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        player.playNotifySound(SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void tick(ServerPlayer player, LeechStorageState state) {
        int cooldown = state.tickReviveCooldown(player.getUUID());
        int protection = protectionTicks(player);
        int display = protection > 0 ? -secondsCeil(protection)
                : (cooldown > 0 && LeechSwordItem.isLeechSwordMainHand(player) ? secondsCeil(cooldown) : 0);
        updateActionBar(player, display);
    }

    private static void updateActionBar(ServerPlayer player, int seconds) {
        if (DISPLAY_SECONDS.getOrDefault(player, 0) == seconds) {
            return;
        }
        if (seconds == 0) {
            DISPLAY_SECONDS.remove(player);
            player.displayClientMessage(Component.empty(), true);
            return;
        }
        DISPLAY_SECONDS.put(player, seconds);
        Component message = seconds < 0
                ? Component.literal("Invulnerable: " + -seconds + "s").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                : Component.literal(String.format(Locale.ROOT, "Revive Cooldown: %02d:%02d", seconds / 60, seconds % 60));
        player.displayClientMessage(message, true);
    }
}
