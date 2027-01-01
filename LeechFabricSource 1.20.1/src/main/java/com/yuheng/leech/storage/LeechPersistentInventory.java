package com.yuheng.leech.storage;

import com.yuheng.leech.core.LeechRules;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.collection.DefaultedList;

public class LeechPersistentInventory implements Inventory {
    private final List<ItemStack> inventory;
    private List<ItemStack> stacks;
    private final LeechStorageState state;

    public LeechPersistentInventory(DefaultedList<ItemStack> stacks, LeechStorageState state, int page) {
        this.inventory = stacks;
        this.state = state;
        showPage(page);
    }

    void showPage(int page) {
        if (page < 0 || page >= LeechRules.STORAGE_PAGES) throw new IllegalArgumentException("Invalid storage page");
        int start = page * LeechRules.STORAGE_PAGE_SIZE;
        this.stacks = inventory.subList(start, start + LeechRules.STORAGE_PAGE_SIZE);
    }

    @Override
    public int size() {
        return this.stacks.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.stacks) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getStack(int slot) {
        return this.stacks.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack result = Inventories.splitStack(this.stacks, slot, amount);
        if (!result.isEmpty()) {
            this.markDirty();
        }
        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        ItemStack result = Inventories.removeStack(this.stacks, slot);
        if (!result.isEmpty()) {
            this.markDirty();
        }
        return result;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        this.stacks.set(slot, stack);
        if (stack.getCount() > this.getMaxCountPerStack()) {
            stack.setCount(this.getMaxCountPerStack());
        }
        this.markDirty();
    }

    @Override
    public void markDirty() {
        this.state.markDirty();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return true;
    }

    @Override
    public void clear() {
        Collections.fill(stacks, ItemStack.EMPTY);
        this.markDirty();
    }
}
