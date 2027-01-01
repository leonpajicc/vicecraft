package com.leon.viceprotection;

import com.leon.vicecore.ViceCoreState;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.class_1269;
import net.minecraft.class_1747;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_3218;
import net.minecraft.class_3222;

public class ProtectionAddon implements ModInitializer {
   public static final String MOD_ID = "vice-protection";
   public static final String MOD_VERSION = "0.7.2-beta";

   public void onInitialize() {
      System.out.println("[VICE Protection] Integrated protection provider v0.7.2-beta");
      ViceCoreState.INSTANCE.integrationRegistry.register("protection", "vice-protection", "0.7.2-beta");
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, world, hand, hit) -> {
               if (!world.method_8608() && player instanceof class_3222 sp) {
                  class_3218 serverWorld = sp.method_64396().method_9225();
                  class_2338 pos = hit.method_17777();
                  boolean placingBlock = sp.method_5998(hand).method_7909() instanceof class_1747;
                  boolean ok = placingBlock
                     ? ProtectionService.INSTANCE.canBuild(sp, serverWorld, pos.method_10093(hit.method_17780()))
                     : ProtectionService.INSTANCE.canUseBlock(sp, serverWorld, pos, world.method_8320(pos));
                  return (class_1269)(ok ? class_1269.field_5811 : class_1269.field_5814);
               } else {
                  return class_1269.field_5811;
               }
            }
         );
      AttackBlockCallback.EVENT
         .register(
            (AttackBlockCallback)(player, world, hand, pos, direction) -> {
               if (!world.method_8608() && player instanceof class_3222 sp) {
                  return (class_1269)(ProtectionService.INSTANCE.canDestroy(sp, sp.method_64396().method_9225(), pos)
                     ? class_1269.field_5811
                     : class_1269.field_5814);
               } else {
                  return class_1269.field_5811;
               }
            }
         );
      PlayerBlockBreakEvents.BEFORE
         .register(
            (Before)(world, player, pos, state, blockEntity) -> !world.method_8608() && player instanceof class_3222 sp
               ? ProtectionService.INSTANCE.canDestroy(sp, sp.method_64396().method_9225(), pos)
               : true
         );
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, r, e) -> d.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("protection")
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("bypass")
                                    .requires(src -> class_2170.method_71774(class_2170.field_31839).method_75032(src)))
                                 .then(class_2170.method_9247("on").executes(c -> {
                                    ProtectionService.INSTANCE.toggleBypass(((class_2168)c.getSource()).method_9207(), true);
                                    return 1;
                                 })))
                              .then(class_2170.method_9247("off").executes(c -> {
                                 ProtectionService.INSTANCE.toggleBypass(((class_2168)c.getSource()).method_9207(), false);
                                 return 1;
                              })))
                           .then(class_2170.method_9247("status").executes(c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              p.method_7353(class_2561.method_43470(ProtectionService.INSTANCE.hasBypass(p) ? "§eBypass ON" : "§aBypass OFF"), false);
                              return 1;
                           }))
                     ))
                  .then(class_2170.method_9247("check").then(class_2170.method_9244("right", StringArgumentType.word()).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();
                     ViceCoreState.TerritoryRight right = ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase());
                     boolean ok = ProtectionService.INSTANCE.check(p, p.method_64396().method_9225(), p.method_24515(), right, true);
                     p.method_7353(class_2561.method_43470(ok ? "§aAllowed here." : "§cDenied here."), false);
                     return ok ? 1 : 0;
                  })))
            )
         );
   }
}
