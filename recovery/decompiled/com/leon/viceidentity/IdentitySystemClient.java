package com.leon.viceidentity;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_437;

public class IdentitySystemClient implements ClientModInitializer {
   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(
         IdentitySystemMod.DocumentViewPayload.ID,
         (payload, context) -> context.client()
            .execute(
               () -> context.client()
                  .method_1507(new IdentitySystemClient.DocumentViewScreen(payload.title(), payload.page1(), payload.page2(), payload.page3(), payload.page4()))
            )
      );
   }

   public static class DocumentViewScreen extends class_437 {
      private final String titleText;
      private final String[] pages;
      private int page = 0;

      protected DocumentViewScreen(String title, String p1, String p2, String p3, String p4) {
         super(class_2561.method_43470(title));
         this.titleText = title;
         this.pages = new String[]{p1, p2, p3, p4};
      }

      public boolean method_25421() {
         return false;
      }

      public void method_25394(class_332 context, int mouseX, int mouseY, float delta) {
         super.method_25394(context, mouseX, mouseY, delta);
         int w = 240;
         int h = 175;
         int x = (this.field_22789 - w) / 2;
         int y = (this.field_22790 - h) / 2;
         context.method_25294(x, y, x + w, y + h, -252320056);
         context.method_25294(x, y, x + w, y + 2, -12899814);
         context.method_25294(x, y + h - 2, x + w, y + h, -12899814);
         context.method_25294(x, y, x + 2, y + h, -12899814);
         context.method_25294(x + w - 2, y, x + w, y + h, -12899814);
         context.method_27534(this.field_22793, class_2561.method_43470(this.titleText), this.field_22789 / 2, y + 10, -13952501);
         context.method_27534(
            this.field_22793,
            class_2561.method_43470("Page " + (this.page + 1) + "/" + this.pages.length + "  •  press ESC to close"),
            this.field_22789 / 2,
            y + h - 16,
            -10861006
         );
         int ty = y + 34;

         for (String line : this.pages[this.page].split("\\\\n|\\n")) {
            context.method_51439(this.field_22793, class_2561.method_43470(line), x + 18, ty, -13952501, false);
            ty += 12;
         }
      }

      public void method_25393() {
         super.method_25393();
         if (this.field_22787 != null && this.field_22787.field_1724 != null && this.field_22787.field_1724.field_6012 % 80 == 0) {
            this.page = (this.page + 1) % this.pages.length;
         }
      }
   }
}
