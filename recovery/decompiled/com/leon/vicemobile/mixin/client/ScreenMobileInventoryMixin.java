package com.leon.vicemobile.mixin.client;

import com.leon.vicemobile.client.MobileClientStatus;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_481;
import net.minecraft.class_490;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_437.class)
public class ScreenMobileInventoryMixin {
   private boolean vicemobile$isInventory() {
      return (Object) this instanceof class_490 || (Object) this instanceof class_481;
   }

   private String vicemobile$bars(int signal) {
      if (signal <= 0) {
         return "▯▯▯▯";
      }

      int filled = signal >= 75 ? 4 : (signal >= 50 ? 3 : (signal >= 25 ? 2 : 1));
      return "▮▮▮▮".substring(0, filled) + "▯▯▯▯".substring(0, 4 - filled);
   }

   @Inject(method = "method_25394", at = @At("TAIL"), require = 0)
   private void vicemobile$renderMobileStatus(class_332 context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this.vicemobile$isInventory()) {
         class_310 client = class_310.method_1551();
         if (client.field_1724 != null && client.field_1772 != null && client.field_1687 != null) {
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
            int width = client.field_1772.method_1727(line) + pad * 2;
            int x = client.method_22683().method_4486() - width - 8;
            int y = 8;
            context.method_25294(x - 2, y - 2, x + width + 2, y + 12, -1442840576);
            context.method_51439(client.field_1772, class_2561.method_43470(line), x + pad, y, color, false);
         }
      }
   }
}
