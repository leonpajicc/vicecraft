package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public final class ViceGameplayAuthorityService {
   private ViceGameplayAuthorityService() {
   }

   public static boolean isTechnicalAdmin(CommandSourceStack source) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source);
   }

   public static boolean hasOverride(CommandSourceStack source) {
      return ViceOpOverrideService.hasGameplayOverride(source);
   }

   public static boolean canRun(CommandSourceStack source, String action, String... capabilities) {
      if (!isTechnicalAdmin(source) && !hasOverride(source)) {
         UUID actor;
         try {
            actor = source.getPlayerOrException().getUUID();
         } catch (Exception ignored) {
            return false;
         }

         return hasAnyAuthority(actor, action, capabilities);
      } else {
         return true;
      }
   }

   public static boolean hasAnyAuthority(UUID actor, String action, String... capabilities) {
      if (actor == null) {
         return false;
      }

      Set<String> required = aliases(action, capabilities);

      for (ViceCoreState.Institution institution : ViceCoreState.INSTANCE.institutions.values()) {
         if (institution != null) {
            ViceCoreState.Membership membership = ViceCoreState.INSTANCE.memberships.get(ViceCoreState.Membership.key(actor.toString(), institution.id));
            if (membership != null && membership.status == ViceCoreState.MembershipStatus.ACTIVE) {
               if (membership.tier == ViceCoreState.EmployeeTier.OWNER
                  && (institutionHasAnyCapability(institution, required) || looksGovernmental(institution))) {
                  return true;
               }

               for (String permission : required) {
                  if (ViceCoreState.INSTANCE.can(actor, permission, institution.id)) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   public static String denial(String action, String target, String... capabilities) {
      Set<String> required = aliases(action, capabilities);
      return "§cAccess denied: this is a VICE gameplay authority action, not a Minecraft OP-only command.\n§7Action: §f"
         + action
         + (target != null && !target.isBlank() ? "\n§7Target: §f" + target : "")
         + "\n§7Required one of: §f"
         + String.join(", ", required)
         + "\n§7Server admins may use §f/viceop on§7 as an emergency gameplay override.";
   }

   private static boolean institutionHasAnyCapability(ViceCoreState.Institution institution, Set<String> required) {
      if (institution.capabilities == null) {
         return false;
      }

      for (String cap : institution.capabilities) {
         if (required.contains(norm(cap))) {
            return true;
         }
      }

      return false;
   }

   private static boolean looksGovernmental(ViceCoreState.Institution institution) {
      if (institution.type == null) {
         return false;
      }

      return switch (institution.type) {
         case STATE, REGION, CITY, SUBDIVISION, MUNICIPALITY, AUTHORITY, MINISTRY, COURT, DEPARTMENT -> true;
         default -> false;
      };
   }

   private static Set<String> aliases(String action, String... capabilities) {
      Set<String> out = new LinkedHashSet<>();
      add(out, action);
      if (capabilities != null) {
         for (String capability : capabilities) {
            add(out, capability);
         }
      }

      return out;
   }

   private static void add(Set<String> out, String value) {
      String n = norm(value);
      if (!n.isBlank()) {
         out.add(n);
         out.add(n.replace('_', '.'));
         out.add(n.replace('.', '_'));
      }
   }

   private static String norm(String value) {
      return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace('-', '_');
   }
}
