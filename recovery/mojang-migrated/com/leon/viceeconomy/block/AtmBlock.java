package com.leon.viceeconomy.block;

import com.leon.viceeconomy.data.MoneyState;
import com.leon.viceeconomy.item.CardItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class AtmBlock extends Block {
   public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

   public AtmBlock(Properties settings) {
      super(settings);
      this.registerDefaultState((BlockState)((BlockState)this.getStateDefinition().any()).setValue(FACING, Direction.NORTH));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      return (BlockState)this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
   }

   protected BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   protected BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
      if (!world.isClientSide() && player instanceof ServerPlayer sp) {
         MoneyState.Atm atm = MoneyState.INSTANCE.atmAt(world, pos);
         if (atm == null) {
            sp.displayClientMessage(Component.literal("§eUnbound ATM. Bank staff: §f/atm bind <bank> <currency>"), false);
            return InteractionResult.SUCCESS;
         }

         String card = CardItem.cardId(sp.getMainHandItem());
         if (card != null) {
            if (MoneyState.INSTANCE.selectAtmCard(sp.getUUID(), card)) {
               MoneyState.Card cd = MoneyState.INSTANCE.cards.get(card);
               MoneyState.Account acc = cd == null ? null : MoneyState.INSTANCE.accounts.get(cd.account);
               sp.displayClientMessage(
                  Component.literal(
                     "§aCard accepted. §7Account: §f"
                        + (cd == null ? "?" : cd.account)
                        + " §7Balance: §f"
                        + (acc == null ? "?" : MoneyState.formatAmount(acc.balance, acc.currency))
                        + "§7. Use §f/atm withdraw <amount> §7or hold cash and §f/atm deposit"
                  ),
                  false
               );
            } else {
               sp.displayClientMessage(Component.literal("§cThat card is not valid or not yours."), false);
            }
         } else {
            sp.displayClientMessage(
               Component.literal(
                  "§bATM§7 Bank: §f"
                     + atm.bank
                     + " §7Currency: §f"
                     + atm.currency
                     + " §7Fee: §f"
                     + MoneyState.format(atm.fixedFee)
                     + " + "
                     + atm.percentFee
                     + "%. Right-click with your card first."
               ),
               false
            );
         }
      }

      return InteractionResult.SUCCESS;
   }
}
