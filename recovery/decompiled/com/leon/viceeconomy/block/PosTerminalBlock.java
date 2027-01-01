package com.leon.viceeconomy.block;

import com.leon.viceeconomy.data.MobileInternetBridge;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.viceeconomy.item.CardItem;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1937;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.class_4970.class_2251;

public class PosTerminalBlock extends class_2248 {
   public PosTerminalBlock(class_2251 settings) {
      super(settings);
   }

   public class_2680 method_9576(class_1937 world, class_2338 pos, class_2680 state, class_1657 player) {
      if (!world.method_8608()) {
         MoneyState.INSTANCE.removePosTerminal(world, pos);
      }

      return super.method_9576(world, pos, state, player);
   }

   protected class_1269 method_55766(class_2680 state, class_1937 world, class_2338 pos, class_1657 player, class_3965 hit) {
      if (!world.method_8608() && player instanceof class_3222 sp) {
         MoneyState.PosTerminal terminal = MoneyState.INSTANCE.posAt(world, pos);
         if (terminal == null) {
            sp.method_7353(class_2561.method_43470("§eUnbound POS. Owner: stand near it and use §f/pos bind <account>"), false);
            return class_1269.field_5812;
         }

         MoneyState.PosCharge charge = MoneyState.INSTANCE.chargeAt(world, pos);
         if (charge == null) {
            sp.method_7353(class_2561.method_43470("§bPOS Terminal§7 linked to §f" + terminal.account + "§7. Owner can use §f/charge <amount>"), false);
            return class_1269.field_5812;
         }

         String heldCard = CardItem.cardId(sp.method_6047());
         String card = heldCard;
         boolean usingExpress = false;
         if (card == null) {
            card = MoneyState.INSTANCE.expressCard.get(sp.method_5667());
            usingExpress = true;
         }

         if (card == null) {
            sp.method_7353(class_2561.method_43470("§cTap a card or set an express card with /card express <cardNumber>."), false);
            return class_1269.field_5812;
         }

         if (usingExpress && world instanceof class_3218 serverWorld && !MobileInternetBridge.hasInternet(sp, serverWorld)) {
            sp.method_7353(class_2561.method_43470("§cExpress Card requires mobile internet."), false);
            return class_1269.field_5812;
         }

         boolean ok = MoneyState.INSTANCE.startPosPayment(sp.method_5667(), MoneyState.INSTANCE.key(world, pos), card);
         if (!ok) {
            sp.method_7353(class_2561.method_43470("§cCard not valid for this player."), false);
            return class_1269.field_5812;
         }

         String fx = MoneyState.INSTANCE.conversionInfo(card, terminal.account, charge.amount);
         sp.method_7353(
            class_2561.method_43470(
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

      return class_1269.field_5812;
   }
}
