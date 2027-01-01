package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.vicejustice.JusticeState;
import com.leon.vicemobile.data.MobileState;
import com.leon.viceproperty.PropertyState;
import com.leon.vicestock.StockState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

public final class ViceDisplayApi {
   private ViceDisplayApi() {
   }

   public static ViceDisplayApi.DisplayRef missing(String type, String id) {
      return new ViceDisplayApi.DisplayRef(id, id == null ? "Unknown" : id, type, id, id, false);
   }

   public static String label(String type, String id) {
      return resolve(type, id).visible();
   }

   public static String labelRef(String type, String id) {
      ViceDisplayApi.DisplayRef r = resolve(type, id);
      return r.visible() + (r.found ? " §8(" + r.commandRef + ")" : "");
   }

   public static ViceDisplayApi.DisplayRef resolveAuto(String query) {
      if (query != null && !query.isBlank()) {
         String q = query.trim();
         if (q.contains(":")) {
            String[] p = q.split(":", 2);
            return resolve(p[0], p[1]);
         }

         for (String t : List.of(
            "institution",
            "jurisdiction",
            "company",
            "bank",
            "account",
            "currency",
            "receipt",
            "tax_notice",
            "mobile_operator",
            "mobile_plan",
            "sim",
            "property",
            "justice_case",
            "facility",
            "law",
            "exchange",
            "stock",
            "portfolio",
            "broker_account",
            "document",
            "territory",
            "item"
         )) {
            ViceDisplayApi.DisplayRef r = resolve(t, q);
            if (r.found) {
               return r;
            }
         }

         return missing("unknown", q);
      } else {
         return missing("unknown", query);
      }
   }

