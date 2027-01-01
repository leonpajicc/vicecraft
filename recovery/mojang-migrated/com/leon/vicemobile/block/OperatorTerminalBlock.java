package com.leon.vicemobile.block;

import com.leon.vicemobile.gui.MobileGui;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class OperatorTerminalBlock extends Block {
   public OperatorTerminalBlock(Properties settings) {
      super(settings);
   }

   protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
      if (!world.isClientSide()) {
         MobileGui.openOperator(player);
      }

      return InteractionResult.SUCCESS;
   }
}
