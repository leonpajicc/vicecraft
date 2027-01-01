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
import net.minecraft.class_124;
import net.minecraft.class_1263;
import net.minecraft.class_1269;
import net.minecraft.class_1542;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_2625;
import net.minecraft.class_2680;
import net.minecraft.class_2741;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.class_5250;
import net.minecraft.class_5321;
import net.minecraft.class_7923;
import net.minecraft.class_8242;
import net.minecraft.class_9262;
import net.minecraft.class_9302;
import net.minecraft.class_9334;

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
               class_2338 pos = hit.method_17777();
               if (world.method_8321(pos) instanceof class_2625 sign) {
                  class_1799 heldForWax = player.method_5998(hand);
                  if (heldForWax.method_31574(class_1802.field_20414)) {
                     if (!world.method_8608()) {
                        QUEUED.add(new ChestShopAddonMod.QueuedSign(world.method_27983(), pos.method_10062()));
                     }

                     return class_1269.field_5811;
                  } else {
                     if (world.method_8608()) {
                        String[] lines = readLines(sign);
                        return (class_1269)(looksLikeShop(lines) ? class_1269.field_5812 : class_1269.field_5811);
                     }

                     class_3218 sw = (class_3218)world;
                     ChestShopAddonMod.Shop shop = readShop(sign);
                     if (shop == null) {
                        String[] lines = readLines(sign);
                        if (looksLikeShop(lines)) {
                           player.method_7353(
                              class_2561.method_43470(
                                 "§cInvalid shop. Old: item / quantity / recipient / price currency. New cart: item / amount or per <amount> / price currency / merchant"
                              ),
                              false
                           );
                           return class_1269.field_5812;
                        } else {
                           return class_1269.field_5811;
                        }
                     } else {
                        ChestShopAddonMod.Validation validation = validate(sw, pos, shop);
                        recolor(sign, sw, pos, shop, validation.ok());
                        if (!validation.ok()) {
                           player.method_7353(class_2561.method_43470("§cShop invalid: " + validation.message()), false);
                           return class_1269.field_5812;
                        }

                        if (player instanceof class_3222 sp) {
                           if (shop.cartMode()) {
                              selectForCart(sp, sw, pos, shop);
                           } else {
                              buy(sp, sw, pos, shop);
                           }
                        }

                        return class_1269.field_5812;
                     }
                  }
               } else {
                  return class_1269.field_5811;
               }
            }
         );
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (!QUEUED.isEmpty()) {
            List<ChestShopAddonMod.QueuedSign> copy = new ArrayList<>(QUEUED);
            QUEUED.clear();

            for (ChestShopAddonMod.QueuedSign q : copy) {
               class_3218 w = server.method_3847(q.dimension);
               if (w != null && w.method_8321(q.pos) instanceof class_2625 sign) {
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

   private static void register(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("shop")
                  .then(
                     class_2170.method_9247("check")
                        .executes(
                           ctx -> {
                              class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                              class_3965 hit = (class_3965)p.method_5745(6.0, 0.0F, false);
                              class_3218 w = ((class_2168)ctx.getSource()).method_9225();
                              if (w.method_8321(hit.method_17777()) instanceof class_2625 sign) {
                                 ChestShopAddonMod.Shop shop = readShop(sign);
                                 if (shop == null) {
                                    p.method_7353(
                                       class_2561.method_43470(
                                          "§cInvalid format. Old: item / quantity / recipient / price currency. New cart: item / amount or per <amount> / price currency / merchant"
                                       ),
                                       false
                                    );
                                    return 0;
                                 } else {
                                    ChestShopAddonMod.Validation v = validate(w, hit.method_17777(), shop);
                                    recolor(sign, w, hit.method_17777(), shop, v.ok());
                                    p.method_7353(class_2561.method_43470(v.ok() ? "§aShop valid and activated." : "§cShop invalid: " + v.message()), false);
                                    return v.ok() ? 1 : 0;
                                 }
                              } else {
                                 p.method_7353(class_2561.method_43470("§cLook at a shop sign."), false);
                                 return 0;
                              }
                           }
                        )
                  ))
               .then(class_2170.method_9247("buy").executes(ctx -> {
                  class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                  class_3965 hit = (class_3965)p.method_5745(6.0, 0.0F, false);
                  class_3218 w = ((class_2168)ctx.getSource()).method_9225();
                  if (w.method_8321(hit.method_17777()) instanceof class_2625 sign) {
                     ChestShopAddonMod.Shop shop = readShop(sign);
                     if (shop == null) {
                        p.method_7353(class_2561.method_43470("§cInvalid format."), false);
                        return 0;
                     } else {
                        ChestShopAddonMod.Validation v = validate(w, hit.method_17777(), shop);
                        recolor(sign, w, hit.method_17777(), shop, v.ok());
                        if (!v.ok()) {
                           p.method_7353(class_2561.method_43470("§cShop invalid: " + v.message()), false);
                           return 0;
                        } else {
                           return buy(p, w, hit.method_17777(), shop) ? 1 : 0;
                        }
                     }
                  } else {
                     p.method_7353(class_2561.method_43470("§cLook at a shop sign."), false);
                     return 0;
                  }
               })))
            .then(
               class_2170.method_9247("debug")
                  .executes(
                     ctx -> {
                        class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                        class_3965 hit = (class_3965)p.method_5745(6.0, 0.0F, false);
                        class_3218 w = ((class_2168)ctx.getSource()).method_9225();
                        if (w.method_8321(hit.method_17777()) instanceof class_2625 sign) {
                           String[] lines = readLines(sign);
                           ChestShopAddonMod.Shop shop = readShop(sign);
                           if (shop == null) {
                              p.method_7353(
                                 class_2561.method_43470(
                                    "§bVICE Shop Debug\n§7parsed sign data: §f" + String.join(" | ", lines) + "\n§cLast error: invalid shop format"
                                 ),
                                 false
                              );
                              return 0;
                           } else {
                              ChestShopAddonMod.Validation v = validate(w, hit.method_17777(), shop);
                              String account = ChestShopAddonMod.Monetary.resolvePaymentAccount(shop.recipient);
                              p.method_7353(
                                 class_2561.method_43470(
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
                                          findChest(w, hit.method_17777()) == null
                                             ? "no chest"
                                             : (hasStock(findChest(w, hit.method_17777()), shop.item, shop.amount) ? "available" : "out")
                                       )
                                       + "\n§7price: §f"
                                       + ChestShopAddonMod.Monetary.formatAmount(shop.price, shop.currency)
                                       + "\n§7VAT status: §f"
                                       + (shop.cartMode ? "cart commercial sale" : "chest shop sale")
                                       + "\n§7location: §f"
                                       + w.method_27983().method_29177()
                                       + " "
                                       + hit.method_17777().method_23854()
                                       + "\n§7last error: §f"
                                       + (v.ok() ? "-" : v.message())
                                 ),
                                 false
                              );
                              return v.ok() ? 1 : 0;
                           }
                        } else {
                           p.method_7353(class_2561.method_43470("§cLook at a shop sign."), false);
                           return 0;
                        }
                     }
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("buy")
               .executes(
                  ctx -> {
                     class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                     ChestShopAddonMod.Cart cart = CARTS.get(p.method_5667());
                     if (cart != null && !cart.items.isEmpty()) {
                        return checkoutCart(p, (class_2168)ctx.getSource()) ? 1 : 0;
                     }

                     p.method_7353(
                        class_2561.method_43470(
                           "§cYour chest-shop cart is empty. Right-click a cart shop sign first, or use §f/buy <amount>§c after selecting one."
                        ),
                        false
                     );
                     return 0;
                  }
               ))
            .then(class_2170.method_9244("amount", IntegerArgumentType.integer(1)).executes(ctx -> {
               class_3222 p = ((class_2168)ctx.getSource()).method_9207();
               int amount = IntegerArgumentType.getInteger(ctx, "amount");
               if (!addSelectedToCart(p, (class_2168)ctx.getSource(), amount)) {
                  return 0;
               } else {
                  return checkoutCart(p, (class_2168)ctx.getSource()) ? 1 : 0;
               }
            }))
      );
      d.register((LiteralArgumentBuilder)class_2170.method_9247("add").then(class_2170.method_9244("amount", IntegerArgumentType.integer(1)).executes(ctx -> {
         class_3222 p = ((class_2168)ctx.getSource()).method_9207();
         int amount = IntegerArgumentType.getInteger(ctx, "amount");
         return addSelectedToCart(p, (class_2168)ctx.getSource(), amount) ? 1 : 0;
      })));
      d.register((LiteralArgumentBuilder)class_2170.method_9247("pay").executes(ctx -> {
         class_3222 p = ((class_2168)ctx.getSource()).method_9207();
         ChestShopAddonMod.PendingChestPurchase pending = PENDING_CHEST_PURCHASES.get(p.method_5667());
         if (pending != null) {
            return confirmPendingChestPurchase(p, (class_2168)ctx.getSource()) ? 1 : 0;
         }

         ChestShopAddonMod.PendingCartPurchase pendingCart = PENDING_CART_PURCHASES.get(p.method_5667());
         if (pendingCart != null) {
            return confirmPendingCartPurchase(p, (class_2168)ctx.getSource()) ? 1 : 0;
         }

         boolean ok = ChestShopAddonMod.Monetary.confirmAnyPayment(p);
         msg(p, ok, "§aPayment confirmed.", "§cNo pending payment or payment failed.");
         return ok ? 1 : 0;
      }));
      d.register((LiteralArgumentBuilder)class_2170.method_9247("decline").executes(ctx -> {
         class_3222 p = ((class_2168)ctx.getSource()).method_9207();
         ChestShopAddonMod.PendingChestPurchase pending = PENDING_CHEST_PURCHASES.remove(p.method_5667());
         if (pending != null) {
            p.method_7353(class_2561.method_43470("§eChest shop payment declined."), false);
            return 1;
         } else {
            ChestShopAddonMod.PendingCartPurchase pendingCart = PENDING_CART_PURCHASES.remove(p.method_5667());
            if (pendingCart != null) {
               p.method_7353(class_2561.method_43470("§eChest shop cart payment declined."), false);
               return 1;
            } else {
               ChestShopAddonMod.Cart cart = CARTS.remove(p.method_5667());
               SELECTED_SHOPS.remove(p.method_5667());
               if (cart != null && !cart.items.isEmpty()) {
                  p.method_7353(class_2561.method_43470("§eChest shop cart cleared."), false);
                  return 1;
               } else {
                  boolean ok = ChestShopAddonMod.Monetary.declinePayment(p.method_5667());
                  msg(p, ok, "§ePayment declined.", "§cNo pending payment.");
                  return ok ? 1 : 0;
               }
            }
         }
      }));
      d.register((LiteralArgumentBuilder)class_2170.method_9247("shop").then(class_2170.method_9247("receipt").executes(ctx -> {
         class_3222 p = ((class_2168)ctx.getSource()).method_9207();
         String id = RECENT_ELECTRONIC_RECEIPTS.get(p.method_5667());
         if (id != null && !id.isBlank()) {
            class_1799 copy = ChestShopAddonMod.Monetary.printElectronicReceipt(p.method_5667(), id, false);
            if (copy != null && !copy.method_7960()) {
               if (!p.method_31548().method_7394(copy)) {
                  p.method_7328(copy, false);
               }

               p.method_7353(class_2561.method_43470("§aPhysical copy printed for receipt §f" + id + "§a."), false);
               return 1;
            } else {
               p.method_7353(class_2561.method_43470("§cCould not print that receipt. Use /receipt print " + id + "."), false);
               return 0;
            }
         } else {
            p.method_7353(class_2561.method_43470("§cNo recent chest-shop electronic receipt available. Use /receipts to list all receipts."), false);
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

   private static ChestShopAddonMod.Shop readShop(class_2625 sign) {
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

         class_2960 id = resolveItem(itemName);
         if (id == null) {
            return null;
         }

         class_1792 item = (class_1792)class_7923.field_41178.method_63535(id);
         return item == class_1802.field_8162 ? null : new ChestShopAddonMod.Shop(id, item, amount, recipient, price, currency, false, false);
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

         class_2960 id = resolveItem(itemName);
         if (id == null) {
            return null;
         }

         class_1792 item = (class_1792)class_7923.field_41178.method_63535(id);
         return item == class_1802.field_8162 ? null : new ChestShopAddonMod.Shop(id, item, amount, recipient, price, currency, true, per);
      } else {
         return null;
      }
   }

   private static int parsePerAmount(String s) {
      s = s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
      return !s.matches("per\\s+[0-9]+") ? -1 : intVal(s.replaceFirst("per\\s+", "").trim(), -1);
   }

   private static String[] readLines(class_2625 sign) {
      try {
         class_8242 front = sign.method_49853();
         String[] out = new String[4];

         for (int i = 0; i < 4; i++) {
            out[i] = front.method_49859(i, false).getString();
         }

         return out;
      } catch (Throwable t) {
         return new String[]{"", "", "", ""};
      }
   }

   private static void recolor(class_2625 sign, class_3218 world, class_2338 pos, ChestShopAddonMod.Shop shop, boolean ok) {
      try {
         class_8242 front = sign.method_49853();
         front = front.method_49857(0, class_2561.method_43470(shortName(shop.itemId)).method_27692(ok ? class_124.field_1068 : class_124.field_1061));
         front = front.method_49857(
            1,
            class_2561.method_43470(shop.perPricing() ? "per " + shop.amount : String.valueOf(shop.amount))
               .method_27692(ok ? class_124.field_1068 : class_124.field_1061)
         );
         class_5250 price = class_2561.method_43470(ChestShopAddonMod.Monetary.format(shop.price))
            .method_27692(ok ? class_124.field_1078 : class_124.field_1061)
            .method_10852(class_2561.method_43470(" "));
         price.method_10852(
            class_2561.method_43470(ChestShopAddonMod.Monetary.currencySymbol(shop.currency))
               .method_10862(class_2583.field_24360.method_36139(ChestShopAddonMod.Monetary.currencyColor(shop.currency)))
         );
         if (shop.cartMode()) {
            front = front.method_49857(2, price);
            front = front.method_49857(3, class_2561.method_43470(shop.recipient).method_27692(ok ? class_124.field_1068 : class_124.field_1061));
         } else {
            front = front.method_49857(2, class_2561.method_43470(shop.recipient).method_27692(ok ? class_124.field_1068 : class_124.field_1061));
            front = front.method_49857(3, price);
         }

         sign.method_49840(front, true);
         sign.method_5431();
         world.method_14178().method_14128(pos);
      } catch (Throwable var7) {
      }
   }

   private static ChestShopAddonMod.Validation validate(class_3218 w, class_2338 signPos, ChestShopAddonMod.Shop shop) {
      class_1263 chest = findChest(w, signPos);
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

   private static String shopLicenseProblem(String merchantAccount, String merchantRef, class_3218 world, class_2338 signPos) {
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

   private static boolean shopLicensesRequired(class_3218 world, class_2338 pos) {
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

   private static boolean buy(class_3222 p, class_3218 w, class_2338 signPos, ChestShopAddonMod.Shop shop) {
      class_1263 chest = findChest(w, signPos);
      if (chest != null && hasStock(chest, shop.item, shop.amount)) {
         String dest = ChestShopAddonMod.Monetary.resolvePaymentAccount(shop.recipient);
         if (dest == null) {
            p.method_7353(class_2561.method_43470("§cRecipient has no payment account."), false);
            return false;
         }

         String card = ChestShopAddonMod.Monetary.heldCard(p);
         boolean express = false;
         if (card == null) {
            card = ChestShopAddonMod.Monetary.expressCard(p.method_5667());
            express = true;
         }

         if (card == null) {
            p.method_7353(class_2561.method_43470("§cHold a card or set an express card."), false);
            return false;
         }

         if (express && !ChestShopAddonMod.Monetary.hasMobileInternet(p)) {
            p.method_7353(class_2561.method_43470("§cExpress payment requires mobile internet."), false);
            return false;
         }

         if (!requiresConfirmation(card, shop.price, shop.currency)) {
            return completePurchase(p, w, signPos, shop, dest, card, express);
         }

         PENDING_CHEST_PURCHASES.put(
            p.method_5667(),
            new ChestShopAddonMod.PendingChestPurchase(
               shop, w.method_27983(), signPos.method_10062(), dest, card, express, System.currentTimeMillis() + 120000L
            )
         );
         String thresholdCurrency = ChestShopAddonMod.Monetary.cardCurrency(card);
         if (thresholdCurrency == null || thresholdCurrency.isBlank()) {
            thresholdCurrency = shop.currency;
         }

         long supply = ChestShopAddonMod.Monetary.currencySupply(thresholdCurrency);
         long threshold = Math.max(1L, (long)Math.floor(supply * 1.0E-6));
         String fx = ChestShopAddonMod.Monetary.conversionInfoForCurrency(card, shop.currency, shop.price);
         p.method_7353(
            class_2561.method_43470(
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
         p.method_7353(class_2561.method_43470("§cOut of stock."), false);
         return false;
      }
   }

   private static void selectForCart(class_3222 p, class_3218 w, class_2338 signPos, ChestShopAddonMod.Shop shop) {
      ChestShopAddonMod.Validation validation = validate(w, signPos, shop);
      if (!validation.ok()) {
         p.method_7353(class_2561.method_43470("§cShop invalid: " + validation.message()), false);
      } else {
         String dest = ChestShopAddonMod.Monetary.resolvePaymentAccount(shop.recipient);
         if (dest == null) {
            p.method_7353(class_2561.method_43470("§cRecipient has no payment account."), false);
         } else {
            String card = ChestShopAddonMod.Monetary.heldCard(p);
            boolean express = false;
            if (card == null) {
               card = ChestShopAddonMod.Monetary.expressCard(p.method_5667());
               express = true;
            }

            if (card == null) {
               p.method_7353(class_2561.method_43470("§cHold a card or set an express card before selecting cart shop items."), false);
            } else if (express && !ChestShopAddonMod.Monetary.hasMobileInternet(p)) {
               p.method_7353(class_2561.method_43470("§cExpress payment requires mobile internet."), false);
            } else {
               ChestShopAddonMod.Cart cart = CARTS.get(p.method_5667());
               if (cart != null && !cart.items.isEmpty()) {
                  if (!Objects.equals(cart.card, card) || cart.express != express) {
                     p.method_7353(
                        class_2561.method_43470(
                           "§cThis cart was started with another payment method. Checkout with §f/buy§c or cancel with §f/decline§c before using a different card."
                        ),
                        false
                     );
                     return;
                  }

                  if (!Objects.equals(cart.dest, dest) || !cart.currency.equalsIgnoreCase(shop.currency)) {
                     p.method_7353(
                        class_2561.method_43470("§cA single cart currently has to use the same merchant account and currency for one clean receipt."), false
                     );
                     return;
                  }
               }

               SELECTED_SHOPS.put(
                  p.method_5667(),
                  new ChestShopAddonMod.SelectedShop(shop, w.method_27983(), signPos.method_10062(), dest, card, express, System.currentTimeMillis() + 120000L)
               );
               p.method_7353(
                  class_2561.method_43470(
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

   private static boolean addSelectedToCart(class_3222 p, class_2168 source, int quantity) {
      ChestShopAddonMod.SelectedShop selected = SELECTED_SHOPS.get(p.method_5667());
      if (selected != null && selected.expires >= System.currentTimeMillis()) {
         class_3218 w = source.method_9211().method_3847(selected.dimension);
         if (w == null) {
            p.method_7353(class_2561.method_43470("§cShop world is unavailable."), false);
            return false;
         } else {
            ChestShopAddonMod.Validation validation = validate(w, selected.signPos, selected.shop);
            if (!validation.ok()) {
               p.method_7353(class_2561.method_43470("§cShop invalid: " + validation.message()), false);
               return false;
            } else if (!hasStock(Objects.requireNonNull(findChest(w, selected.signPos)), selected.shop.item, quantity)) {
               p.method_7353(class_2561.method_43470("§cNot enough stock for " + quantity + "x " + shortName(selected.shop.itemId) + "."), false);
               return false;
            } else {
               long linePrice = calculatePrice(selected.shop, quantity);
               ChestShopAddonMod.Cart cart = CARTS.computeIfAbsent(
                  p.method_5667(),
                  u -> new ChestShopAddonMod.Cart(
                     selected.dest, selected.card, selected.express, selected.shop.currency, new ArrayList<>(), System.currentTimeMillis()
                  )
               );
               if (!Objects.equals(cart.card, selected.card) || cart.express != selected.express) {
                  p.method_7353(class_2561.method_43470("§cThis cart was started with another payment method. Checkout or decline it first."), false);
                  return false;
               } else if (Objects.equals(cart.dest, selected.dest) && cart.currency.equalsIgnoreCase(selected.shop.currency)) {
                  cart.items.add(new ChestShopAddonMod.CartItem(selected.shop, selected.dimension, selected.signPos, quantity, linePrice));
                  cart.updatedAt = System.currentTimeMillis();
                  p.method_7353(
                     class_2561.method_43470(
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
                  p.method_7353(class_2561.method_43470("§cA single cart currently has to use the same merchant account and currency."), false);
                  return false;
               }
            }
         }
      } else {
         p.method_7353(class_2561.method_43470("§cNo selected chest-shop item. Right-click a cart shop sign first."), false);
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

   private static boolean checkoutCart(class_3222 p, class_2168 source) {
      ChestShopAddonMod.Cart cart = CARTS.get(p.method_5667());
      if (cart != null && !cart.items.isEmpty()) {
         long total = cartTotal(cart);
         if (!requiresConfirmation(cart.card, total, cart.currency)) {
            CARTS.remove(p.method_5667());
            return completeCartPurchase(p, source, cart);
         }

         PENDING_CART_PURCHASES.put(p.method_5667(), new ChestShopAddonMod.PendingCartPurchase(cart.copy(), System.currentTimeMillis() + 120000L));
         CARTS.remove(p.method_5667());
         String thresholdCurrency = ChestShopAddonMod.Monetary.cardCurrency(cart.card);
         if (thresholdCurrency == null || thresholdCurrency.isBlank()) {
            thresholdCurrency = cart.currency;
         }

         long supply = ChestShopAddonMod.Monetary.currencySupply(thresholdCurrency);
         long threshold = Math.max(1L, (long)Math.floor(supply * 1.0E-6));
         String fx = ChestShopAddonMod.Monetary.conversionInfoForCurrency(cart.card, cart.currency, total);
         p.method_7353(
            class_2561.method_43470(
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
         p.method_7353(class_2561.method_43470("§cYour chest-shop cart is empty."), false);
         return false;
      }
   }

   private static boolean confirmPendingCartPurchase(class_3222 p, class_2168 source) {
      ChestShopAddonMod.PendingCartPurchase pending = PENDING_CART_PURCHASES.remove(p.method_5667());
      if (pending == null) {
         p.method_7353(class_2561.method_43470("§cNo pending chest shop cart payment."), false);
         return false;
      } else if (pending.expires < System.currentTimeMillis()) {
         p.method_7353(class_2561.method_43470("§cPending chest shop cart payment expired."), false);
         return false;
      } else {
         return completeCartPurchase(p, source, pending.cart);
      }
   }

   private static boolean completeCartPurchase(class_3222 p, class_2168 source, ChestShopAddonMod.Cart cart) {
      if (cart != null && !cart.items.isEmpty()) {
         for (ChestShopAddonMod.CartItem item : cart.items) {
            class_3218 w = source.method_9211().method_3847(item.dimension);
            if (w == null) {
               p.method_7353(class_2561.method_43470("§cA shop world is unavailable."), false);
               return false;
            }

            ChestShopAddonMod.Validation validation = validate(w, item.signPos, item.shop);
            if (!validation.ok()) {
               p.method_7353(class_2561.method_43470("§cShop invalid: " + validation.message()), false);
               return false;
            }

            class_1263 chest = findChest(w, item.signPos);
            if (chest == null || !hasStock(chest, item.shop.item, item.quantity)) {
               p.method_7353(class_2561.method_43470("§cOut of stock: " + shortName(item.shop.itemId)), false);
               return false;
            }
         }

         long total = cartTotal(cart);
         boolean paid = ChestShopAddonMod.Monetary.payFromCard(p.method_5667(), cart.card, cart.dest, total);
         if (!paid) {
            p.method_7353(class_2561.method_43470("§cPayment failed."), false);
            return false;
         }

         for (ChestShopAddonMod.CartItem item : cart.items) {
            class_3218 w = source.method_9211().method_3847(item.dimension);
            class_1263 chest = findChest(w, item.signPos);
            if (chest == null || !removeStock(chest, item.shop.item, item.quantity)) {
               p.method_7353(class_2561.method_43470("§cStock changed during cart checkout."), false);
               return false;
            }

            class_1799 out = new class_1799(item.shop.item, item.quantity);
            if (!p.method_31548().method_7394(out)) {
               p.method_7328(out, false);
            }
         }

         ChestShopAddonMod.CartItem first = cart.items.get(0);
         class_3218 receiptWorld = source.method_9211().method_3847(first.dimension);
         List<ChestShopAddonMod.ReceiptLine> lines = new ArrayList<>();

         for (ChestShopAddonMod.CartItem item : cart.items) {
            lines.add(new ChestShopAddonMod.ReceiptLine(item.shop.itemId.toString(), item.quantity, item.price));
         }

         String receiptId = ChestShopAddonMod.Monetary.createElectronicReceipt(
            p.method_5667(),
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
            RECENT_ELECTRONIC_RECEIPTS.put(p.method_5667(), receiptId);
         }

         String fx = ChestShopAddonMod.Monetary.conversionInfoForCurrency(cart.card, cart.currency, total);
         p.method_7353(
            class_2561.method_43470(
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
         p.method_7353(class_2561.method_43470("§cYour chest-shop cart is empty."), false);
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

   public static boolean confirmPendingFor(class_3222 p, class_2168 source) {
      if (PENDING_CHEST_PURCHASES.containsKey(p.method_5667())) {
         return confirmPendingChestPurchase(p, source);
      } else {
         return PENDING_CART_PURCHASES.containsKey(p.method_5667()) ? confirmPendingCartPurchase(p, source) : false;
      }
   }

   public static boolean declinePendingFor(UUID player) {
      return PENDING_CHEST_PURCHASES.remove(player) != null || PENDING_CART_PURCHASES.remove(player) != null;
   }

   private static boolean confirmPendingChestPurchase(class_3222 p, class_2168 source) {
      ChestShopAddonMod.PendingChestPurchase pending = PENDING_CHEST_PURCHASES.remove(p.method_5667());
      if (pending == null) {
         p.method_7353(class_2561.method_43470("§cNo pending chest shop payment."), false);
         return false;
      } else if (pending.expires < System.currentTimeMillis()) {
         p.method_7353(class_2561.method_43470("§cPending chest shop payment expired."), false);
         return false;
      } else {
         class_3218 w = source.method_9211().method_3847(pending.dimension);
         if (w == null) {
            p.method_7353(class_2561.method_43470("§cShop world is unavailable."), false);
            return false;
         } else {
            ChestShopAddonMod.Validation validation = validate(w, pending.signPos, pending.shop);
            if (!validation.ok()) {
               p.method_7353(class_2561.method_43470("§cShop invalid: " + validation.message()), false);
               return false;
            } else {
               return completePurchase(p, w, pending.signPos, pending.shop, pending.dest, pending.card, pending.express);
            }
         }
      }
   }

   private static boolean completePurchase(
      class_3222 p, class_3218 w, class_2338 signPos, ChestShopAddonMod.Shop shop, String dest, String card, boolean express
   ) {
      class_1263 chest = findChest(w, signPos);
      if (chest != null && hasStock(chest, shop.item, shop.amount)) {
         boolean paid = ChestShopAddonMod.Monetary.payFromCard(p.method_5667(), card, dest, shop.price);
         if (!paid) {
            p.method_7353(class_2561.method_43470("§cPayment failed."), false);
            return false;
         }

         if (!removeStock(chest, shop.item, shop.amount)) {
            p.method_7353(class_2561.method_43470("§cStock changed during purchase."), false);
            return false;
         }

         class_1799 out = new class_1799(shop.item, shop.amount);
         if (!p.method_31548().method_7394(out)) {
            p.method_7328(out, false);
         }

         String receiptId = ChestShopAddonMod.Monetary.createElectronicReceipt(
            p.method_5667(),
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
            RECENT_ELECTRONIC_RECEIPTS.put(p.method_5667(), receiptId);
         }

         String fx = ChestShopAddonMod.Monetary.conversionInfoForCurrency(card, shop.currency, shop.price);
         p.method_7353(
            class_2561.method_43470(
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
         p.method_7353(class_2561.method_43470("§cOut of stock."), false);
         return false;
      }
   }

   private static String last4(String card) {
      return card != null && card.length() >= 4 ? card.substring(card.length() - 4) : "????";
   }

   private static String formatTime(long millis) {
      return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z").format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
   }

   private static String locationText(class_3218 world, class_2338 pos) {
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

   private static String locationText(class_2338 pos) {
      return "X " + pos.method_10263() + " Y " + pos.method_10264() + " Z " + pos.method_10260();
   }

   private static String generateReceiptCode() {
      return UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
   }

   private static void dropMerchantReceipt(class_3218 w, class_2338 signPos, ChestShopAddonMod.Receipt receipt) {
      class_1799 book = createReceiptBook(receipt, true);
      class_1542 entity = new class_1542(w, signPos.method_10263() + 0.5, signPos.method_10264() + 0.6, signPos.method_10260() + 0.5, book);
      entity.method_6988();
      w.method_8649(entity);
   }

   private static class_1799 createReceiptBook(ChestShopAddonMod.Receipt r, boolean merchant) {
      class_1799 book = new class_1799(class_1802.field_8360);
      String title = (merchant ? "Merchant" : "Customer") + " Receipt #" + r.code;
      class_2561 page1 = class_2561.method_43470(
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
      class_2561 page2 = class_2561.method_43470("Parties\nSeller: " + r.seller + "\nRecipient Account:\n" + r.recipientAccount + "\nBuyer: " + r.buyer);
      class_2561 page3 = class_2561.method_43470(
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
      class_2561 page4 = class_2561.method_43470(items.toString());
      book.method_57379(
         class_9334.field_49606,
         new class_9302(
            class_9262.method_57137(title),
            "VICE Shops",
            0,
            List.of(class_9262.method_57137(page1), class_9262.method_57137(page2), class_9262.method_57137(page3), class_9262.method_57137(page4)),
            true
         )
      );
      return book;
   }

   private static class_1263 findChest(class_3218 w, class_2338 signPos) {
      class_2680 state = w.method_8320(signPos);

      try {
         if (state.method_28498(class_2741.field_12481)) {
            class_2350 f = (class_2350)state.method_11654(class_2741.field_12481);
            class_1263 inv = invAt(w, signPos.method_10093(f.method_10153()));
            if (inv != null) {
               return inv;
            }
         }
      } catch (Throwable var8) {
      }

      for (class_2350 d : class_2350.values()) {
         class_1263 inv = invAt(w, signPos.method_10093(d));
         if (inv != null) {
            return inv;
         }
      }

      return null;
   }

   private static class_1263 invAt(class_3218 w, class_2338 p) {
      return w.method_8321(p) instanceof class_1263 inv ? inv : null;
   }

   private static boolean hasStock(class_1263 inv, class_1792 item, int amount) {
      int count = 0;

      for (int i = 0; i < inv.method_5439(); i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(item)) {
            count += s.method_7947();
         }

         if (count >= amount) {
            return true;
         }
      }

      return false;
   }

   private static boolean removeStock(class_1263 inv, class_1792 item, int amount) {
      if (!hasStock(inv, item, amount)) {
         return false;
      }

      int left = amount;

      for (int i = 0; i < inv.method_5439() && left > 0; i++) {
         class_1799 s = inv.method_5438(i);
         if (s.method_31574(item)) {
            int take = Math.min(left, s.method_7947());
            s.method_7934(take);
            inv.method_5447(i, s);
            left -= take;
         }
      }

      inv.method_5431();
      return left <= 0;
   }

   private static class_2960 resolveItem(String raw) {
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
         return class_2960.method_60654(raw);
      } catch (Throwable t) {
         return null;
      }
   }

   private static String shortName(class_2960 id) {
      return id.method_12836().equals("minecraft") ? id.method_12832() : id.toString();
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

   private static void msg(class_3222 p, boolean ok, String yes, String no) {
      p.method_7353(class_2561.method_43470(ok ? yes : no), false);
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

   record CartItem(ChestShopAddonMod.Shop shop, class_5321<class_1937> dimension, class_2338 signPos, int quantity, long price) {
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

      static String heldCard(class_3222 p) {
         String name = p.method_6047().method_7964().getString();
         String id = parseCard(name);
         if (id != null) {
            return id;
         }

         name = p.method_6079().method_7964().getString();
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

      static boolean confirmAnyPayment(class_3222 p) {
         try {
            Method m = state().getClass().getMethod("confirmAnyPayment", class_3222.class);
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

      static class_1799 printElectronicReceipt(UUID actor, String receiptId, boolean merchantCopy) {
         try {
            Method m = state().getClass().getMethod("physicalReceipt", UUID.class, String.class, boolean.class);
            return m.invoke(state(), actor, receiptId, merchantCopy) instanceof class_1799 stack ? stack : class_1799.field_8037;
         } catch (Throwable ignored) {
            return class_1799.field_8037;
         }
      }

      static boolean hasMobileInternet(class_3222 p) {
         try {
            Class<?> c = Class.forName("com.leon.vicemobile.api.MobileInternetApi");

            for (String n : List.of("hasInternet", "canUseInternet", "hasMobileInternet")) {
               try {
                  if (c.getMethod(n, class_3222.class).invoke(null, p) instanceof Boolean b) {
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
      ChestShopAddonMod.Shop shop, class_5321<class_1937> dimension, class_2338 signPos, String dest, String card, boolean express, long expires
   ) {
   }

   record QueuedSign(class_5321<class_1937> dimension, class_2338 pos) {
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
      class_2338 shopPos,
      long createdAt,
      List<ChestShopAddonMod.ReceiptLine> lines
   ) {
   }

   record ReceiptLine(String item, int amount, long price) {
   }

   record SelectedShop(
      ChestShopAddonMod.Shop shop, class_5321<class_1937> dimension, class_2338 signPos, String dest, String card, boolean express, long expires
   ) {
   }

   record Shop(class_2960 itemId, class_1792 item, int amount, String recipient, long price, String currency, boolean cartMode, boolean perPricing) {
   }

   record Validation(boolean ok, String message) {
   }
}
