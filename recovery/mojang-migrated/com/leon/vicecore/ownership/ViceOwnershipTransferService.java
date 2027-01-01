package com.leon.vicecore.ownership;

import com.leon.vicecore.ViceCoreMod;
import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.VicePersonDirectory;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.vicemobile.data.MobileState;
import com.leon.viceproperty.PropertyState;
import com.leon.vicestock.StockState;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

public final class ViceOwnershipTransferService {
   private static final List<String> OWNER_FIELDS = List.of(
      "owner",
      "ownerRef",
      "ownerId",
      "player",
      "playerUuid",
      "founderOwnerUuid",
      "issuer",
      "legalOwnerPlayerUuid",
      "managerPlayerUuid",
      "sellerPlayerUuid",
      "buyerPlayerUuid",
      "landlordPlayerUuid",
      "tenantPlayerUuid",
      "controllerPlayerUuid",
      "leaseHolderPlayerUuid",
      "ownerPlayerUuid",
      "createdBy",
      "createdByRef"
   );

   private ViceOwnershipTransferService() {
   }

   public static List<String> types() {
      return List.of(
         "institution",
         "company",
         "bank",
         "account",
         "card",
         "sim",
         "operator",
         "property",
         "territory",
         "portfolio",
         "broker-account",
         "domain-number",
         "document"
      );
   }

   public static Stream<String> idsForType(String typeRaw) {
      return switch (normType(typeRaw)) {
         case "institution" -> ViceCoreState.INSTANCE.institutions.keySet().stream();
         case "company" -> MoneyState.INSTANCE.companies.keySet().stream();
         case "bank" -> MoneyState.INSTANCE.banks.keySet().stream();
         case "account" -> MoneyState.INSTANCE.accounts.keySet().stream();
         case "card" -> MoneyState.INSTANCE.cards.keySet().stream();
         case "sim" -> MobileState.INSTANCE.simsByNumber.keySet().stream();
         case "operator" -> MobileState.INSTANCE.operators.keySet().stream();
         case "property" -> PropertyState.INSTANCE.properties.keySet().stream();
         case "territory" -> ViceCoreState.INSTANCE.territories.keySet().stream();
         case "portfolio" -> StockState.INSTANCE.portfolios.keySet().stream();
         case "broker-account" -> StockState.INSTANCE.brokerAccounts.keySet().stream();
         case "domain-number" -> ViceCoreState.INSTANCE.domainNumbers.keySet().stream();
         case "document" -> ViceCoreState.INSTANCE.documents.keySet().stream();
         default -> Stream.empty();
      };
   }

   public static ViceOwnershipTransferService.TransferResult transfer(CommandSourceStack source, String typeRaw, String idRaw, String targetRaw) {
      String type = normType(typeRaw);
      UUID target = resolvePlayerUuid(source, targetRaw);
      if (target == null) {
         return fail(type, idRaw, "Unknown target player/UUID: " + targetRaw);
      }

      Object object = objectFor(type, idRaw);
      if (object == null) {
         return fail(type, idRaw, "Unknown " + type + ": " + idRaw);
      }

      UUID actor = null;

      try {
         actor = source.getPlayerOrException().getUUID();
      } catch (Exception var15) {
      }

      boolean admin = ViceCoreMod.isAdmin(source);
      boolean currentOwner = actor != null && ownsObject(object, actor);
      if (!admin && !currentOwner) {
         return fail(type, idRaw, "Only admins or the current owner of this specific object can transfer it.");
      }

      String from = currentOwnerString(object);
      int changed = transferObject(type, idRaw, object, target);
      if (changed <= 0) {
         return fail(type, idRaw, "This object has no transferable player-owner field, or it is institution-owned only.");
      }

      saveAll();
      String actorRef = actor == null ? "console" : actor.toString();

      try {
         ViceCoreState.INSTANCE
            .log(actorRef, "vice-core", "ownership.transfer", type, idRaw, from, target.toString(), Map.of("fieldsChanged", String.valueOf(changed)));
      } catch (Throwable var14) {
      }

      return new ViceOwnershipTransferService.TransferResult(
         true,
         "§aTransferred §f" + type + " §e" + idRaw + " §7from §f" + (from == null ? "unknown" : from) + " §7to §f" + target,
         type,
         idRaw,
         from,
         target.toString(),
         changed
      );
   }

