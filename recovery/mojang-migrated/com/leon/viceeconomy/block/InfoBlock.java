package com.leon.viceeconomy.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class InfoBlock extends Block {
   private final String msg;

   public InfoBlock(Properties settings, String msg) {
      super(settings);
      this.msg = msg;
   }

   protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
      if (!world.isClientSide()) {
         player.displayClientMessage(Component.literal("§bVICE Economy§7: " + this.msg), false);
      }

      return InteractionResult.SUCCESS;
   }
}
