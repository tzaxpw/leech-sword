package com.yuheng.leech.storage;

import com.mojang.serialization.Dynamic;
import com.yuheng.leech.core.LeechRules;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.datafixer.Schemas;
import net.minecraft.datafixer.TypeReferences;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;

public class LeechStorageState extends PersistentState {
    private static final String SAVE_ID = "leech_storage";
    private static final String DATA_VERSION = "DataVersion";
    // Saves written by the 1.20.1 mod carry no version of their own.
    private static final int DATA_VERSION_1_20_1 = 3465;

    // The null DataFixTypes requires fabric-object-builder-api-v1, which returns the
    // saved NBT unchanged. Without it, vanilla logs an error and starts with empty data.
    private static final Type<LeechStorageState> TYPE =
            new Type<>(LeechStorageState::new, LeechStorageState::fromNbt, null);

    private final Map<UUID, DefaultedList<ItemStack>> inventories = new HashMap<>();
    private final Map<UUID, Integer> reviveCooldownTicks = new HashMap<>();

    public static LeechStorageState get(MinecraftServer server) {
        PersistentStateManager manager = server.getOverworld().getPersistentStateManager();
        return manager.getOrCreate(TYPE, SAVE_ID);
    }

    public static LeechStorageState fromNbt(NbtCompound nbt) {
        LeechStorageState state = new LeechStorageState();
        int savedVersion = nbt.contains(DATA_VERSION, NbtElement.NUMBER_TYPE)
                ? nbt.getInt(DATA_VERSION) : DATA_VERSION_1_20_1;
        NbtCompound players = nbt.getCompound("Players");

        for (String uuidString : players.getKeys()) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                DefaultedList<ItemStack> inventory = DefaultedList.ofSize(LeechRules.STORAGE_SIZE, ItemStack.EMPTY);
                NbtCompound stored = players.getCompound(uuidString);
                upgradeItems(stored, savedVersion);
                Inventories.readNbt(stored, inventory);
                state.inventories.put(uuid, inventory);
            } catch (IllegalArgumentException ignored) {
                // Ignore corrupted or old entries instead of preventing the world from loading.
            }
        }

        NbtCompound cooldowns = nbt.getCompound("ReviveCooldowns");
        for (String uuidString : cooldowns.getKeys()) {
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

    // Vanilla does not know this file's layout, so renamed items would silently vanish:
    // 1.20.3 turned minecraft:grass into minecraft:short_grass. Run the vanilla item fixers.
    private static void upgradeItems(NbtCompound stored, int savedVersion) {
        int currentVersion = currentDataVersion();
        if (savedVersion >= currentVersion) {
            return;
        }
        NbtList items = stored.getList("Items", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < items.size(); i++) {
            Dynamic<NbtElement> item = new Dynamic<>(NbtOps.INSTANCE, items.getCompound(i));
            items.set(i, Schemas.getFixer()
                    .update(TypeReferences.ITEM_STACK, item, savedVersion, currentVersion).getValue());
        }
    }

    private static int currentDataVersion() {
        return SharedConstants.getGameVersion().getSaveVersion().getId();
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtCompound players = new NbtCompound();

        inventories.forEach((uuid, stacks) ->
                players.put(uuid.toString(), Inventories.writeNbt(new NbtCompound(), stacks)));
        nbt.put("Players", players);

        NbtCompound cooldowns = new NbtCompound();
        reviveCooldownTicks.forEach((uuid, ticks) -> cooldowns.putInt(uuid.toString(), ticks));
        nbt.put("ReviveCooldowns", cooldowns);
        nbt.putInt(DATA_VERSION, currentDataVersion());

        return nbt;
    }

    public DefaultedList<ItemStack> getInventory(UUID playerUuid) {
        return this.inventories.computeIfAbsent(playerUuid, uuid -> DefaultedList.ofSize(LeechRules.STORAGE_SIZE, ItemStack.EMPTY));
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
        this.markDirty();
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