   private static int transferObject(String type, String id, Object object, UUID target) {
      int changed = 0;
      String targetUuid = target.toString();
      String targetRef = "player:" + targetUuid;
      if (object instanceof ViceCoreState.Institution inst) {
         String old = inst.founderOwnerUuid;
         if (old == null || !old.equals(targetUuid)) {
            inst.founderOwnerUuid = targetUuid;
            changed++;
         }

         try {
            if (old != null && !old.isBlank()) {
               ViceCoreState.INSTANCE.removeEmployee(inst.id, UUID.fromString(stripPlayer(old)), "ownership.transfer");
            }
         } catch (Throwable var12) {
         }

         ViceCoreState.INSTANCE.addEmployee(inst.id, target, ViceCoreState.EmployeeTier.OWNER, "ownership.transfer");
         ViceCoreState.INSTANCE.markInstitutionsDirty();
         return Math.max(1, changed);
      } else if (object instanceof MobileState.Operator op) {
         if (!target.equals(op.owner)) {
            op.owner = target;
            changed++;
         }

         try {
            op.authorized.removeIf(u -> u != null && u.equals(target));
         } catch (Throwable var13) {
         }

         if (op.coreCompanyId != null
            && !op.coreCompanyId.isBlank()
            && ViceCoreState.INSTANCE.institutions.get(op.coreCompanyId) instanceof ViceCoreState.Institution inst) {
            changed += transferObject("institution", inst.id, inst, target);
         }

         return changed;
      } else if (object instanceof MoneyState.Company company) {
         if (!targetUuid.equals(company.owner)) {
            company.owner = targetUuid;
            changed++;
         }

         if (company.employees != null) {
            company.employees.add(targetUuid);
         }

         if (company.roles != null) {
            company.roles.put(targetUuid, "OWNER");
         }

         if (company.coreEntityId != null
            && !company.coreEntityId.isBlank()
            && ViceCoreState.INSTANCE.institutions.get(company.coreEntityId) instanceof ViceCoreState.Institution i) {
            changed += transferObject("institution", i.id, i, target);
         }

         return changed;
      } else {
         for (Field f : allFields(object.getClass())) {
            if (!Modifier.isStatic(f.getModifiers()) && !Modifier.isFinal(f.getModifiers()) && OWNER_FIELDS.contains(f.getName())) {
               try {
                  f.setAccessible(true);
                  Object value = f.get(object);
                  if (value instanceof UUID) {
                     f.set(object, target);
                     changed++;
                  } else if (value instanceof String s && s != null) {
                     String replacement = !s.startsWith("player:") && !"ownerRef".equals(f.getName()) ? targetUuid : targetRef;
                     if (!replacement.equals(s)) {
                        f.set(object, replacement);
                        changed++;
                     }
                  }
               } catch (Throwable var14) {
               }
            }
         }

         addTargetToStaffLikeCollections(object, targetUuid);
         return changed;
      }
   }

   private static void addTargetToStaffLikeCollections(Object object, String uuid) {
      for (Field f : allFields(object.getClass())) {
         if (!Modifier.isStatic(f.getModifiers())) {
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (n.contains("staff") || n.contains("employee") || n.equals("allowed") || n.equals("authorized")) {
               try {
                  f.setAccessible(true);
                  Object value = f.get(object);
                  if (value instanceof Set<?> set) {
                     Set<Object> mutable = (Set<Object>)set;
                     mutable.add(uuid);
                  } else if (value instanceof Map<?, ?> map) {
                     Map<Object, Object> mutable = (Map<Object, Object>)map;
                     mutable.put(uuid, "OWNER");
                  }
               } catch (Throwable var9) {
               }
            }
         }
      }
   }

   private static boolean ownsObject(Object object, UUID actor) {
      String uuid = actor.toString();
      String ref = "player:" + uuid;

      for (Field f : allFields(object.getClass())) {
         if (!Modifier.isStatic(f.getModifiers())) {
            try {
               f.setAccessible(true);
               Object value = f.get(object);
               if (value instanceof UUID u && u.equals(actor) && OWNER_FIELDS.contains(f.getName())) {
                  return true;
               }

               if (value instanceof String s && OWNER_FIELDS.contains(f.getName()) && (uuid.equals(s) || ref.equals(s) || uuid.equals(stripPlayer(s)))) {
                  return true;
               }

               if (("staff".equalsIgnoreCase(f.getName()) || "employees".equalsIgnoreCase(f.getName()) || "authorized".equalsIgnoreCase(f.getName()))
                  && value instanceof Set<?> set
                  && set.contains(uuid)) {
                  return true;
               }

               if ("roles".equalsIgnoreCase(f.getName()) && value instanceof Map<?, ?> map) {
                  Object role = map.get(uuid);
                  if (role != null && role.toString().equalsIgnoreCase("OWNER")) {
                     return true;
                  }
               }
            } catch (Throwable var9) {
            }
         }
      }

      return object instanceof ViceCoreState.Institution inst
         ? ViceCoreState.INSTANCE.memberships.containsKey(ViceCoreState.Membership.key(uuid, inst.id))
         : false;
   }

