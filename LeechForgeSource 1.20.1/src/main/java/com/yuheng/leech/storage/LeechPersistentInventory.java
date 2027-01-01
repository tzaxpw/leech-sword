package com.yuheng.leech.storage;

import com.yuheng.leech.core.LeechRules;
import java.util.Collections;
import java.util.List;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.NonNullList;

public class LeechPersistentInventory implements Container {
    private final List<ItemStack> inventory;
    private List<ItemStack> stacks;
    private final LeechStorageState state;

    public LeechPersistentInventory(NonNullList<ItemStack> stacks, LeechStorageState state, int page) {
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
    public int getContainerSize() {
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
    public ItemStack getItem(int slot) {
        return this.stacks.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(this.stacks, slot, amount);
        if (!result.isEmpty()) {
            this.setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack result = ContainerHelper.takeItem(this.stacks, slot);
        if (!result.isEmpty()) {
            this.setChanged();
        }
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.stacks.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public void setChanged() {
        this.state.setDirty();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        Collections.fill(stacks, ItemStack.EMPTY);
        this.setChanged();
    }
}
