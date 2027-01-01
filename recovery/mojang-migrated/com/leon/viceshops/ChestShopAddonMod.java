package com.leon.viceshops;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceIntegrationApi;
import com.leon.vicecore.api.ViceLocationApi;
import com.leon.vicecore.beta.ViceExpansion072State;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public class ChestShopAddonMod implements ModInitializer {
   public static final String MOD_ID = "vice-shops";
   public static final String MOD_VERSION = "0.7.2-beta";
   public static final String API_VERSION = "0.7.2-beta";
   public static final String REQUIRED_CORE_VERSION = "0.7.2-beta";
   private static final Set<ChestShopAddonMod.QueuedSign> QUEUED = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, String> RECENT_ELECTRONIC_RECEIPTS = new ConcurrentHashMap<>();
   private static final Map<UUID, ChestShopAddonMod.PendingChestPurchase> PENDING_CHEST_PURCHASES = new ConcurrentHashMap<>();
   private static final Map<UUID, ChestShopAddonMod.PendingCartPurchase> PENDING_CART_PURCHASES = new ConcurrentHashMap<>();
   private static final Map<UUID, ChestShopAddonMod.SelectedShop> SELECTED_SHOPS = new ConcurrentHashMap<>();
   private static final Map<UUID, ChestShopAddonMod.Cart> CARTS = new ConcurrentHashMap<>();
   private static final double CONFIRMATION_SUPPLY_FRACTION = 1.0E-6;

   public void onInitialize() {
      System.out.println("[VICE Shops] Registered shop provider");
      ViceIntegrationApi.registerProvider("shops", "vice-shops", "0.7.2-beta");
      ViceIntegrationApi.registerCommandSubtree("/vice shop /vice shop debug", "vice-shops");
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, world, hand, hit) -> {
               BlockPos pos = hit.getBlockPos();
               if (world.getBlockEntity(pos) instanceof SignBlockEntity sign) {
                  ItemStack heldForWax = player.getItemInHand(hand);
                  if (heldForWax.is(Items.HONEYCOMB)) {
                     if (!world.isClientSide()) {
                        QUEUED.add(new ChestShopAddonMod.QueuedSign(world.dimension(), pos.immutable()));
                     }

                     return InteractionResult.PASS;
                  } else {
                     if (world.isClientSide()) {
                        String[] lines = readLines(sign);
                        return (InteractionResult)(looksLikeShop(lines) ? InteractionResult.SUCCESS : InteractionResult.PASS);
                     }

                     ServerLevel sw = (ServerLevel)world;
                     ChestShopAddonMod.Shop shop = readShop(sign);
                     if (shop == null) {
                        String[] lines = readLines(sign);
                        if (looksLikeShop(lines)) {
                           player.displayClientMessage(
                              Component.literal(
                                 "§cInvalid shop. Old: item / quantity / recipient / price currency. New cart: item / amount or per <amount> / price currency / merchant"
                              ),
                              false
                           );
                           return InteractionResult.SUCCESS;
                        } else {
                           return InteractionResult.PASS;
                        }
                     } else {
                        ChestShopAddonMod.Validation validation = validate(sw, pos, shop);
                        recolor(sign, sw, pos, shop, validation.ok());
                        if (!validation.ok()) {
                           player.displayClientMessage(Component.literal("§cShop invalid: " + validation.message()), false);
                           return InteractionResult.SUCCESS;
                        }

                        if (player instanceof ServerPlayer sp) {
                           if (shop.cartMode()) {
                              selectForCart(sp, sw, pos, shop);
                           } else {
                              buy(sp, sw, pos, shop);
                           }
                        }

                        return InteractionResult.SUCCESS;
                     }
                  }
               } else {
                  return InteractionResult.PASS;
               }
            }
         );
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (!QUEUED.isEmpty()) {
            List<ChestShopAddonMod.QueuedSign> copy = new ArrayList<>(QUEUED);
            QUEUED.clear();

            for (ChestShopAddonMod.QueuedSign q : copy) {
               ServerLevel w = server.getLevel(q.dimension);
               if (w != null && w.getBlockEntity(q.pos) instanceof SignBlockEntity sign) {
                  ChestShopAddonMod.Shop shop = readShop(sign);
                  if (shop != null) {
                     ChestShopAddonMod.Validation v = validate(w, q.pos, shop);
                     recolor(sign, w, q.pos, shop, v.ok());
                  }
               }
            }
         }
      });
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> register(dispatcher));
   }

   private static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("shop")
                  .then(
                     Commands.literal("check")
                        .executes(
                           ctx -> {
                              ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                              BlockHitResult hit = (BlockHitResult)p.pick(6.0, 0.0F, false);
                              ServerLevel w = ((CommandSourceStack)ctx.getSource()).getLevel();
                              if (w.getBlockEntity(hit.getBlockPos()) instanceof SignBlockEntity sign) {
                                 ChestShopAddonMod.Shop shop = readShop(sign);
                                 if (shop == null) {
                                    p.displayClientMessage(
                                       Component.literal(
                                          "§cInvalid format. Old: item / quantity / recipient / price currency. New cart: item / amount or per <amount> / price currency / merchant"
                                       ),
                                       false
                                    );
                                    return 0;
                                 } else {
                                    ChestShopAddonMod.Validation v = validate(w, hit.getBlockPos(), shop);
                                    recolor(sign, w, hit.getBlockPos(), shop, v.ok());
                                    p.displayClientMessage(Component.literal(v.ok() ? "§aShop valid and activated." : "§cShop invalid: " + v.message()), false);
                                    return v.ok() ? 1 : 0;
                                 }
                              } else {
                                 p.displayClientMessage(Component.literal("§cLook at a shop sign."), false);
                                 return 0;
                              }
                           }
                        )
                  ))
               .then(Commands.literal("buy").executes(ctx -> {
                  ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                  BlockHitResult hit = (BlockHitResult)p.pick(6.0, 0.0F, false);
                  ServerLevel w = ((CommandSourceStack)ctx.getSource()).getLevel();
                  if (w.getBlockEntity(hit.getBlockPos()) instanceof SignBlockEntity sign) {
                     ChestShopAddonMod.Shop shop = readShop(sign);
                     if (shop == null) {
                        p.displayClientMessage(Component.literal("§cInvalid format."), false);
                        return 0;
                     } else {
                        ChestShopAddonMod.Validation v = validate(w, hit.getBlockPos(), shop);
                        recolor(sign, w, hit.getBlockPos(), shop, v.ok());
                        if (!v.ok()) {
                           p.displayClientMessage(Component.literal("§cShop invalid: " + v.message()), false);
                           return 0;
                        } else {
                           return buy(p, w, hit.getBlockPos(), shop) ? 1 : 0;
                        }
                     }
                  } else {
                     p.displayClientMessage(Component.literal("§cLook at a shop sign."), false);
                     return 0;
                  }
               })))
            .then(
               Commands.literal("debug")
                  .executes(
                     ctx -> {
                        ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                        BlockHitResult hit = (BlockHitResult)p.pick(6.0, 0.0F, false);
                        ServerLevel w = ((CommandSourceStack)ctx.getSource()).getLevel();
                        if (w.getBlockEntity(hit.getBlockPos()) instanceof SignBlockEntity sign) {
                           String[] lines = readLines(sign);
                           ChestShopAddonMod.Shop shop = readShop(sign);
                           if (shop == null) {
                              p.displayClientMessage(
                                 Component.literal(
                                    "§bVICE Shop Debug\n§7parsed sign data: §f" + String.join(" | ", lines) + "\n§cLast error: invalid shop format"
                                 ),
                                 false
                              );
                              return 0;
                           } else {
                              ChestShopAddonMod.Validation v = validate(w, hit.getBlockPos(), shop);
                              String account = ChestShopAddonMod.Monetary.resolvePaymentAccount(shop.recipient);
                              p.displayClientMessage(
                                 Component.literal(
                                    "§bVICE Shop Debug\n§7parsed sign data: §f"
                                       + String.join(" | ", lines)
                                       + "\n§7merchant: §f"
                                       + shop.recipient
                                       + "\n§7merchant Core ID: §f"
                                       + ChestShopAddonMod.Monetary.companyCoreId(shop.recipient)
                                       + "\n§7account number: §f"
                                       + (account == null ? "-" : account)
                                       + "\n§7account Core ID internally: §f"
                                       + (account == null ? "-" : account)
                                       + "\n§7stock: §f"
                                       + (
                                          findChest(w, hit.getBlockPos()) == null
                                             ? "no chest"
                                             : (hasStock(findChest(w, hit.getBlockPos()), shop.item, shop.amount) ? "available" : "out")
                                       )
                                       + "\n§7price: §f"
                                       + ChestShopAddonMod.Monetary.formatAmount(shop.price, shop.currency)
                                       + "\n§7VAT status: §f"
                                       + (shop.cartMode ? "cart commercial sale" : "chest shop sale")
                                       + "\n§7location: §f"
                                       + w.dimension().identifier()
                                       + " "
                                       + hit.getBlockPos().toShortString()
                                       + "\n§7last error: §f"
                                       + (v.ok() ? "-" : v.message())
                                 ),
                                 false
                              );
                              return v.ok() ? 1 : 0;
                           }
                        } else {
                           p.displayClientMessage(Component.literal("§cLook at a shop sign."), false);
                           return 0;
                        }
                     }
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("buy")
               .executes(
                  ctx -> {
                     ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                     ChestShopAddonMod.Cart cart = CARTS.get(p.getUUID());
                     if (cart != null && !cart.items.isEmpty()) {
                        return checkoutCart(p, (CommandSourceStack)ctx.getSource()) ? 1 : 0;
                     }

                     p.displayClientMessage(
                        Component.literal(
                           "§cYour chest-shop cart is empty. Right-click a cart shop sign first, or use §f/buy <amount>§c after selecting one."
                        ),
                        false
                     );
                     return 0;
                  }
               ))
            .then(Commands.argument("amount", IntegerArgumentType.integer(1)).executes(ctx -> {
               ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
               int amount = IntegerArgumentType.getInteger(ctx, "amount");
               if (!addSelectedToCart(p, (CommandSourceStack)ctx.getSource(), amount)) {
                  return 0;
               } else {
                  return checkoutCart(p, (CommandSourceStack)ctx.getSource()) ? 1 : 0;
               }
            }))
      );
      d.register((LiteralArgumentBuilder)Commands.literal("add").then(Commands.argument("amount", IntegerArgumentType.integer(1)).executes(ctx -> {
         ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
         int amount = IntegerArgumentType.getInteger(ctx, "amount");
         return addSelectedToCart(p, (CommandSourceStack)ctx.getSource(), amount) ? 1 : 0;
      })));
      d.register((LiteralArgumentBuilder)Commands.literal("pay").executes(ctx -> {
         ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
         ChestShopAddonMod.PendingChestPurchase pending = PENDING_CHEST_PURCHASES.get(p.getUUID());
         if (pending != null) {
            return confirmPendingChestPurchase(p, (CommandSourceStack)ctx.getSource()) ? 1 : 0;
         }

         ChestShopAddonMod.PendingCartPurchase pendingCart = PENDING_CART_PURCHASES.get(p.getUUID());
         if (pendingCart != null) {
            return confirmPendingCartPurchase(p, (CommandSourceStack)ctx.getSource()) ? 1 : 0;
         }

         boolean ok = ChestShopAddonMod.Monetary.confirmAnyPayment(p);
         msg(p, ok, "§aPayment confirmed.", "§cNo pending payment or payment failed.");
         return ok ? 1 : 0;
      }));
      d.register((LiteralArgumentBuilder)Commands.literal("decline").executes(ctx -> {
         ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
         ChestShopAddonMod.PendingChestPurchase pending = PENDING_CHEST_PURCHASES.remove(p.getUUID());
         if (pending != null) {
            p.displayClientMessage(Component.literal("§eChest shop payment declined."), false);
            return 1;
         } else {
            ChestShopAddonMod.PendingCartPurchase pendingCart = PENDING_CART_PURCHASES.remove(p.getUUID());
            if (pendingCart != null) {
               p.displayClientMessage(Component.literal("§eChest shop cart payment declined."), false);
               return 1;
            } else {
               ChestShopAddonMod.Cart cart = CARTS.remove(p.getUUID());
               SELECTED_SHOPS.remove(p.getUUID());
               if (cart != null && !cart.items.isEmpty()) {
                  p.displayClientMessage(Component.literal("§eChest shop cart cleared."), false);
                  return 1;
               } else {
                  boolean ok = ChestShopAddonMod.Monetary.declinePayment(p.getUUID());
                  msg(p, ok, "§ePayment declined.", "§cNo pending payment.");
                  return ok ? 1 : 0;
               }
            }
         }
      }));
      d.register((LiteralArgumentBuilder)Commands.literal("shop").then(Commands.literal("receipt").executes(ctx -> {
         ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
         String id = RECENT_ELECTRONIC_RECEIPTS.get(p.getUUID());
         if (id != null && !id.isBlank()) {
            ItemStack copy = ChestShopAddonMod.Monetary.printElectronicReceipt(p.getUUID(), id, false);
            if (copy != null && !copy.isEmpty()) {
               if (!p.getInventory().add(copy)) {
                  p.drop(copy, false);
               }

               p.displayClientMessage(Component.literal("§aPhysical copy printed for receipt §f" + id + "§a."), false);
               return 1;
            } else {
               p.displayClientMessage(Component.literal("§cCould not print that receipt. Use /receipt print " + id + "."), false);
               return 0;
            }
         } else {
            p.displayClientMessage(Component.literal("§cNo recent chest-shop electronic receipt available. Use /receipts to list all receipts."), false);
            return 0;
         }
      })));
   }

   private static boolean looksLikeShop(String[] l) {
      if (l.length >= 4 && !clean(l[0]).isBlank()) {
         String line2 = clean(l[1]).toLowerCase(Locale.ROOT);
         boolean amountLine = intVal(line2, -1) > 0 || parsePerAmount(line2) > 0;
         boolean oldPrice = clean(l[3]).trim().split("\\s+").length >= 2;
         boolean newPrice = clean(l[2]).trim().split("\\s+").length >= 2;
         return amountLine && (oldPrice || newPrice);
      } else {
         return false;
      }
   }

   private static ChestShopAddonMod.Shop readShop(SignBlockEntity sign) {
      String[] l = readLines(sign);
      ChestShopAddonMod.Shop old = readLegacyShop(l);
      return old != null ? old : readCartShop(l);
   }

   private static ChestShopAddonMod.Shop readLegacyShop(String[] l) {
      String itemName = clean(l[0]);
      if (itemName.isBlank()) {
         return null;
      }

      if (itemName.toLowerCase(Locale.ROOT).startsWith("[buy]")) {
         itemName = itemName.substring(5).trim();
      }

      int amount = intVal(clean(l[1]), -1);
      String recipient = clean(l[2]);
      String[] p = clean(l[3]).split("\\s+");
      if (amount > 0 && !recipient.isBlank() && p.length >= 2) {
         long price = ChestShopAddonMod.Monetary.parseMinor(p[0]);
         if (price <= 0L) {
            return null;
         }

         String currency = ChestShopAddonMod.Monetary.resolveCurrency(String.join(" ", Arrays.copyOfRange(p, 1, p.length)));
         if (currency == null) {
            return null;
         }

         Identifier id = resolveItem(itemName);
         if (id == null) {
            return null;
         }

         Item item = (Item)BuiltInRegistries.ITEM.getValue(id);
         return item == Items.AIR ? null : new ChestShopAddonMod.Shop(id, item, amount, recipient, price, currency, false, false);
      } else {
         return null;
      }
   }

   private static ChestShopAddonMod.Shop readCartShop(String[] l) {
      String itemName = clean(l[0]);
      if (itemName.isBlank()) {
         return null;
      }

      if (itemName.toLowerCase(Locale.ROOT).startsWith("[buy]")) {
         itemName = itemName.substring(5).trim();
      }

      String amountLine = clean(l[1]).toLowerCase(Locale.ROOT);
      boolean per = amountLine.startsWith("per ");
      int amount = per ? parsePerAmount(amountLine) : intVal(amountLine, -1);
      String[] p = clean(l[2]).split("\\s+");
      String recipient = clean(l[3]);
      if (amount > 0 && !recipient.isBlank() && p.length >= 2) {
         long price = ChestShopAddonMod.Monetary.parseMinor(p[0]);
         if (price <= 0L) {
            return null;
         }

         String currency = ChestShopAddonMod.Monetary.resolveCurrency(String.join(" ", Arrays.copyOfRange(p, 1, p.length)));
         if (currency == null) {
            return null;
         }

         Identifier id = resolveItem(itemName);
         if (id == null) {
            return null;
         }

         Item item = (Item)BuiltInRegistries.ITEM.getValue(id);
         return item == Items.AIR ? null : new ChestShopAddonMod.Shop(id, item, amount, recipient, price, currency, true, per);
      } else {
         return null;
      }
   }

   private static int parsePerAmount(String s) {
      s = s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
      return !s.matches("per\\s+[0-9]+") ? -1 : intVal(s.replaceFirst("per\\s+", "").trim(), -1);
   }

   private static String[] readLines(SignBlockEntity sign) {
      try {
         SignText front = sign.getFrontText();
         String[] out = new String[4];

         for (int i = 0; i < 4; i++) {
            out[i] = front.getMessage(i, false).getString();
         }

         return out;
      } catch (Throwable t) {
         return new String[]{"", "", "", ""};
      }
   }

   private static void recolor(SignBlockEntity sign, ServerLevel world, BlockPos pos, ChestShopAddonMod.Shop shop, boolean ok) {
      try {
         SignText front = sign.getFrontText();
         front = front.setMessage(0, Component.literal(shortName(shop.itemId)).withStyle(ok ? ChatFormatting.WHITE : ChatFormatting.RED));
         front = front.setMessage(
            1,
            Component.literal(shop.perPricing() ? "per " + shop.amount : String.valueOf(shop.amount))
               .withStyle(ok ? ChatFormatting.WHITE : ChatFormatting.RED)
         );
         MutableComponent price = Component.literal(ChestShopAddonMod.Monetary.format(shop.price))
            .withStyle(ok ? ChatFormatting.BLUE : ChatFormatting.RED)
            .append(Component.literal(" "));
         price.append(
            Component.literal(ChestShopAddonMod.Monetary.currencySymbol(shop.currency))
               .setStyle(Style.EMPTY.withColor(ChestShopAddonMod.Monetary.currencyColor(shop.currency)))
         );
         if (shop.cartMode()) {
            front = front.setMessage(2, price);
            front = front.setMessage(3, Component.literal(shop.recipient).withStyle(ok ? ChatFormatting.WHITE : ChatFormatting.RED));
         } else {
            front = front.setMessage(2, Component.literal(shop.recipient).withStyle(ok ? ChatFormatting.WHITE : ChatFormatting.RED));
            front = front.setMessage(3, price);
         }

         sign.setText(front, true);
         sign.setChanged();
         world.getChunkSource().blockChanged(pos);
      } catch (Throwable var7) {
      }
   }

   private static ChestShopAddonMod.Validation validate(ServerLevel w, BlockPos signPos, ChestShopAddonMod.Shop shop) {
      Container chest = findChest(w, signPos);
      if (chest == null) {
         return new ChestShopAddonMod.Validation(false, "no chest attached/adjacent");
      }

      if (!hasStock(chest, shop.item, shop.amount)) {
         return new ChestShopAddonMod.Validation(false, "out of stock");
      }

      String dest = ChestShopAddonMod.Monetary.resolvePaymentAccount(shop.recipient);
      if (dest != null && !dest.isBlank()) {
         String destCurrency = ChestShopAddonMod.Monetary.accountCurrency(dest);
         if (destCurrency != null && !destCurrency.equalsIgnoreCase(shop.currency)) {
            return new ChestShopAddonMod.Validation(false, "recipient account currency is " + destCurrency + ", not " + shop.currency);
         }

         if (!ChestShopAddonMod.Monetary.currencyExists(shop.currency)) {
            return new ChestShopAddonMod.Validation(false, "unknown currency " + shop.currency);
         }

         String licenseProblem = shopLicenseProblem(dest, shop.recipient, w, signPos);
         return !licenseProblem.isBlank() ? new ChestShopAddonMod.Validation(false, licenseProblem) : new ChestShopAddonMod.Validation(true, "ok");
      } else {
         return new ChestShopAddonMod.Validation(false, "recipient has no payment account");
      }
   }

   private static String shopLicenseProblem(String merchantAccount, String merchantRef, ServerLevel world, BlockPos signPos) {
      String location = "";
      if (!shopLicensesRequired(world, signPos)) {
         return "";
      }

      boolean approved = false;
      boolean revoked = false;

      try {
         ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(world, signPos);
         if (info != null && info.jurisdiction() != null) {
            location = info.jurisdiction().id;
         }
      } catch (Throwable var13) {
      }

      for (ViceExpansion072State.Record record : ViceExpansion072State.INSTANCE.shopRecords.values()) {
         if (record != null && record.type != null && record.type.toUpperCase(Locale.ROOT).contains("SHOP_LICENSE")) {
            String details = ((record.description == null ? "" : record.description)
                  + " "
                  + record.fields.getOrDefault("details", "")
                  + " "
                  + record.ownerRef
                  + " "
                  + record.targetRef)
               .toLowerCase(Locale.ROOT);
            boolean targetMatches = details.contains(safeLower(merchantAccount)) || details.contains(safeLower(merchantRef));
            boolean locationMatches = location.isBlank()
               || details.contains(location.toLowerCase(Locale.ROOT))
               || record.jurisdictionId == null
               || record.jurisdictionId.isBlank()
               || location.equalsIgnoreCase(record.jurisdictionId);
            if (targetMatches && locationMatches) {
               String status = record.status == null ? "" : record.status.toUpperCase(Locale.ROOT);
               if (status.equals("REVOKED") || record.type.toUpperCase(Locale.ROOT).contains("REVOKE")) {
                  revoked = true;
               }

               if (status.equals("APPROVED") || record.type.toUpperCase(Locale.ROOT).contains("APPROVE")) {
                  approved = true;
               }
            }
         }
      }

      if (revoked) {
         return "shop license revoked for this merchant";
      } else {
         return !approved ? "this jurisdiction requires an approved shop license for this merchant" : "";
      }
   }

   private static boolean shopLicensesRequired(ServerLevel world, BlockPos pos) {
      try {
         ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(world, pos);
         ViceCoreState.Jurisdiction jurisdiction = info == null ? null : info.jurisdiction();

         while (jurisdiction != null) {
            String flag = jurisdiction.metadata == null
               ? ""
               : firstNonBlank(
                  jurisdiction.metadata.get("requireShopLicenses"),
                  jurisdiction.metadata.get("shopLicensesRequired"),
                  jurisdiction.metadata.get("shops.requireLicense")
               );
            if (!"true".equalsIgnoreCase(flag) && !"yes".equalsIgnoreCase(flag) && !"required".equalsIgnoreCase(flag)) {
               if (!"false".equalsIgnoreCase(flag) && !"no".equalsIgnoreCase(flag) && !"optional".equalsIgnoreCase(flag)) {
                  String jid = jurisdiction.id;

                  for (ViceExpansion072State.Record record : ViceExpansion072State.INSTANCE.shopRecords.values()) {
                     if (record != null && record.type != null && record.type.equalsIgnoreCase("SHOP_LICENSE_POLICY")) {
                        String applies = firstNonBlank(record.jurisdictionId, record.fields.get("jurisdiction"), record.fields.get("jurisdictionId"));
                        if (jid.equalsIgnoreCase(applies)) {
                           String status = firstNonBlank(record.status, record.fields.get("enabled"));
                           return "ACTIVE".equalsIgnoreCase(status) || "true".equalsIgnoreCase(status) || "ENABLED".equalsIgnoreCase(status);
                        }
                     }
                  }

                  jurisdiction = jurisdiction.parentJurisdictionId == null ? null : ViceCoreState.INSTANCE.jurisdictions.get(jurisdiction.parentJurisdictionId);
                  continue;
               }

               return false;
            }

            return true;
         }
      } catch (Throwable var10) {
      }

      return false;
   }

   private static String firstNonBlank(String... values) {
      if (values == null) {
         return "";
      }

      for (String value : values) {
         if (value != null && !value.isBlank()) {
            return value;
         }
      }

      return "";
   }

   private static String safeLower(String value) {
      return value == null ? "" : value.toLowerCase(Locale.ROOT);
   }

   private static boolean buy(ServerPlayer p, ServerLevel w, BlockPos signPos, ChestShopAddonMod.Shop shop) {
      Container chest = findChest(w, signPos);
      if (chest != null && hasStock(chest, shop.item, shop.amount)) {
         String dest = ChestShopAddonMod.Monetary.resolvePaymentAccount(shop.recipient);
         if (dest == null) {
            p.displayClientMessage(Component.literal("§cRecipient has no payment account."), false);
            return false;
         }

         String card = ChestShopAddonMod.Monetary.heldCard(p);
         boolean express = false;
         if (card == null) {
            card = ChestShopAddonMod.Monetary.expressCard(p.getUUID());
            express = true;
         }

         if (card == null) {
            p.displayClientMessage(Component.literal("§cHold a card or set an express card."), false);
            return false;
         }

         if (express && !ChestShopAddonMod.Monetary.hasMobileInternet(p)) {
            p.displayClientMessage(Component.literal("§cExpress payment requires mobile internet."), false);
            return false;
         }

         if (!requiresConfirmation(card, shop.price, shop.currency)) {
            return completePurchase(p, w, signPos, shop, dest, card, express);
         }

         PENDING_CHEST_PURCHASES.put(
            p.getUUID(),
            new ChestShopAddonMod.PendingChestPurchase(
               shop, w.dimension(), signPos.immutable(), dest, card, express, System.currentTimeMillis() + 120000L
            )
         );
         String thresholdCurrency = ChestShopAddonMod.Monetary.cardCurrency(card);
         if (thresholdCurrency == null || thresholdCurrency.isBlank()) {
            thresholdCurrency = shop.currency;
         }

         long supply = ChestShopAddonMod.Monetary.currencySupply(thresholdCurrency);
         long threshold = Math.max(1L, (long)Math.floor(supply * 1.0E-6));
         String fx = ChestShopAddonMod.Monetary.conversionInfoForCurrency(card, shop.currency, shop.price);
         p.displayClientMessage(
            Component.literal(
               "§eThis chest shop purchase is above §f0.0001%§e of the §f"
                  + thresholdCurrency
                  + "§e supply (threshold: §f"
                  + ChestShopAddonMod.Monetary.formatAmount(threshold, thresholdCurrency)
                  + "§e). Total: §f"
                  + ChestShopAddonMod.Monetary.formatAmount(shop.price, shop.currency)
                  + fx
                  + "§e. Type §f/pay§e to confirm or §f/decline§e to cancel."
            ),
            false
         );
         return true;
      } else {
         p.displayClientMessage(Component.literal("§cOut of stock."), false);
         return false;
      }
   }

   private static void selectForCart(ServerPlayer p, ServerLevel w, BlockPos signPos, ChestShopAddonMod.Shop shop) {
      ChestShopAddonMod.Validation validation = validate(w, signPos, shop);
      if (!validation.ok()) {
         p.displayClientMessage(Component.literal("§cShop invalid: " + validation.message()), false);
      } else {
         String dest = ChestShopAddonMod.Monetary.resolvePaymentAccount(shop.recipient);
         if (dest == null) {
            p.displayClientMessage(Component.literal("§cRecipient has no payment account."), false);
         } else {
            String card = ChestShopAddonMod.Monetary.heldCard(p);
            boolean express = false;
            if (card == null) {
               card = ChestShopAddonMod.Monetary.expressCard(p.getUUID());
               express = true;
            }

            if (card == null) {
               p.displayClientMessage(Component.literal("§cHold a card or set an express card before selecting cart shop items."), false);
            } else if (express && !ChestShopAddonMod.Monetary.hasMobileInternet(p)) {
               p.displayClientMessage(Component.literal("§cExpress payment requires mobile internet."), false);
            } else {
               ChestShopAddonMod.Cart cart = CARTS.get(p.getUUID());
               if (cart != null && !cart.items.isEmpty()) {
                  if (!Objects.equals(cart.card, card) || cart.express != express) {
                     p.displayClientMessage(
                        Component.literal(
                           "§cThis cart was started with another payment method. Checkout with §f/buy§c or cancel with §f/decline§c before using a different card."
                        ),
                        false
                     );
                     return;
                  }

                  if (!Objects.equals(cart.dest, dest) || !cart.currency.equalsIgnoreCase(shop.currency)) {
                     p.displayClientMessage(
                        Component.literal("§cA single cart currently has to use the same merchant account and currency for one clean receipt."), false
                     );
                     return;
                  }
               }

               SELECTED_SHOPS.put(
                  p.getUUID(),
                  new ChestShopAddonMod.SelectedShop(shop, w.dimension(), signPos.immutable(), dest, card, express, System.currentTimeMillis() + 120000L)
               );
               p.displayClientMessage(
                  Component.literal(
                     "§aSelected §f"
                        + shortName(shop.itemId)
                        + "§a. Use §f/buy <amount>§a to buy now, or §f/add <amount>§a to add it to your cart. Use §f/buy§a with no amount to checkout the cart."
                  ),
                  false
               );
            }
         }
      }
   }

   private static boolean addSelectedToCart(ServerPlayer p, CommandSourceStack source, int quantity) {
      ChestShopAddonMod.SelectedShop selected = SELECTED_SHOPS.get(p.getUUID());
      if (selected != null && selected.expires >= System.currentTimeMillis()) {
         ServerLevel w = source.getServer().getLevel(selected.dimension);
         if (w == null) {
            p.displayClientMessage(Component.literal("§cShop world is unavailable."), false);
            return false;
         } else {
            ChestShopAddonMod.Validation validation = validate(w, selected.signPos, selected.shop);
            if (!validation.ok()) {
               p.displayClientMessage(Component.literal("§cShop invalid: " + validation.message()), false);
               return false;
            } else if (!hasStock(Objects.requireNonNull(findChest(w, selected.signPos)), selected.shop.item, quantity)) {
               p.displayClientMessage(Component.literal("§cNot enough stock for " + quantity + "x " + shortName(selected.shop.itemId) + "."), false);
               return false;
            } else {
               long linePrice = calculatePrice(selected.shop, quantity);
               ChestShopAddonMod.Cart cart = CARTS.computeIfAbsent(
                  p.getUUID(),
                  u -> new ChestShopAddonMod.Cart(
                     selected.dest, selected.card, selected.express, selected.shop.currency, new ArrayList<>(), System.currentTimeMillis()
                  )
               );
               if (!Objects.equals(cart.card, selected.card) || cart.express != selected.express) {
                  p.displayClientMessage(Component.literal("§cThis cart was started with another payment method. Checkout or decline it first."), false);
                  return false;
               } else if (Objects.equals(cart.dest, selected.dest) && cart.currency.equalsIgnoreCase(selected.shop.currency)) {
                  cart.items.add(new ChestShopAddonMod.CartItem(selected.shop, selected.dimension, selected.signPos, quantity, linePrice));
                  cart.updatedAt = System.currentTimeMillis();
                  p.displayClientMessage(
                     Component.literal(
                        "§aAdded §f"
                           + quantity
                           + "x "
                           + shortName(selected.shop.itemId)
                           + " §afor §f"
                           + ChestShopAddonMod.Monetary.format(linePrice)
                           + " "
                           + selected.shop.currency
                           + "§a. Cart total: §f"
                           + ChestShopAddonMod.Monetary.format(cartTotal(cart))
                           + " "
                           + cart.currency
                           + "§a. Use §f/buy§a to checkout."
                     ),
                     false
                  );
                  return true;
               } else {
                  p.displayClientMessage(Component.literal("§cA single cart currently has to use the same merchant account and currency."), false);
                  return false;
               }
            }
         }
      } else {
         p.displayClientMessage(Component.literal("§cNo selected chest-shop item. Right-click a cart shop sign first."), false);
         return false;
      }
   }

   private static long calculatePrice(ChestShopAddonMod.Shop shop, int quantity) {
      return quantity <= 0 ? 0L : Math.max(1L, (shop.price * quantity + shop.amount - 1L) / shop.amount);
   }

   private static long cartTotal(ChestShopAddonMod.Cart cart) {
      long total = 0L;

      for (ChestShopAddonMod.CartItem i : cart.items) {
         total += i.price;
      }

      return total;
   }

   private static boolean checkoutCart(ServerPlayer p, CommandSourceStack source) {
      ChestShopAddonMod.Cart cart = CARTS.get(p.getUUID());
      if (cart != null && !cart.items.isEmpty()) {
         long total = cartTotal(cart);
         if (!requiresConfirmation(cart.card, total, cart.currency)) {
            CARTS.remove(p.getUUID());
            return completeCartPurchase(p, source, cart);
         }

         PENDING_CART_PURCHASES.put(p.getUUID(), new ChestShopAddonMod.PendingCartPurchase(cart.copy(), System.currentTimeMillis() + 120000L));
         CARTS.remove(p.getUUID());
         String thresholdCurrency = ChestShopAddonMod.Monetary.cardCurrency(cart.card);
         if (thresholdCurrency == null || thresholdCurrency.isBlank()) {
            thresholdCurrency = cart.currency;
         }

         long supply = ChestShopAddonMod.Monetary.currencySupply(thresholdCurrency);
         long threshold = Math.max(1L, (long)Math.floor(supply * 1.0E-6));
         String fx = ChestShopAddonMod.Monetary.conversionInfoForCurrency(cart.card, cart.currency, total);
         p.displayClientMessage(
            Component.literal(
               "§eThis chest shop cart is above §f0.0001%§e of the §f"
                  + thresholdCurrency
                  + "§e supply (threshold: §f"
                  + ChestShopAddonMod.Monetary.format(threshold)
                  + " "
                  + thresholdCurrency
                  + "§e). Total: §f"
                  + ChestShopAddonMod.Monetary.format(total)
                  + " "
                  + cart.currency
                  + fx
                  + "§e. Type §f/pay§e to confirm or §f/decline§e to cancel."
            ),
            false
         );
         return true;
      } else {
         p.displayClientMessage(Component.literal("§cYour chest-shop cart is empty."), false);
         return false;
      }
   }

   private static boolean confirmPendingCartPurchase(ServerPlayer p, CommandSourceStack source) {
      ChestShopAddonMod.PendingCartPurchase pending = PENDING_CART_PURCHASES.remove(p.getUUID());
      if (pending == null) {
         p.displayClientMessage(Component.literal("§cNo pending chest shop cart payment."), false);
         return false;
      } else if (pending.expires < System.currentTimeMillis()) {
         p.displayClientMessage(Component.literal("§cPending chest shop cart payment expired."), false);
         return false;
      } else {
         return completeCartPurchase(p, source, pending.cart);
      }
   }

   private static boolean completeCartPurchase(ServerPlayer p, CommandSourceStack source, ChestShopAddonMod.Cart cart) {
      if (cart != null && !cart.items.isEmpty()) {
         for (ChestShopAddonMod.CartItem item : cart.items) {
            ServerLevel w = source.getServer().getLevel(item.dimension);
            if (w == null) {
               p.displayClientMessage(Component.literal("§cA shop world is unavailable."), false);
               return false;
            }

            ChestShopAddonMod.Validation validation = validate(w, item.signPos, item.shop);
            if (!validation.ok()) {
               p.displayClientMessage(Component.literal("§cShop invalid: " + validation.message()), false);
               return false;
            }

            Container chest = findChest(w, item.signPos);
            if (chest == null || !hasStock(chest, item.shop.item, item.quantity)) {
               p.displayClientMessage(Component.literal("§cOut of stock: " + shortName(item.shop.itemId)), false);
               return false;
            }
         }

         long total = cartTotal(cart);
         boolean paid = ChestShopAddonMod.Monetary.payFromCard(p.getUUID(), cart.card, cart.dest, total);
         if (!paid) {
            p.displayClientMessage(Component.literal("§cPayment failed."), false);
            return false;
         }

         for (ChestShopAddonMod.CartItem item : cart.items) {
            ServerLevel w = source.getServer().getLevel(item.dimension);
            Container chest = findChest(w, item.signPos);
            if (chest == null || !removeStock(chest, item.shop.item, item.quantity)) {
               p.displayClientMessage(Component.literal("§cStock changed during cart checkout."), false);
               return false;
            }

            ItemStack out = new ItemStack(item.shop.item, item.quantity);
            if (!p.getInventory().add(out)) {
               p.drop(out, false);
            }
         }

         ChestShopAddonMod.CartItem first = cart.items.get(0);
         ServerLevel receiptWorld = source.getServer().getLevel(first.dimension);
         List<ChestShopAddonMod.ReceiptLine> lines = new ArrayList<>();

         for (ChestShopAddonMod.CartItem item : cart.items) {
            lines.add(new ChestShopAddonMod.ReceiptLine(item.shop.itemId.toString(), item.quantity, item.price));
         }

         String receiptId = ChestShopAddonMod.Monetary.createElectronicReceipt(
            p.getUUID(),
            cart.dest,
            total,
            cart.currency,
            cart.express ? "EXPRESS_CARD" : "CARD",
            cart.card,
            "Chest-shop cart",
            lines,
            locationText(receiptWorld, first.signPos)
         );
         if (receiptId != null && !receiptId.isBlank()) {
            RECENT_ELECTRONIC_RECEIPTS.put(p.getUUID(), receiptId);
         }

         String fx = ChestShopAddonMod.Monetary.conversionInfoForCurrency(cart.card, cart.currency, total);
         p.displayClientMessage(
            Component.literal(
               "§aCart purchased: §f"
                  + cart.items.size()
                  + " item line(s) §afor §f"
                  + ChestShopAddonMod.Monetary.format(total)
                  + " "
                  + cart.currency
                  + fx
                  + (cart.express ? " §7(Express)" : "")
                  + (receiptId == null ? "" : " §7Receipt: §f" + receiptId)
                  + "§7. Use §f/receipt print§7 to print a physical copy."
            ),
            false
         );
         return true;
      } else {
         p.displayClientMessage(Component.literal("§cYour chest-shop cart is empty."), false);
         return false;
      }
   }

   private static boolean requiresConfirmation(String card, long amount, String shopCurrency) {
      String currency = ChestShopAddonMod.Monetary.cardCurrency(card);
      if (currency == null || currency.isBlank()) {
         currency = shopCurrency;
      }

      long supply = ChestShopAddonMod.Monetary.currencySupply(currency);
      if (supply <= 0L) {
         return false;
      }

      long thresholdAmount = amount;
      long converted = ChestShopAddonMod.Monetary.cardDebitAmountForCurrency(card, shopCurrency, amount);
      if (converted > 0L) {
         thresholdAmount = converted;
      } else if (currency != null && shopCurrency != null && !currency.equalsIgnoreCase(shopCurrency)) {
         return true;
      }

      return thresholdAmount > supply * 1.0E-6;
   }

   public static boolean hasPendingChestPurchase(UUID player) {
      return PENDING_CHEST_PURCHASES.containsKey(player) || PENDING_CART_PURCHASES.containsKey(player);
   }

   public static boolean confirmPendingFor(ServerPlayer p, CommandSourceStack source) {
      if (PENDING_CHEST_PURCHASES.containsKey(p.getUUID())) {
         return confirmPendingChestPurchase(p, source);
      } else {
         return PENDING_CART_PURCHASES.containsKey(p.getUUID()) ? confirmPendingCartPurchase(p, source) : false;
      }
   }

   public static boolean declinePendingFor(UUID player) {
      return PENDING_CHEST_PURCHASES.remove(player) != null || PENDING_CART_PURCHASES.remove(player) != null;
   }

   private static boolean confirmPendingChestPurchase(ServerPlayer p, CommandSourceStack source) {
      ChestShopAddonMod.PendingChestPurchase pending = PENDING_CHEST_PURCHASES.remove(p.getUUID());
      if (pending == null) {
         p.displayClientMessage(Component.literal("§cNo pending chest shop payment."), false);
         return false;
      } else if (pending.expires < System.currentTimeMillis()) {
         p.displayClientMessage(Component.literal("§cPending chest shop payment expired."), false);
         return false;
      } else {
         ServerLevel w = source.getServer().getLevel(pending.dimension);
         if (w == null) {
            p.displayClientMessage(Component.literal("§cShop world is unavailable."), false);
            return false;
         } else {
            ChestShopAddonMod.Validation validation = validate(w, pending.signPos, pending.shop);
            if (!validation.ok()) {
               p.displayClientMessage(Component.literal("§cShop invalid: " + validation.message()), false);
               return false;
            } else {
               return completePurchase(p, w, pending.signPos, pending.shop, pending.dest, pending.card, pending.express);
            }
         }
      }
   }

   private static boolean completePurchase(
      ServerPlayer p, ServerLevel w, BlockPos signPos, ChestShopAddonMod.Shop shop, String dest, String card, boolean express
   ) {
      Container chest = findChest(w, signPos);
      if (chest != null && hasStock(chest, shop.item, shop.amount)) {
         boolean paid = ChestShopAddonMod.Monetary.payFromCard(p.getUUID(), card, dest, shop.price);
         if (!paid) {
            p.displayClientMessage(Component.literal("§cPayment failed."), false);
            return false;
         }

         if (!removeStock(chest, shop.item, shop.amount)) {
            p.displayClientMessage(Component.literal("§cStock changed during purchase."), false);
            return false;
         }

         ItemStack out = new ItemStack(shop.item, shop.amount);
         if (!p.getInventory().add(out)) {
            p.drop(out, false);
         }

         String receiptId = ChestShopAddonMod.Monetary.createElectronicReceipt(
            p.getUUID(),
            dest,
            shop.price,
            shop.currency,
            express ? "EXPRESS_CARD" : "CARD",
            card,
            "Chest-shop purchase",
            List.of(new ChestShopAddonMod.ReceiptLine(shop.itemId.toString(), shop.amount, shop.price)),
            locationText(w, signPos)
         );
         if (receiptId != null && !receiptId.isBlank()) {
            RECENT_ELECTRONIC_RECEIPTS.put(p.getUUID(), receiptId);
         }

         String fx = ChestShopAddonMod.Monetary.conversionInfoForCurrency(card, shop.currency, shop.price);
         p.displayClientMessage(
            Component.literal(
               "§aPurchased §f"
                  + shop.amount
                  + "x "
                  + shortName(shop.itemId)
                  + " §afor §f"
                  + ChestShopAddonMod.Monetary.formatAmount(shop.price, shop.currency)
                  + fx
                  + " §ato §f"
                  + shop.recipient
                  + (express ? " §7(Express)" : "")
                  + (receiptId == null ? "" : " §7Receipt: §f" + receiptId)
                  + "§7. Use §f/receipt print§7 to print a physical copy."
            ),
            false
         );
         return true;
      } else {
         p.displayClientMessage(Component.literal("§cOut of stock."), false);
         return false;
      }
   }

   private static String last4(String card) {
      return card != null && card.length() >= 4 ? card.substring(card.length() - 4) : "????";
   }

   private static String formatTime(long millis) {
      return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z").format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
   }

   private static String locationText(ServerLevel world, BlockPos pos) {
      try {
         if (world != null && pos != null) {
            String line = ViceLocationApi.getReceiptLocationLine(world, pos);
            return line != null && !line.isBlank() ? line : "Unclaimed Territory";
         } else {
            return "Unclaimed Territory";
         }
      } catch (Throwable ignored) {
         return "Unclaimed Territory";
      }
   }

   private static String locationText(BlockPos pos) {
      return "X " + pos.getX() + " Y " + pos.getY() + " Z " + pos.getZ();
   }

   private static String generateReceiptCode() {
      return UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
   }

   private static void dropMerchantReceipt(ServerLevel w, BlockPos signPos, ChestShopAddonMod.Receipt receipt) {
      ItemStack book = createReceiptBook(receipt, true);
      ItemEntity entity = new ItemEntity(w, signPos.getX() + 0.5, signPos.getY() + 0.6, signPos.getZ() + 0.5, book);
      entity.setDefaultPickUpDelay();
      w.addFreshEntity(entity);
   }

   private static ItemStack createReceiptBook(ChestShopAddonMod.Receipt r, boolean merchant) {
      ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
      String title = (merchant ? "Merchant" : "Customer") + " Receipt #" + r.code;
      Component page1 = Component.literal(
         (merchant ? "Merchant Receipt" : "Customer Receipt")
            + "\nReceipt: "
            + r.code
            + "\nTransaction: TX-"
            + r.code
            + "\nTime: "
            + formatTime(r.createdAt)
            + "\nLocation: "
            + locationText(r.shopPos)
      );
      Component page2 = Component.literal("Parties\nSeller: " + r.seller + "\nRecipient Account:\n" + r.recipientAccount + "\nBuyer: " + r.buyer);
      Component page3 = Component.literal(
         "Payment\nMethod: " + r.paymentMethod + "\nCard: ****" + r.cardLast4 + "\nTotal: " + ChestShopAddonMod.Monetary.formatAmount(r.price, r.currency)
      );
      StringBuilder items = new StringBuilder("Items / Tax Data\n");
      if (r.lines != null && !r.lines.isEmpty()) {
         for (ChestShopAddonMod.ReceiptLine line : r.lines) {
            items.append(line.amount())
               .append("x ")
               .append(line.item())
               .append(" - ")
               .append(ChestShopAddonMod.Monetary.formatAmount(line.price(), r.currency))
               .append("\n");
         }
      } else {
         items.append("Item: ").append(r.item).append("\n").append("Quantity: ").append(r.amount).append("\n");
      }

      items.append("Category: Goods\nShop Type: VICE Shops");
      Component page4 = Component.literal(items.toString());
      book.set(
         DataComponents.WRITTEN_BOOK_CONTENT,
         new WrittenBookContent(
            Filterable.passThrough(title),
            "VICE Shops",
            0,
            List.of(Filterable.passThrough(page1), Filterable.passThrough(page2), Filterable.passThrough(page3), Filterable.passThrough(page4)),
            true
         )
      );
      return book;
   }

   private static Container findChest(ServerLevel w, BlockPos signPos) {
      BlockState state = w.getBlockState(signPos);

      try {
         if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction f = (Direction)state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            Container inv = invAt(w, signPos.relative(f.getOpposite()));
            if (inv != null) {
               return inv;
            }
         }
      } catch (Throwable var8) {
      }

      for (Direction d : Direction.values()) {
         Container inv = invAt(w, signPos.relative(d));
         if (inv != null) {
            return inv;
         }
      }

      return null;
   }

   private static Container invAt(ServerLevel w, BlockPos p) {
      return w.getBlockEntity(p) instanceof Container inv ? inv : null;
   }

   private static boolean hasStock(Container inv, Item item, int amount) {
      int count = 0;

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (s.is(item)) {
            count += s.getCount();
         }

         if (count >= amount) {
            return true;
         }
      }

      return false;
   }

   private static boolean removeStock(Container inv, Item item, int amount) {
      if (!hasStock(inv, item, amount)) {
         return false;
      }

      int left = amount;

      for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
         ItemStack s = inv.getItem(i);
         if (s.is(item)) {
            int take = Math.min(left, s.getCount());
            s.shrink(take);
            inv.setItem(i, s);
            left -= take;
         }
      }

      inv.setChanged();
      return left <= 0;
   }

   private static Identifier resolveItem(String raw) {
      raw = raw.trim().toLowerCase(Locale.ROOT);
      Map<String, String> aliases = new HashMap<>();
      aliases.put("melon", "minecraft:melon_slice");
      aliases.put("melon_slice", "minecraft:melon_slice");
      aliases.put("diamond", "minecraft:diamond");
      aliases.put("emerald", "minecraft:emerald");
      aliases.put("bread", "minecraft:bread");
      aliases.put("steak", "minecraft:cooked_beef");
      aliases.put("beef", "minecraft:cooked_beef");
      aliases.put("iron", "minecraft:iron_ingot");
      aliases.put("gold", "minecraft:gold_ingot");
      if (aliases.containsKey(raw)) {
         raw = aliases.get(raw);
      }

      if (!raw.contains(":")) {
         raw = "minecraft:" + raw;
      }

      try {
         return Identifier.parse(raw);
      } catch (Throwable t) {
         return null;
      }
   }

   private static String shortName(Identifier id) {
      return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
   }

   private static int intVal(String s, int def) {
      try {
         return Integer.parseInt(s);
      } catch (Exception e) {
         return def;
      }
   }

   private static String clean(String s) {
      return s == null ? "" : s.replace("§", "").trim();
   }

   private static void msg(ServerPlayer p, boolean ok, String yes, String no) {
      p.displayClientMessage(Component.literal(ok ? yes : no), false);
   }

   static class Cart {
      final String dest;
      final String card;
      final boolean express;
      final String currency;
      final List<ChestShopAddonMod.CartItem> items;
      long updatedAt;

      Cart(String dest, String card, boolean express, String currency, List<ChestShopAddonMod.CartItem> items, long updatedAt) {
         this.dest = dest;
         this.card = card;
         this.express = express;
         this.currency = currency;
         this.items = items;
         this.updatedAt = updatedAt;
      }

      ChestShopAddonMod.Cart copy() {
         return new ChestShopAddonMod.Cart(this.dest, this.card, this.express, this.currency, new ArrayList<>(this.items), this.updatedAt);
      }
   }

   record CartItem(ChestShopAddonMod.Shop shop, ResourceKey<Level> dimension, BlockPos signPos, int quantity, long price) {
   }

   static class Monetary {
      static Object state() throws Exception {
         Class<?> cls = Class.forName("com.leon.viceeconomy.data.MoneyState");
         return cls.getField("INSTANCE").get(null);
      }

      static Object map(String field) throws Exception {
         return state().getClass().getField(field).get(state());
      }

      static String resolvePaymentAccount(String recipient) {
         try {
            Map<?, ?> companies = (Map<?, ?>)map("companies");
            Object c = companies.get(recipient.toUpperCase(Locale.ROOT));
            if (c != null) {
               String acc = strField(c, "defaultAccount");
               if (acc == null || acc.isBlank()) {
                  acc = strField(c, "account");
               }

               return acc;
            }
         } catch (Throwable var5) {
         }

         try {
            Object var6 = FabricLoader.getInstance().getGameInstance();
         } catch (Throwable var4) {
         }

         return recipient;
      }

      static String companyCoreId(String recipient) {
         try {
            Map<?, ?> companies = (Map<?, ?>)map("companies");
            Object c = companies.get(recipient.toUpperCase(Locale.ROOT));
            return c == null ? "-" : strField(c, "coreEntityId");
         } catch (Throwable t) {
            return "-";
         }
      }

      static String accountCurrency(String account) {
         try {
            Map<?, ?> accounts = (Map<?, ?>)map("accounts");
            Object a = accounts.get(account);
            return a == null ? null : strField(a, "currency");
         } catch (Throwable t) {
            return null;
         }
      }

      static boolean currencyExists(String currency) {
         try {
            return ((Map)map("currencies")).containsKey(currency.toUpperCase(Locale.ROOT));
         } catch (Throwable t) {
            return true;
         }
      }

      static String resolveCurrency(String input) {
         try {
            Class<?> resolver = Class.forName("com.leon.viceeconomy.data.MoneyState$CurrencyResolver");
            Object r = resolver.getMethod("resolve", String.class).invoke(null, input);
            boolean ok = (Boolean)r.getClass().getMethod("ok").invoke(r);
            return !ok ? null : (String)r.getClass().getMethod("code").invoke(r);
         } catch (Throwable t) {
            return input == null ? null : input.trim().toUpperCase(Locale.ROOT);
         }
      }

      static String currencySymbol(String currency) {
         try {
            Map<?, ?> currencies = (Map<?, ?>)map("currencies");
            Object c = currencies.get(currency.toUpperCase(Locale.ROOT));
            String symbol = c == null ? null : strField(c, "symbol");
            return symbol != null && !symbol.isBlank() ? symbol : currency;
         } catch (Throwable t) {
            return currency;
         }
      }

      static String formatAmount(long minor, String currency) {
         try {
            Method m = state().getClass().getMethod("formatAmount", long.class, String.class);
            if (m.invoke(null, minor, currency) instanceof String str) {
               return str;
            }
         } catch (Throwable var6) {
         }

         return format(minor) + " " + currency;
      }

      static long parseMinor(String amount) {
         try {
            Method m = state().getClass().getMethod("parseMinor", String.class);
            if (m.invoke(null, amount) instanceof Long l) {
               return l;
            }
         } catch (Throwable var5) {
         }

         try {
            return Long.parseLong(amount.trim()) * 100L;
         } catch (Throwable ignored) {
            return -1L;
         }
      }

      static String format(long minor) {
         try {
            Method m = state().getClass().getMethod("format", long.class);
            if (m.invoke(null, minor) instanceof String str) {
               return str;
            }
         } catch (Throwable var5) {
         }

         long v = Math.abs(minor);
         String out = v / 100L + "." + (v % 100L < 10L ? "0" : "") + v % 100L;
         return minor < 0L ? "-" + out : out;
      }

      static int currencyColor(String currency) {
         try {
            Map<?, ?> currencies = (Map<?, ?>)map("currencies");
            Object c = currencies.get(currency.toUpperCase(Locale.ROOT));
            String color = c == null ? null : strField(c, "color");
            return colorToRgb(color);
         } catch (Throwable t) {
            return 16767053;
         }
      }

      static String heldCard(ServerPlayer p) {
         String name = p.getMainHandItem().getHoverName().getString();
         String id = parseCard(name);
         if (id != null) {
            return id;
         }

         name = p.getOffhandItem().getHoverName().getString();
         return parseCard(name);
      }

      static String parseCard(String name) {
         int idx = name.indexOf("Card ");
         if (idx < 0) {
            return null;
         }

         int start = idx + 5;
         int bar = name.indexOf("|", start);
         return (bar > start ? name.substring(start, bar) : name.substring(start)).trim();
      }

      static String expressCard(UUID player) {
         try {
            return (String)((Map)map("expressCard")).get(player);
         } catch (Throwable t) {
            return null;
         }
      }

      static boolean payFromCard(UUID actor, String card, String dest, long amount) {
         try {
            try {
               Method dm = state().getClass().getMethod("payFromCardDecimal", UUID.class, String.class, String.class, String.class);
               if (dm.invoke(state(), actor, card, dest, format(amount)) instanceof Boolean db) {
                  return db;
               }
            } catch (Throwable var8) {
            }

            Method m = state().getClass().getMethod("payFromCard", UUID.class, String.class, String.class, long.class);
            return m.invoke(state(), actor, card, dest, amount) instanceof Boolean b && b;
         } catch (Throwable t) {
            return false;
         }
      }

      static boolean confirmAnyPayment(ServerPlayer p) {
         try {
            Method m = state().getClass().getMethod("confirmAnyPayment", ServerPlayer.class);
            return m.invoke(state(), p) instanceof Boolean b && b;
         } catch (Throwable t) {
            return false;
         }
      }

      static boolean declinePayment(UUID player) {
         try {
            Method m = state().getClass().getMethod("declinePayment", UUID.class);
            return m.invoke(state(), player) instanceof Boolean b && b;
         } catch (Throwable t) {
            return false;
         }
      }

      static String cardCurrency(String cardId) {
         try {
            try {
               Method m = state().getClass().getMethod("cardDebitCurrency", String.class);
               if (m.invoke(state(), cardId) instanceof String s && !s.isBlank()) {
                  return s;
               }
            } catch (Throwable var5) {
            }

            Object card = ((Map)map("cards")).get(cardId);
            if (card == null) {
               return null;
            }

            String bankCode = strField(card, "bank");
            Object bank = ((Map)map("banks")).get(bankCode);
            if (bank != null) {
               String bankCurrency = strField(bank, "currency");
               if (bankCurrency != null && !bankCurrency.isBlank()) {
                  return bankCurrency;
               }
            }

            String account = strField(card, "account");
            return accountCurrency(account);
         } catch (Throwable t) {
            return null;
         }
      }

      static long cardDebitAmountForCurrency(String cardId, String targetCurrency, long targetAmount) {
         try {
            Method m = state().getClass().getMethod("cardDebitAmountForCurrency", String.class, String.class, long.class);
            Object r = m.invoke(state(), cardId, targetCurrency, targetAmount);
            return r instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(r));
         } catch (Throwable t) {
            return -1L;
         }
      }

      static String conversionInfoForCurrency(String cardId, String targetCurrency, long amount) {
         try {
            Method m = state().getClass().getMethod("cardConversionInfoForCurrency", String.class, String.class, long.class);
            Object r = m.invoke(state(), cardId, targetCurrency, amount);
            return r == null ? "" : String.valueOf(r);
         } catch (Throwable t) {
            return "";
         }
      }

      static long currencySupply(String currency) {
         try {
            Map<?, ?> currencies = (Map<?, ?>)map("currencies");
            Object c = currencies.get(currency.toUpperCase(Locale.ROOT));
            if (c == null) {
               return 0L;
            }

            Object v = c.getClass().getField("supply").get(c);
            return v instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(v));
         } catch (Throwable t) {
            return 0L;
         }
      }

      static String createElectronicReceipt(
         UUID buyer, String merchantAccount, long total, String currency, String method, String card, String reason, List<ChestShopAddonMod.ReceiptLine> lines
      ) {
         return createElectronicReceipt(buyer, merchantAccount, total, currency, method, card, reason, lines, "");
      }

      static String createElectronicReceipt(
         UUID buyer,
         String merchantAccount,
         long total,
         String currency,
         String method,
         String card,
         String reason,
         List<ChestShopAddonMod.ReceiptLine> lines,
         String location
      ) {
         try {
            Class<?> lineCls = Class.forName("com.leon.viceeconomy.data.MoneyState$ReceiptLine");
            Constructor<?> cons = lineCls.getConstructor(String.class, long.class, int.class);
            List<Object> converted = new ArrayList<>();
            if (lines != null) {
               for (ChestShopAddonMod.ReceiptLine l : lines) {
                  converted.add(cons.newInstance(l.item(), l.price(), l.amount()));
               }
            }

            try {
               Method m = state()
                  .getClass()
                  .getMethod(
                     "createReceiptWithLocation",
                     String.class,
                     String.class,
                     long.class,
                     String.class,
                     String.class,
                     String.class,
                     String.class,
                     List.class,
                     String.class,
                     String.class,
                     String.class
                  );
               Object r = m.invoke(state(), buyer.toString(), merchantAccount, total, currency, method, card, reason, converted, null, null, location);
               return r == null ? null : String.valueOf(r);
            } catch (NoSuchMethodException oldVersion) {
               Method m = state()
                  .getClass()
                  .getMethod(
                     "createReceipt",
                     String.class,
                     String.class,
                     long.class,
                     String.class,
                     String.class,
                     String.class,
                     String.class,
                     List.class,
                     String.class,
                     String.class
                  );
               Object r = m.invoke(state(), buyer.toString(), merchantAccount, total, currency, method, card, reason, converted, null, null);
               return r == null ? null : String.valueOf(r);
            }
         } catch (Throwable ignored) {
            return null;
         }
      }

      static ItemStack printElectronicReceipt(UUID actor, String receiptId, boolean merchantCopy) {
         try {
            Method m = state().getClass().getMethod("physicalReceipt", UUID.class, String.class, boolean.class);
            return m.invoke(state(), actor, receiptId, merchantCopy) instanceof ItemStack stack ? stack : ItemStack.EMPTY;
         } catch (Throwable ignored) {
            return ItemStack.EMPTY;
         }
      }

      static boolean hasMobileInternet(ServerPlayer p) {
         try {
            Class<?> c = Class.forName("com.leon.vicemobile.api.MobileInternetApi");

            for (String n : List.of("hasInternet", "canUseInternet", "hasMobileInternet")) {
               try {
                  if (c.getMethod(n, ServerPlayer.class).invoke(null, p) instanceof Boolean b) {
                     return b;
                  }
               } catch (Throwable var6) {
               }
            }
         } catch (Throwable var7) {
         }

         return true;
      }

      static String strField(Object o, String field) throws Exception {
         Object v = o.getClass().getField(field).get(o);
         return v == null ? null : String.valueOf(v);
      }

      static int colorToRgb(String c) {
         if (c == null) {
            return 16767053;
         }

         return switch (c.toLowerCase(Locale.ROOT)) {
            case "blue" -> 3900150;
            case "cyan" -> 440020;
            case "green" -> 2278750;
            case "red" -> 15680580;
            case "purple" -> 11032055;
            case "pink" -> 15485081;
            case "gold", "yellow" -> 16436245;
            case "black" -> 1120295;
            default -> 16767053;
         };
      }
   }

   record PendingCartPurchase(ChestShopAddonMod.Cart cart, long expires) {
   }

   record PendingChestPurchase(
      ChestShopAddonMod.Shop shop, ResourceKey<Level> dimension, BlockPos signPos, String dest, String card, boolean express, long expires
   ) {
   }

   record QueuedSign(ResourceKey<Level> dimension, BlockPos pos) {
   }

   record Receipt(
      String code,
      String buyer,
      String seller,
      String item,
      int amount,
      long price,
      String currency,
      String recipientAccount,
      String paymentMethod,
      String cardLast4,
      BlockPos shopPos,
      long createdAt,
      List<ChestShopAddonMod.ReceiptLine> lines
   ) {
   }

   record ReceiptLine(String item, int amount, long price) {
   }

   record SelectedShop(
      ChestShopAddonMod.Shop shop, ResourceKey<Level> dimension, BlockPos signPos, String dest, String card, boolean express, long expires
   ) {
   }

   record Shop(Identifier itemId, Item item, int amount, String recipient, long price, String currency, boolean cartMode, boolean perPricing) {
   }

   record Validation(boolean ok, String message) {
   }
}