   private static String currentOwnerString(Object object) {
      for (Field f : allFields(object.getClass())) {
         if (!Modifier.isStatic(f.getModifiers()) && OWNER_FIELDS.contains(f.getName())) {
            try {
               f.setAccessible(true);
               Object value = f.get(object);
               if (value != null && !value.toString().isBlank()) {
                  return value.toString();
               }
            } catch (Throwable var4) {
            }
         }
      }

      return null;
   }

   private static Object objectFor(String type, String idRaw) {
      String id = idRaw == null ? "" : idRaw;

      return switch (type) {
         case "institution" -> ViceCoreState.INSTANCE.findInstitution(id);
         case "company" -> (MoneyState.Company)MoneyState.INSTANCE.companies.get(id);
         case "bank" -> (MoneyState.Bank)MoneyState.INSTANCE.banks.get(id.toUpperCase(Locale.ROOT));
         case "account" -> (MoneyState.Account)MoneyState.INSTANCE.accounts.get(id);
         case "card" -> (MoneyState.Card)MoneyState.INSTANCE.cards.get(id);
         case "sim" -> (MobileState.Sim)MobileState.INSTANCE.simsByNumber.get(id);
         case "operator" -> (MobileState.Operator)MobileState.INSTANCE.operators.get(id);
         case "property" -> (PropertyState.PropertyRecord)PropertyState.INSTANCE.properties.get(id);
         case "territory" -> (ViceCoreState.Territory)ViceCoreState.INSTANCE.territories.get(id);
         case "portfolio" -> (StockState.Portfolio)StockState.INSTANCE.portfolios.get(id);
         case "broker-account" -> (StockState.BrokerAccount)StockState.INSTANCE.brokerAccounts.get(id);
         case "domain-number" -> (ViceCoreState.DomainNumberRecord)ViceCoreState.INSTANCE.domainNumbers.get(id);
         case "document" -> (ViceCoreState.DocumentRecord)ViceCoreState.INSTANCE.documents.get(id);
         default -> null;
      };
   }

   private static UUID resolvePlayerUuid(CommandSourceStack source, String raw) {
      if (raw != null && !raw.isBlank()) {
         String s = stripPlayer(raw.trim());

         try {
            return UUID.fromString(s);
         } catch (Exception var7) {
            ServerPlayer online = source.getServer().getPlayerList().getPlayerByName(s);
            if (online != null) {
               return online.getUUID();
            }

            try {
               for (VicePersonDirectory.PersonRecord person : VicePersonDirectory.INSTANCE.persons.values()) {
                  if (person != null
                     && (s.equalsIgnoreCase(person.displayName) || s.equalsIgnoreCase(person.offlineIdentityName) || s.equalsIgnoreCase(person.uuid))) {
                     return UUID.fromString(person.uuid);
                  }
               }
            } catch (Throwable var6) {
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private static List<Field> allFields(Class<?> type) {
      List<Field> fields = new ArrayList<>();

      for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
         Collections.addAll(fields, c.getDeclaredFields());
      }

      return fields;
   }

   private static String stripPlayer(String s) {
      return s == null ? null : s.replaceFirst("^player:", "");
   }

   private static String normType(String s) {
      return s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replace('_', '-');
   }

   private static ViceOwnershipTransferService.TransferResult fail(String type, String id, String message) {
      return new ViceOwnershipTransferService.TransferResult(false, "§c" + message, type, id, null, null, 0);
   }

   private static void saveAll() {
      try {
         ViceCoreState.INSTANCE.flushNow();
      } catch (Throwable var5) {
      }

      try {
         MoneyState.INSTANCE.save();
      } catch (Throwable var4) {
      }

      try {
         MobileState.INSTANCE.save();
      } catch (Throwable var3) {
      }

      try {
         PropertyState.INSTANCE.save();
      } catch (Throwable var2) {
      }

      try {
         StockState.INSTANCE.save();
      } catch (Throwable var1) {
      }
   }

   public record TransferResult(boolean success, String message, String kind, String id, String from, String to, int fieldsChanged) {
   }
}
