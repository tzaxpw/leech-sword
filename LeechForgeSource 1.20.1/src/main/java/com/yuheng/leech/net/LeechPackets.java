package com.yuheng.leech.net;

import com.yuheng.leech.LeechMod;
import com.yuheng.leech.handler.LeechPlayer;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.storage.LeechPersistentInventory;
import com.yuheng.leech.storage.LeechStorageState;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class LeechPackets {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            LeechMod.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public enum Request { AIR_JUMP, SUMMON_SWORD, OPEN_STORAGE }
    private enum Reply { JUMP_APPLIED }
    private static Runnable confirmJump = () -> {};

    private LeechPackets() {}

    public static void register() {
        CHANNEL.messageBuilder(Request.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((request, buf) -> buf.writeEnum(request))
                .decoder(buf -> buf.readEnum(Request.class))
                .consumerMainThread((request, ctx) -> handle(ctx.get().getSender(), request))
                .add();
        CHANNEL.messageBuilder(Reply.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((reply, buf) -> {})
                .decoder(buf -> Reply.JUMP_APPLIED)
                .consumerMainThread((reply, ctx) -> confirmJump.run())
                .add();
    }

    public static void onJumpConfirmed(Runnable handler) {
        confirmJump = handler;
    }

    public static void send(Request request) {
        CHANNEL.sendToServer(request);
    }

    // Only normal inventory slots participate. Keep the original off-hand duplicate guard.
    private static void moveSwordToFirstSlot(ServerPlayer player) {
        var inventory = player.getInventory();
        var slots = inventory.items;
        for (int slot = 0; slot < slots.size(); slot++) {
            if (!(slots.get(slot).getItem() instanceof LeechSwordItem)) continue;
            if (slot == 0) return;

            java.util.Collections.swap(slots, 0, slot);
            inventory.setChanged();
            player.containerMenu.broadcastChanges();
            return;
        }
    }

    private static void handle(ServerPlayer player, Request request) {
        if (player == null) return;
        switch (request) {
            case AIR_JUMP -> {
                if (player.onGround() || !LeechSwordItem.isLeechSwordInEitherHand(player)) return;
                LeechPlayer.applyAirJump(player);
                // A full velocity packet would overwrite the client's current X/Z.
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), Reply.JUMP_APPLIED);
            }
            case SUMMON_SWORD -> {
                if (LeechPlayer.hasLeechSword(player)) {
                    moveSwordToFirstSlot(player);
                    return;
                }
                var stack = LeechSwordItem.createDefaultStack();
                if (!player.getInventory().add(stack)) player.drop(stack, false);
            }
            case OPEN_STORAGE -> {
                if (!LeechSwordItem.isLeechSwordMainHand(player)) return;
                var state = LeechStorageState.get(player.getServer());
                var storage = new LeechPersistentInventory(state.getInventory(player.getUUID()), state);
                player.openMenu(new SimpleMenuProvider(
                        (id, inventory, owner) -> ChestMenu.sixRows(id, inventory, storage),
                        Component.translatable("container.leech.storage")));
            }
        }
    }
}
