package com.yuheng.leech.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.yuheng.leech.LeechMod;
import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.handler.LeechCombat;
import com.yuheng.leech.handler.LeechInventoryHealthHandler;
import java.util.UUID;
import java.util.function.Supplier;
import com.google.common.base.Suppliers;
import net.minecraftforge.common.ForgeMod;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.UseAnim;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class LeechSwordItem extends PickaxeItem {
    private static final UUID ATTACK_DAMAGE_UUID = UUID.fromString("000000b3-0000-000e-0000-0c8e000010e3");
    private static final UUID ATTACK_SPEED_UUID = UUID.fromString("00000034-0000-10f5-0000-0d2f00000805");
    private static final UUID MOVEMENT_SPEED_UUID = UUID.fromString("00001d0b-0000-0017-0000-00ea0000096c");
    private static final UUID KNOCKBACK_RESISTANCE_UUID = UUID.fromString("0000228a-0000-005b-0000-15bf00000bb9");

    private static final UUID ATTACK_RANGE_UUID = UUID.fromString("6751bc6e-b481-4868-9908-5eee1adc6818");
    private static final UUID BLOCK_RANGE_UUID = UUID.fromString("bea7878a-864c-4a51-b0f2-b93ebdb71f46");

    // Forge registers attributes separately from items. Resolve reach after registration.
    private static final Supplier<Multimap<Attribute, AttributeModifier>> MAIN_HAND = Suppliers.memoize(() ->
            ImmutableMultimap.<Attribute, AttributeModifier>builder()
                    .put(Attributes.ATTACK_DAMAGE, bonus(ATTACK_DAMAGE_UUID, "generic.attack_damage", LeechRules.DAMAGE))
                    .put(Attributes.ATTACK_SPEED, bonus(ATTACK_SPEED_UUID, "generic.attack_speed", LeechRules.ATTACK_SPEED))
                    .put(Attributes.MOVEMENT_SPEED, bonus(MOVEMENT_SPEED_UUID, "generic.movement_speed", LeechRules.SPEED))
                    .put(Attributes.KNOCKBACK_RESISTANCE, bonus(KNOCKBACK_RESISTANCE_UUID,
                            "generic.knockback_resistance", LeechRules.KNOCKBACK_RESISTANCE))
                    .put(ForgeMod.ENTITY_REACH.get(), bonus(ATTACK_RANGE_UUID, "Leech melee reach", LeechRules.EXTRA_RANGE))
                    .put(ForgeMod.BLOCK_REACH.get(), bonus(BLOCK_RANGE_UUID, "Leech block reach", LeechRules.EXTRA_RANGE))
                    .build());

    public LeechSwordItem(Properties settings) {
        // Pickaxe actions only: no sword sweep or SHIELD_BLOCK, despite the BLOCK pose.
        super(LeechToolMaterial.INSTANCE, 0, 0.0F, settings);
    }

    private static AttributeModifier bonus(UUID id, String name, double value) {
        return new AttributeModifier(id, name, value, AttributeModifier.Operation.ADDITION);
    }

    public static ItemStack createDefaultStack() {
        ItemStack stack = new ItemStack(LeechMod.LEECH_SWORD.get());
        ensureNativeNbt(stack);
        return stack;
    }

    public static void ensureNativeNbt(ItemStack stack) {
        CompoundTag nbt = stack.getOrCreateTag();
        if (!nbt.getBoolean("Unbreakable")) nbt.putBoolean("Unbreakable", true);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            return MAIN_HAND.get();
        }
        return super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);

        // Keep right-click held so the custom blocking damage handler can detect it.
        user.startUsingItem(hand);

        if (!world.isClientSide) {
            ensureNativeNbt(stack);

            // Refresh first so the final attribute includes this sword's bonus,
            // including on the first use after picking it up or changing base HP.
            LeechInventoryHealthHandler.updatePlayer(user);
            user.heal(LeechRules.healing(user.getAttributeValue(Attributes.MAX_HEALTH)));
            user.fallDistance = 0.0F;

            // Right-click cleanse list, including Levitation.
            user.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            user.removeEffect(MobEffects.CONFUSION);
            user.removeEffect(MobEffects.DARKNESS);
            user.removeEffect(MobEffects.BLINDNESS);
            user.removeEffect(MobEffects.SLOW_FALLING);
            user.removeEffect(MobEffects.DIG_SLOWDOWN);
            user.removeEffect(MobEffects.UNLUCK);
            user.removeEffect(MobEffects.WEAKNESS);
            user.removeEffect(MobEffects.LEVITATION);
        }

        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        // Use vanilla BLOCK arm pose so the third-person right arm naturally
        // crosses the chest instead of rotating only the item model.
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return LeechRules.USE_TICKS;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide && attacker instanceof Player player) {
            ensureNativeNbt(stack);

            LeechCombat.onHit(player, target);
        }

        // Do not call super.hurtEnemy(), because the item is intended to behave like Unbreakable:1b.
        return true;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!world.isClientSide) {
            ensureNativeNbt(stack);
        }
        // Do not call super.mineBlock(), because vanilla tools would consume durability on blocks.
        return true;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        // Old mod behavior: fixed high mining speed on every block.
        // 8.0F matches diamond pickaxe / diamond shovel speed.
        return state.isAir() ? 1.0F : LeechToolMaterial.INSTANCE.getSpeed();
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return true;
    }

    @Override
    public boolean isCorrectToolForDrops(BlockState state) {
        // Old mod behavior: can harvest every block. The material mining level is netherite-level.
        return true;
    }

    public static boolean isLeechSwordMainHand(Player player) {
        return player.getMainHandItem().getItem() instanceof LeechSwordItem;
    }

    public static boolean isLeechSwordInEitherHand(Player player) {
        return isLeechSwordMainHand(player) || player.getOffhandItem().getItem() instanceof LeechSwordItem;
    }

    public static boolean isLeechSwordActiveItem(Player player) {
        return player.getUseItem().getItem() instanceof LeechSwordItem;
    }
}