   public static ViceDisplayApi.DisplayRef resolve(String type, String id) {
      if (id != null && !id.isBlank() && !"null".equalsIgnoreCase(id) && !"-".equals(id)) {
         String t = type == null ? "unknown" : type.toLowerCase(Locale.ROOT).replace('-', '_');
         String key = id.trim();

         try {
            switch (t) {
               case "owner":
               case "owner_ref":
                  return resolveOwner(key);
               case "institution":
               case "authority":
                  ViceCoreState.Institution i = ViceCoreState.INSTANCE.institutions.get(key);
                  if (i == null) {
                     i = ViceCoreState.INSTANCE.findInstitutionByDisplayOrAlias(key, Set.of());
                  }

                  if (i != null) {
                     return ref(i.id, safe(i.displayName, i.id), t, i.id);
                  }
                  break;
               case "jurisdiction":
               case "state":
               case "country":
               case "subdivision":
                  ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(key);
                  if (j == null) {
                     j = ViceCoreState.INSTANCE.jurisdictions.get(key);
                  }

                  if (j != null) {
                     return ref(j.id, safe(j.name, j.id), t, j.id);
                  }
                  break;
               case "territory":
                  ViceCoreState.Territory vx = ViceCoreState.INSTANCE.territories.get(key);
                  if (vx != null) {
                     return ref(vx.id, safe(vx.name, vx.id), t, vx.id);
                  }
                  break;
               case "document":
                  ViceCoreState.DocumentRecord v = ViceCoreState.INSTANCE.documents.get(key);
                  if (v != null) {
                     return ref(v.id, safe(v.title, v.id), t, v.id);
                  }
                  break;
               case "company":
                  ViceCoreState.Institution core = ViceCompanyService.findCompany(key);
                  if (core != null) {
                     return ref(core.id, safe(core.displayName, core.id), t, core.id);
                  }

                  MoneyState.Company cxxx = MoneyState.INSTANCE.findCompany(key);
                  if (cxxx != null) {
                     return ref(
                        cxxx.coreEntityId != null && !cxxx.coreEntityId.isBlank() ? cxxx.coreEntityId : cxxx.name,
                        safe(cxxx.name, key),
                        t,
                        cxxx.coreEntityId != null && !cxxx.coreEntityId.isBlank() ? cxxx.coreEntityId : cxxx.name
                     );
                  }
                  break;
               case "bank":
                  MoneyState.Bank bx = MoneyState.INSTANCE.banks.get(key.toUpperCase(Locale.ROOT));
                  if (bx != null) {
                     return ref(bx.bankCode, safe(bx.name, bx.bankCode), t, bx.bankCode);
                  }
                  break;
               case "account":
               case "bank_account":
                  MoneyState.Account a = MoneyState.INSTANCE.accounts.get(key);
                  if (a != null) {
                     return ref(a.id, "Account " + a.id + " / " + label("owner", a.owner), t, a.id);
                  }
                  break;
               case "currency":
                  MoneyState.Currency cxx = MoneyState.INSTANCE.currencies.get(key.toUpperCase(Locale.ROOT));
                  if (cxx != null) {
                     return ref(cxx.code, safe(cxx.name, cxx.code), t, cxx.code);
                  }
                  break;
               case "card":
                  MoneyState.Card cx = MoneyState.INSTANCE.cards.get(key);
                  if (cx != null) {
                     return ref(cx.id, "Card " + cx.id, t, cx.id);
                  }
                  break;
               case "receipt":
                  MoneyState.Receipt rx = MoneyState.INSTANCE.receipts.get(key.toUpperCase(Locale.ROOT));
                  if (rx != null) {
                     return ref(rx.id, "Receipt " + rx.id, t, rx.id);
                  }
                  break;
               case "receipt_book":
                  MoneyState.ReceiptBook r = MoneyState.INSTANCE.receiptBooks.get(key.toUpperCase(Locale.ROOT));
                  if (r != null) {
                     return ref(r.id, "Receipt Book " + r.id, t, r.id);
                  }
                  break;
               case "mobile_operator":
                  MobileState.Operator o = MobileState.INSTANCE.operators.get(key);
                  if (o != null) {
                     return ref(o.name, safe(o.displayName, o.name), t, o.name);
                  }
                  break;
               case "mobile_plan":
               case "plan":
                  MobileState.Plan pxx = MobileState.INSTANCE.plans.get(key);
                  if (pxx != null) {
                     return ref(key, safe(pxx.name, key), t, key);
                  }
                  break;
               case "sim":
               case "sim_number":
                  MobileState.Sim s = MobileState.INSTANCE.simsByNumber.get(key);
                  if (s != null) {
                     return ref(s.number, "SIM " + s.number, t, s.number);
                  }
                  break;
               case "property":
                  PropertyState.PropertyRecord px = PropertyState.INSTANCE.properties.get(key);
                  if (px != null) {
                     return ref(px.id, safe(px.propertyNumber, px.id), t, px.id);
                  }
                  break;
               case "justice_case":
                  JusticeState.JusticeCase c = JusticeState.INSTANCE.cases.get(key);
                  if (c != null) {
                     return ref(c.id, safe(c.title, c.id), t, c.id);
                  }
                  break;
               case "facility":
                  JusticeState.DetentionFacility f = JusticeState.INSTANCE.facilities.get(key);
                  if (f != null) {
                     return ref(f.id, safe(f.name, f.id), t, f.id);
                  }
                  break;
               case "law":
                  JusticeState.LawRule l = JusticeState.INSTANCE.laws.get(key);
                  if (l != null) {
                     return ref(l.id, safe(l.title, l.id), t, l.id);
                  }
                  break;
               case "tax_notice":
               case "notice":
                  return missing(t, key);
               case "exchange":
               case "stock_exchange":
                  StockState.Exchange e = StockState.INSTANCE.exchanges.get(key.toUpperCase(Locale.ROOT));
                  if (e != null) {
                     return ref(e.code, safe(e.displayName, e.code), t, e.code);
                  }
                  break;
               case "stock":
               case "security":
               case "ticker":
                  StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(key);
                  if (sec != null) {
                     return ref(sec.ticker, safe(sec.displayName, sec.ticker), t, sec.ticker);
                  }
                  break;
               case "portfolio":
                  StockState.Portfolio p = StockState.INSTANCE.portfolios.get(key);
                  if (p != null) {
                     return ref(p.id, safe(p.displayName, p.id), t, p.id);
                  }
                  break;
               case "broker_account":
                  StockState.BrokerAccount b = StockState.INSTANCE.brokerAccounts.get(key);
                  if (b != null) {
                     return ref(b.id, "Broker Account " + b.id, t, b.id);
                  }
                  break;
               case "item":
               case "minecraft_item":
                  Identifier iid = Identifier.tryParse(key);
                  if (iid != null && BuiltInRegistries.ITEM.containsKey(iid)) {
                     return ref(key, ((Item)BuiltInRegistries.ITEM.getValue(iid)).getName().getString(), t, key);
                  }
            }
         } catch (Throwable var8) {
         }

         return missing(t, key);
      } else {
         return missing(type, "-");
      }
   }

