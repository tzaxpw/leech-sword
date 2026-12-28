package com.yuheng.leech.item;

import com.yuheng.leech.core.LeechRules;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

public class LeechToolMaterial implements Tier {
    public static final LeechToolMaterial INSTANCE = new LeechToolMaterial();

    @Override
    public int getUses() {
        return LeechRules.DURABILITY;
    }

    @Override
    public float getSpeed() {
        return LeechRules.MINING_SPEED;
    }

    @Override
    public float getAttackDamageBonus() {
        return 0.0F;
    }

    @Override
    public int getLevel() {
        return LeechRules.MINING_LEVEL;
    }

    @Override
    public int getEnchantmentValue() {
        return LeechRules.ENCHANTABILITY;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(Items.NETHERITE_INGOT);
    }
}
