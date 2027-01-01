package com.leon.viceeconomy.block;

import com.leon.viceeconomy.data.MobileInternetBridge;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.viceeconomy.item.CardItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class PosTerminalBlock extends Block {
   public PosTerminalBlock(Properties settings) {
      super(settings);
   }

   public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
      if (!world.isClientSide()) {
         MoneyState.INSTANCE.removePosTerminal(world, pos);
      }

      return super.playerWillDestroy(world, pos, state, player);
   }

   protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
      if (!world.isClientSide() && player instanceof ServerPlayer sp) {
         MoneyState.PosTerminal terminal = MoneyState.INSTANCE.posAt(world, pos);
         if (terminal == null) {
            sp.displayClientMessage(Component.literal("§eUnbound POS. Owner: stand near it and use §f/pos bind <account>"), false);
            return InteractionResult.SUCCESS;
         }

         MoneyState.PosCharge charge = MoneyState.INSTANCE.chargeAt(world, pos);
         if (charge == null) {
            sp.displayClientMessage(Component.literal("§bPOS Terminal§7 linked to §f" + terminal.account + "§7. Owner can use §f/charge <amount>"), false);
            return InteractionResult.SUCCESS;
         }

         String heldCard = CardItem.cardId(sp.getMainHandItem());
         String card = heldCard;
         boolean usingExpress = false;
         if (card == null) {
            card = MoneyState.INSTANCE.expressCard.get(sp.getUUID());
            usingExpress = true;
         }

         if (card == null) {
            sp.displayClientMessage(Component.literal("§cTap a card or set an express card with /card express <cardNumber>."), false);
            return InteractionResult.SUCCESS;
         }

         if (usingExpress && world instanceof ServerLevel serverWorld && !MobileInternetBridge.hasInternet(sp, serverWorld)) {
            sp.displayClientMessage(Component.literal("§cExpress Card requires mobile internet."), false);
            return InteractionResult.SUCCESS;
         }

         boolean ok = MoneyState.INSTANCE.startPosPayment(sp.getUUID(), MoneyState.INSTANCE.key(world, pos), card);
         if (!ok) {
            sp.displayClientMessage(Component.literal("§cCard not valid for this player."), false);
            return InteractionResult.SUCCESS;
         }

         String fx = MoneyState.INSTANCE.conversionInfo(card, terminal.account, charge.amount);
         sp.displayClientMessage(
            Component.literal(
               "§eConfirm payment: §f"
                  + MoneyState.format(charge.amount)
                  + " §7to §f"
                  + terminal.ownerName
                  + fx
                  + " §eusing "
                  + (usingExpress ? "Express Card" : "card")
                  + " §f"
                  + card
                  + "§e. Type §a/pay"
            ),
            false
         );
      }

      return InteractionResult.SUCCESS;
   }
}