   public static ViceDisplayApi.DisplayRef resolveOwner(String ownerRef) {
      if (ownerRef == null) {
         return missing("owner", "-");
      }

      String raw = ownerRef.trim();
      if (raw.isBlank()) {
         return missing("owner", "-");
      }

      String lower = raw.toLowerCase(Locale.ROOT);
      if (lower.startsWith("institution:")) {
         return resolve("institution", raw.substring(raw.indexOf(58) + 1));
      }

      if (lower.startsWith("company:")) {
         return resolve("company", raw.substring(raw.indexOf(58) + 1));
      }

      if (lower.startsWith("authority:")) {
         return resolve("authority", raw.substring(raw.indexOf(58) + 1));
      }

      if (lower.startsWith("bank:")) {
         return resolve("bank", raw.substring(raw.indexOf(58) + 1));
      }

      if (lower.startsWith("jurisdiction:")) {
         return resolve("jurisdiction", raw.substring(raw.indexOf(58) + 1));
      }

      if (lower.startsWith("player:")) {
         UUID u = VicePersonDirectory.parseUuidOrRef(raw);
         return ref(
            "player:" + (u == null ? raw.substring(raw.indexOf(58) + 1) : u.toString()),
            u == null
               ? "Unknown Player (" + raw.substring(raw.indexOf(58) + 1, Math.min(raw.length(), raw.indexOf(58) + 9)) + ")"
               : VicePersonDirectory.INSTANCE.displayName(u),
            "player",
            raw
         );
      }

      try {
         UUID u = UUID.fromString(raw);
         return ref("player:" + u, VicePersonDirectory.INSTANCE.displayName(u), "player", "player:" + u);
      } catch (Exception var4) {
         return ref(raw, raw, "owner", raw);
      }
   }

   private static ViceDisplayApi.DisplayRef ref(String id, String display, String type, String commandRef) {
      return new ViceDisplayApi.DisplayRef(id, display, type, commandRef, shortLabel(display), true);
   }

   private static String safe(String a, String b) {
      return a != null && !a.isBlank() ? a : b;
   }

   private static String shortLabel(String s) {
      if (s == null) {
         return "";
      } else {
         return s.length() <= 24 ? s : s.substring(0, 21) + "...";
      }
   }

   public static List<String> doctorUx() {
      List<String> out = new ArrayList<>();
      out.add("§bVICE UX Doctor §7(display names, refs, aliases, orphan checks)");
      long missingNames = ViceCoreState.INSTANCE.institutions.values().stream().filter(ix -> ix.displayName == null || ix.displayName.isBlank()).count();
      long missingJur = ViceCoreState.INSTANCE.jurisdictions.values().stream().filter(j -> j.name == null || j.name.isBlank()).count();
      out.add((missingNames == 0L ? "§a" : "§e") + "Institutions with missing display names: §f" + missingNames);
      out.add((missingJur == 0L ? "§a" : "§e") + "Jurisdictions with missing display names: §f" + missingJur);
      Set<String> dup = new TreeSet<>();
      Map<String, Integer> names = new HashMap<>();

      for (ViceCoreState.Institution i : ViceCoreState.INSTANCE.institutions.values()) {
         names.merge((i.displayName == null ? "" : i.displayName).toLowerCase(Locale.ROOT), 1, Integer::sum);
      }

      names.forEach((k, v) -> {
         if (v > 1 && !k.isBlank()) {
            dup.add(k);
         }
      });
      out.add(dup.isEmpty() ? "§aNo duplicate institution display names detected." : "§eDuplicate institution display names: §f" + dup);
      long orphanCompanies = MoneyState.INSTANCE
         .companies
         .values()
         .stream()
         .filter(c -> c.coreEntityId != null && !c.coreEntityId.isBlank() && !ViceCoreState.INSTANCE.institutions.containsKey(c.coreEntityId))
         .count();
      out.add((orphanCompanies == 0L ? "§a" : "§c") + "Companies with orphan Core refs: §f" + orphanCompanies);
      long orphanStocks = StockState.INSTANCE
         .securities
         .values()
         .stream()
         .filter(s -> s.companyCoreId == null || !resolve("company", s.companyCoreId).found() && !resolve("institution", s.companyCoreId).found())
         .count();
      out.add((orphanStocks == 0L ? "§a" : "§c") + "Stock securities with missing company refs: §f" + orphanStocks);
      long badHoldings = StockState.INSTANCE
         .portfolios
         .values()
         .stream()
         .flatMap(p -> p.holdings.keySet().stream())
         .filter(sec -> !StockState.INSTANCE.securities.containsKey(sec))
         .count();
      out.add((badHoldings == 0L ? "§a" : "§c") + "Holdings pointing at missing securities: §f" + badHoldings);
      out.add("§7Raw IDs are still allowed for commands, but player output should now resolve through ViceDisplayApi.");
      return out;
   }

   public record DisplayRef(String id, String displayName, String type, String commandRef, String shortLabel, boolean found) {
      public String visible() {
         return this.found ? this.displayName : (this.id != null && !this.id.isBlank() ? this.id : "Unknown");
      }

      public String toChatLine(boolean debugRef) {
         String base = (this.found ? "§a" : "§c") + this.visible() + " §7[" + this.type + "]";
         return debugRef && this.commandRef != null && !this.commandRef.isBlank() ? base + " §8(" + this.commandRef + ")" : base;
      }
   }
}
