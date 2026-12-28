package com.yuheng.leech.storage;

import com.yuheng.leech.core.LeechRules;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.NonNullList;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

public class LeechStorageState extends SavedData {
    private static final String SAVE_ID = "leech_storage";

    private final Map<UUID, NonNullList<ItemStack>> inventories = new HashMap<>();
    private final Map<UUID, Integer> reviveCooldownTicks = new HashMap<>();

    public static LeechStorageState get(MinecraftServer server) {
        DimensionDataStorage manager = server.overworld().getDataStorage();
        return manager.computeIfAbsent(LeechStorageState::fromNbt, LeechStorageState::new, SAVE_ID);
    }

    public static LeechStorageState fromNbt(CompoundTag nbt) {
        LeechStorageState state = new LeechStorageState();
        CompoundTag players = nbt.getCompound("Players");

        for (String uuidString : players.getAllKeys()) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                NonNullList<ItemStack> inventory = NonNullList.withSize(LeechRules.STORAGE_SIZE, ItemStack.EMPTY);
                ContainerHelper.loadAllItems(players.getCompound(uuidString), inventory);
                state.inventories.put(uuid, inventory);
            } catch (IllegalArgumentException ignored) {
                // Ignore corrupted or old entries instead of preventing the world from loading.
            }
        }

        CompoundTag cooldowns = nbt.getCompound("ReviveCooldowns");
        for (String uuidString : cooldowns.getAllKeys()) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                int remainingTicks = Math.min(cooldowns.getInt(uuidString),
                        LeechRules.COOLDOWN);
                if (remainingTicks > 0) {
                    state.reviveCooldownTicks.put(uuid, remainingTicks);
                }
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed UUID keys instead of preventing the world from loading.
            }
        }

        return state;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        CompoundTag players = new CompoundTag();

        inventories.forEach((uuid, stacks) ->
                players.put(uuid.toString(), ContainerHelper.saveAllItems(new CompoundTag(), stacks)));
        nbt.put("Players", players);

        CompoundTag cooldowns = new CompoundTag();
        reviveCooldownTicks.forEach((uuid, ticks) -> cooldowns.putInt(uuid.toString(), ticks));
        nbt.put("ReviveCooldowns", cooldowns);

        return nbt;
    }

    public NonNullList<ItemStack> getInventory(UUID playerUuid) {
        return this.inventories.computeIfAbsent(playerUuid, uuid -> NonNullList.withSize(LeechRules.STORAGE_SIZE, ItemStack.EMPTY));
    }

    public int getReviveCooldownTicks(UUID playerUuid) {
        return this.reviveCooldownTicks.getOrDefault(playerUuid, 0);
    }

    public void setReviveCooldownTicks(UUID playerUuid, int ticks) {
        if (ticks > 0) {
            this.reviveCooldownTicks.put(playerUuid, ticks);
        } else {
            this.reviveCooldownTicks.remove(playerUuid);
        }
        this.setDirty();
    }

    public int tickReviveCooldown(UUID playerUuid) {
        int remainingTicks = this.getReviveCooldownTicks(playerUuid);
        if (remainingTicks <= 0) {
            return 0;
        }

        int updatedTicks = remainingTicks - 1;
        setReviveCooldownTicks(playerUuid, updatedTicks);
        return updatedTicks;
    }
}
