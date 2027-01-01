package com.leon.vicemobile.mixin.client;

import com.leon.vicemobile.client.MobileClientStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMobileInventoryMixin {
   private boolean vicemobile$isInventory() {
      return (Object) this instanceof InventoryScreen || (Object) this instanceof CreativeModeInventoryScreen;
   }

   private String vicemobile$bars(int signal) {
      if (signal <= 0) {
         return "▯▯▯▯";
      }

      int filled = signal >= 75 ? 4 : (signal >= 50 ? 3 : (signal >= 25 ? 2 : 1));
      return "▮▮▮▮".substring(0, filled) + "▯▯▯▯".substring(0, 4 - filled);
   }

   @Inject(method = "render", at = @At("TAIL"), require = 0)
   private void vicemobile$renderMobileStatus(GuiGraphics context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this.vicemobile$isInventory()) {
         Minecraft client = Minecraft.getInstance();
         if (client.player != null && client.font != null && client.level != null) {
            String line;
            int color;
            if (!MobileClientStatus.isFresh()) {
               line = "VICE Mobile syncing…";
               color = -5592406;
            } else if (!MobileClientStatus.hasSim()) {
               line = "No SIM";
               color = -43691;
            } else if (MobileClientStatus.reason != null && !MobileClientStatus.reason.isBlank()) {
               line = (MobileClientStatus.operatorName != null && !MobileClientStatus.operatorName.isBlank() ? MobileClientStatus.operatorName : "SIM")
                  + " No Service";
               color = -22016;
            } else {
               line = MobileClientStatus.operatorName + " " + MobileClientStatus.networkType + " " + this.vicemobile$bars(MobileClientStatus.signal);
               color = -11141240;
            }

            int pad = 5;
            int width = client.font.width(line) + pad * 2;
            int x = client.getWindow().getGuiScaledWidth() - width - 8;
            int y = 8;
            context.fill(x - 2, y - 2, x + width + 2, y + 12, -1442840576);
            context.drawString(client.font, Component.literal(line), x + pad, y, color, false);
         }
      }
   }
}
