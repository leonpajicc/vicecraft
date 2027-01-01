package com.leon.viceidentity;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class IdentitySystemClient implements ClientModInitializer {
   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(
         IdentitySystemMod.DocumentViewPayload.ID,
         (payload, context) -> context.client()
            .execute(
               () -> context.client()
                  .setScreen(new IdentitySystemClient.DocumentViewScreen(payload.title(), payload.page1(), payload.page2(), payload.page3(), payload.page4()))
            )
      );
   }

   public static class DocumentViewScreen extends Screen {
      private final String titleText;
      private final String[] pages;
      private int page = 0;

      protected DocumentViewScreen(String title, String p1, String p2, String p3, String p4) {
         super(Component.literal(title));
         this.titleText = title;
         this.pages = new String[]{p1, p2, p3, p4};
      }

      public boolean isPauseScreen() {
         return false;
      }

      public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
         super.render(context, mouseX, mouseY, delta);
         int w = 240;
         int h = 175;
         int x = (this.width - w) / 2;
         int y = (this.height - h) / 2;
         context.fill(x, y, x + w, y + h, -252320056);
         context.fill(x, y, x + w, y + 2, -12899814);
         context.fill(x, y + h - 2, x + w, y + h, -12899814);
         context.fill(x, y, x + 2, y + h, -12899814);
         context.fill(x + w - 2, y, x + w, y + h, -12899814);
         context.drawCenteredString(this.font, Component.literal(this.titleText), this.width / 2, y + 10, -13952501);
         context.drawCenteredString(
            this.font,
            Component.literal("Page " + (this.page + 1) + "/" + this.pages.length + "  •  press ESC to close"),
            this.width / 2,
            y + h - 16,
            -10861006
         );
         int ty = y + 34;

         for (String line : this.pages[this.page].split("\\\\n|\\n")) {
            context.drawString(this.font, Component.literal(line), x + 18, ty, -13952501, false);
            ty += 12;
         }
      }

      public void tick() {
         super.tick();
         if (this.minecraft != null && this.minecraft.player != null && this.minecraft.player.tickCount % 80 == 0) {
            this.page = (this.page + 1) % this.pages.length;
         }
      }
   }
}
