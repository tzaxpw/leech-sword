package com.yuheng.leech.mixin;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class CobwebBlockMixin {
    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void leech$breakCobwebInTwoTicks(Player player, BlockGetter world, BlockPos pos,
                                            CallbackInfoReturnable<Float> cir) {
        BlockState state = (BlockState) (Object) this;
        if (state.is(Blocks.COBWEB) && LeechSwordItem.isLeechSwordMainHand(player)) {
            // Two progress updates = 0.1 seconds at 20 TPS, including while airborne.
            // Cobweb collisions and all other blocks retain their normal behavior.
            cir.setReturnValue(LeechRules.COBWEB_PROGRESS);
        }
    }
}
