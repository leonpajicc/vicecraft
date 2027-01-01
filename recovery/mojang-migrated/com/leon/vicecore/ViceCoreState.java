package com.leon.vicecore;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.leon.vicecore.api.ViceCoreEvents;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.migration.ViceMigrationManager;
import com.leon.vicecore.storage.ViceCoreStorage;
import com.leon.vicecore.territory.TerritoryGeometryService;
import com.leon.vicecore.territory.TerritorySpatialIndex;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public class ViceCoreState {
   public static final ViceCoreState INSTANCE = new ViceCoreState();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private transient MinecraftServer server;
   private transient ViceCoreStorage storage;
   private transient int saveTicks;
   public int schemaVersion = 7;
   public int storageFormatVersion = 7;
   public String savedByViceVersion = "0.7.2-beta";
   public String savedAt = "";
   public String worldId = "";
   public boolean legacyStateFound;
   public Map<String, ViceCoreState.Institution> institutions = new LinkedHashMap<>();
   public Map<String, ViceCoreState.Membership> memberships = new LinkedHashMap<>();
   public Map<String, Set<String>> tierPermissions = new LinkedHashMap<>();
   public Map<String, ViceCoreState.Jurisdiction> jurisdictions = new LinkedHashMap<>();
   public Map<String, ViceCoreState.ViceEntityRelationship> relationships = new LinkedHashMap<>();
   public Map<String, ViceCoreState.Territory> territories = new LinkedHashMap<>();
   public Map<String, ViceCoreState.DocumentRecord> documents = new LinkedHashMap<>();
   public Map<String, ViceCoreState.DomainNumberRecord> domainNumbers = new LinkedHashMap<>();
   public Map<String, ViceCoreState.ViceNotification> notifications = new LinkedHashMap<>();
   public Map<String, ViceCoreState.ViceScheduledTask> scheduledTasks = new LinkedHashMap<>();
   public List<ViceCoreState.AuditRecord> audit = new ArrayList<>();
   public List<ViceCoreState.AuditRecord> pendingAuditWrites = new ArrayList<>();
   public ViceCoreState.IntegrationRegistry integrationRegistry = new ViceCoreState.IntegrationRegistry();
   public ViceCoreState.MigrationState migrations = new ViceCoreState.MigrationState();
   public Map<String, ViceCoreState.Delegation> delegations = new LinkedHashMap<>();
   public transient boolean institutionsDirty;
   public transient boolean membershipsDirty;
   public transient boolean permissionsDirty;
   public transient boolean jurisdictionsDirty;
   public transient boolean relationshipsDirty;
   public transient boolean territoriesDirty;
   public transient boolean documentsDirty;
   public transient boolean domainNumbersDirty;
   public transient boolean notificationsDirty;
   public transient boolean scheduledTasksDirty;
   public transient boolean auditDirty;
   public transient boolean integrationsDirty;
   public transient boolean migrationsDirty;
   public transient boolean delegationsDirty;

   public static void attachServer(MinecraftServer server) {
      INSTANCE.resetPersistentState();
      INSTANCE.server = server;
      INSTANCE.storage = new ViceCoreStorage(server);
      INSTANCE.load(server);
      INSTANCE.ensureDefaults();
      TerritorySpatialIndex.INSTANCE.rebuild(INSTANCE.territories.values());
      ViceMigrationManager.INSTANCE.runPending(INSTANCE, "system");
      INSTANCE.flushNow();
   }

   private void resetPersistentState() {
      this.schemaVersion = 7;
      this.storageFormatVersion = 7;
      this.savedByViceVersion = "0.7.2-beta";
      this.savedAt = "";
      this.worldId = "";
      this.legacyStateFound = false;
      this.institutions = new LinkedHashMap<>();
      this.memberships = new LinkedHashMap<>();
      this.tierPermissions = new LinkedHashMap<>();
      this.jurisdictions = new LinkedHashMap<>();
      this.relationships = new LinkedHashMap<>();
      this.territories = new LinkedHashMap<>();
      this.documents = new LinkedHashMap<>();
      this.domainNumbers = new LinkedHashMap<>();
      this.notifications = new LinkedHashMap<>();
      this.scheduledTasks = new LinkedHashMap<>();
      this.audit = new ArrayList<>();
      this.pendingAuditWrites = new ArrayList<>();
      this.integrationRegistry = new ViceCoreState.IntegrationRegistry();
      this.migrations = new ViceCoreState.MigrationState();
      this.delegations = new LinkedHashMap<>();
      this.saveTicks = 0;
      this.clearDirty();
      TerritorySpatialIndex.INSTANCE.clear();
   }

   public void save() {
      this.markAllDirty();
   }

   private void load(MinecraftServer s) {
      if (this.storage == null) {
         this.storage = new ViceCoreStorage(s);
      }

      this.storage.load(this);
   }

   public void copyFrom(ViceCoreState d) {
      this.schemaVersion = Math.max(7, d.schemaVersion);
      this.storageFormatVersion = Math.max(7, d.storageFormatVersion);
      this.savedByViceVersion = d.savedByViceVersion == null ? "0.7.2-beta" : d.savedByViceVersion;
      this.savedAt = d.savedAt == null ? "" : d.savedAt;
      this.worldId = d.worldId == null ? "" : d.worldId;
      this.institutions = nn(d.institutions);
      this.memberships = nn(d.memberships);
      this.tierPermissions = nn(d.tierPermissions);
      this.jurisdictions = nn(d.jurisdictions);
      this.relationships = nn(d.relationships);
      this.territories = nn(d.territories);
      this.documents = nn(d.documents);
      this.domainNumbers = nn(d.domainNumbers);
      this.notifications = nn(d.notifications);
      this.scheduledTasks = nn(d.scheduledTasks);
      this.audit = d.audit == null ? new ArrayList<>() : d.audit;
      this.pendingAuditWrites = new ArrayList<>(this.audit);
      this.integrationRegistry = d.integrationRegistry == null ? new ViceCoreState.IntegrationRegistry() : d.integrationRegistry;
      this.migrations = d.migrations == null ? new ViceCoreState.MigrationState() : d.migrations;
      this.delegations = d.delegations == null ? new LinkedHashMap<>() : d.delegations;
   }

   private static <K, V> Map<K, V> nn(Map<K, V> input) {
      return input == null ? new LinkedHashMap<>() : new LinkedHashMap<>(input);
   }

   private void ensureDefaults() {
      this.integrationRegistry.register("core", "vice-core", "0.7.2-beta");

      for (ViceCoreState.InstitutionType type : ViceCoreState.InstitutionType.values()) {
         this.integrationRegistry.registerEntityType(type.name().toLowerCase(Locale.ROOT), type.name(), "vice-core");
      }

      for (String capability : List.of(
         "territory_owner",
         "jurisdiction",
         "tax_jurisdiction",
         "document_issuer",
         "treasury_owner",
         "can_own_bank_account",
         "can_receive_payments",
         "can_employ_players",
         "stock_exchange",
         "exchange_operator",
         "market_operator",
         "bank",
         "account_provider",
         "loan_provider",
         "pos_provider",
         "mobile_operator",
         "sim_issuer",
         "antenna_operator",
         "authority",
         "tax_authority",
         "tax_notice_issuer",
         "vat_collector",
         "business_registry",
         "property_registry",
         "land_registry",
         "property_owner",
         "property_manager",
         "protection_authority",
         "police_authority",
         "law_enforcement",
         "fine_issuer",
         "warrant_requester",
         "warrant_issuer",
         "court_authority",
         "prosecutor_authority",
         "prison_authority",
         "detention_authority",
         "case_authority",
         "sentence_executor",
         "document_authority"
      )) {
         this.integrationRegistry.registerCapability(capability, "vice-core", "VICE Core capability");
      }

      this.integrationRegistry.registerNumberProvider("global_reference", "vice-core", "Random collision-checked generic references", true);

      for (ViceCoreState.EmployeeTier tier : ViceCoreState.EmployeeTier.values()) {
         this.tierPermissions.computeIfAbsent(tier.name(), k -> new LinkedHashSet<>());
      }

      this.grantTier(ViceCoreState.EmployeeTier.OWNER, "*");
      this.grantTier(
         ViceCoreState.EmployeeTier.DIRECTOR,
         "core.institution.manage",
         "core.employee.manage",
         "core.territory.view",
         "core.territory.create",
         "core.territory.edit",
         "core.territory.confirm"
      );
      this.grantTier(ViceCoreState.EmployeeTier.MANAGER, "core.employee.manage", "core.territory.view", "core.territory.edit");
      this.grantTier(ViceCoreState.EmployeeTier.SUPERVISOR, "core.territory.view");
      this.grantTier(ViceCoreState.EmployeeTier.OFFICER, "core.territory.view", "state.territory.manage", "state.border.change");
      this.grantTier(ViceCoreState.EmployeeTier.EMPLOYEE, "core.territory.view");
      this.grantTier(ViceCoreState.EmployeeTier.CONTRACTOR, "core.territory.view");
      this.grantTier(ViceCoreState.EmployeeTier.TRAINEE, "core.territory.view");
   }

   public void tickSave() {
      if (++this.saveTicks >= 200) {
         this.saveTicks = 0;
         this.flushNow();
      }
   }

   public void flushNow() {
      this.savedByViceVersion = "0.7.2-beta";
      this.savedAt = Instant.now().toString();

      try {
         if (this.server != null) {
            this.worldId = this.server.getWorldPath(LevelResource.ROOT).toString();
         }
      } catch (Throwable var2) {
      }

      if (this.storage != null) {
         this.storage.flush(this);
      }
   }

   public void markAllDirty() {
      this.institutionsDirty = this.membershipsDirty = this.permissionsDirty = this.jurisdictionsDirty = this.relationshipsDirty = this.territoriesDirty = this.documentsDirty = this.domainNumbersDirty = this.notificationsDirty = this.scheduledTasksDirty = this.auditDirty = this.integrationsDirty = this.migrationsDirty = this.delegationsDirty = true;
   }

   public void markInstitutionsDirty() {
      this.institutionsDirty = true;
   }

   public void markMembershipsDirty() {
      this.membershipsDirty = true;
   }

   public void markPermissionsDirty() {
      this.permissionsDirty = true;
   }

   public void markJurisdictionsDirty() {
      this.jurisdictionsDirty = true;
   }

   public void markRelationshipsDirty() {
      this.relationshipsDirty = true;
   }

   public void markTerritoriesDirty() {
      this.territoriesDirty = true;
   }

   public void markDocumentsDirty() {
      this.documentsDirty = true;
   }

   public void markDomainNumbersDirty() {
      this.domainNumbersDirty = true;
   }

   public void markNotificationsDirty() {
      this.notificationsDirty = true;
   }

   public void markScheduledTasksDirty() {
      this.scheduledTasksDirty = true;
   }

   public void markAuditDirty() {
      this.auditDirty = true;
   }

   public void markIntegrationsDirty() {
      this.integrationsDirty = true;
   }

   public void markMigrationsDirty() {
      this.migrationsDirty = true;
   }

   public void markDelegationsDirty() {
      this.delegationsDirty = true;
   }

   public void clearDirty() {
      this.institutionsDirty = this.membershipsDirty = this.permissionsDirty = this.jurisdictionsDirty = this.relationshipsDirty = this.territoriesDirty = this.documentsDirty = this.domainNumbersDirty = this.notificationsDirty = this.scheduledTasksDirty = this.auditDirty = this.integrationsDirty = this.migrationsDirty = this.delegationsDirty = false;
   }

   private void grantTier(ViceCoreState.EmployeeTier tier, String... permissions) {
      this.tierPermissions.computeIfAbsent(tier.name(), k -> new LinkedHashSet<>()).addAll(Arrays.asList(permissions));
   }

   public ViceCoreState.Institution createInstitution(ViceCoreState.InstitutionType type, String displayName, UUID owner) {
      ViceCoreState.Institution existing = this.findInstitutionByDisplayOrAlias(displayName, aliasesForType(type));
      if (existing != null) {
         return existing;
      }

      String id = stableId(type.name().toLowerCase(Locale.ROOT), displayName, this.institutions.keySet());
      ViceCoreState.Institution i = new ViceCoreState.Institution(id, displayName, type, owner == null ? null : owner.toString(), now());
      this.applyTypeDefaults(i, type);
      this.institutions.put(id, i);
      if (owner != null) {
         this.addEmployee(id, owner, ViceCoreState.EmployeeTier.OWNER, owner.toString());
      }

      this.log(
         owner == null ? "system" : owner.toString(), "vice-core", "institution.create", "institution", id, null, displayName, Map.of("type", type.name())
      );
      ((ViceCoreEvents.InstitutionCreated)ViceCoreEvents.INSTITUTION_CREATED.invoker()).onInstitutionCreated(i);
      this.markInstitutionsDirty();
      return i;
   }

   public ViceCoreState.Institution ensureInstitution(String id, ViceCoreState.InstitutionType type, String displayName, UUID owner, String sourceMod) {
      ViceCoreState.Institution existing = this.institutions.get(id);
      if (existing != null) {
         this.applyTypeDefaults(existing, type);
         return existing;
      }

      existing = this.findInstitutionByDisplayOrAlias(displayName, aliasesForType(type));
      if (existing != null) {
         this.applyTypeDefaults(existing, type);
         this.markInstitutionsDirty();
         return existing;
      }

      ViceCoreState.Institution i = new ViceCoreState.Institution(id, displayName, type, owner == null ? null : owner.toString(), now());
      this.applyTypeDefaults(i, type);
      this.institutions.put(id, i);
      if (owner != null) {
         this.addEmployee(id, owner, ViceCoreState.EmployeeTier.OWNER, owner.toString());
      }

      this.log("system", sourceMod, "migration.ensure_institution", "institution", id, null, displayName, Map.of("type", type.name()));
      ((ViceCoreEvents.InstitutionCreated)ViceCoreEvents.INSTITUTION_CREATED.invoker()).onInstitutionCreated(i);
      this.markInstitutionsDirty();
      return i;
   }

   public boolean renameInstitution(String id, String name, String actor) {
      ViceCoreState.Institution i = this.institutions.get(id);
      if (i == null) {
         return false;
      }

      String old = i.displayName;
      i.displayName = name;
      i.normalizedSearchName = normalizeSearchName(name);
      i.updatedTimestamp = now();
      this.log(actor, "vice-core", "institution.rename", "institution", id, old, name, Map.of());
      ((ViceCoreEvents.InstitutionUpdated)ViceCoreEvents.INSTITUTION_UPDATED.invoker()).onInstitutionUpdated(i);
      this.markInstitutionsDirty();
      return true;
   }

   public boolean setInstitutionParent(String child, String parent, String actor) {
      ViceCoreState.Institution c = this.institutions.get(child);
      ViceCoreState.Institution p = this.institutions.get(parent);
      if (c != null && p != null && !child.equals(parent)) {
         if (c.parentInstitutionId != null) {
            ViceCoreState.Institution old = this.institutions.get(c.parentInstitutionId);
            if (old != null) {
               old.childInstitutionIds.remove(child);
            }
         }

         String oldParent = c.parentInstitutionId;
         c.parentInstitutionId = parent;
         p.childInstitutionIds.add(child);
         this.log(actor, "vice-core", "institution.set_parent", "institution", child, oldParent, parent, Map.of());
         this.markInstitutionsDirty();
         return true;
      } else {
         return false;
      }
   }

   public boolean setInstitutionStatus(String id, ViceCoreState.InstitutionStatus status, String actor) {
      ViceCoreState.Institution i = this.institutions.get(id);
      if (i == null) {
         return false;
      }

      ViceCoreState.InstitutionStatus old = i.status;
      i.status = status;
      i.updatedTimestamp = now();
      this.log(actor, "vice-core", "institution.set_status", "institution", id, old.name(), status.name(), Map.of());
      this.markInstitutionsDirty();
      return true;
   }

   public void appendInstitutionTree(String id, StringBuilder out, int depth) {
      ViceCoreState.Institution i = this.institutions.get(id);
      if (i != null) {
         out.append("  ".repeat(depth)).append("§e").append(i.id).append(" §f").append(i.displayName).append(" §7").append(i.type).append("\n");

         for (String child : i.childInstitutionIds) {
            this.appendInstitutionTree(child, out, depth + 1);
         }
      }
   }

   public boolean addEmployee(String institutionId, UUID player, ViceCoreState.EmployeeTier tier, String actor) {
      if (!this.institutions.containsKey(institutionId)) {
         return false;
      }

      ViceCoreState.Membership m = new ViceCoreState.Membership(player.toString(), institutionId, tier, now());
      this.memberships.put(m.key(), m);
      this.log(actor, "vice-core", "employee.add", "membership", m.key(), null, tier.name(), Map.of("institution", institutionId));
      ((ViceCoreEvents.EmployeeAdded)ViceCoreEvents.EMPLOYEE_ADDED.invoker()).onEmployeeAdded(m);
      this.markMembershipsDirty();
      return true;
   }

   public boolean removeEmployee(String institutionId, UUID player, String actor) {
      String key = ViceCoreState.Membership.key(player.toString(), institutionId);
      ViceCoreState.Membership old = this.memberships.remove(key);
      if (old == null) {
         return false;
      }

      this.log(actor, "vice-core", "employee.remove", "membership", key, old.tier.name(), null, Map.of("institution", institutionId));
      ((ViceCoreEvents.EmployeeRemoved)ViceCoreEvents.EMPLOYEE_REMOVED.invoker()).onEmployeeRemoved(old);
      this.markMembershipsDirty();
      return true;
   }

   public String getHead(String entityOrJurisdictionRef) {
      ViceCoreState.Institution institution = this.institutionForEntityOrJurisdiction(entityOrJurisdictionRef);
      return institution == null ? null : institution.founderOwnerUuid;
   }

   public List<ViceCoreState.Membership> getAuthorizedPersons(String entityOrJurisdictionRef) {
      ViceCoreState.Institution institution = this.institutionForEntityOrJurisdiction(entityOrJurisdictionRef);
      return institution == null
         ? List.of()
         : this.memberships
            .values()
            .stream()
            .filter(m -> m != null && institution.id.equals(m.institutionId))
            .sorted(Comparator.comparing(m -> m.tier.name()))
            .toList();
   }

   public boolean isAuthorized(String entityOrJurisdictionRef, UUID player) {
      ViceCoreState.Institution institution = this.institutionForEntityOrJurisdiction(entityOrJurisdictionRef);
      return institution != null && player != null && this.memberships.containsKey(ViceCoreState.Membership.key(player.toString(), institution.id));
   }

   public boolean requireAuthorized(String entityOrJurisdictionRef, UUID player) {
      return this.isAuthorized(entityOrJurisdictionRef, player);
   }

   public boolean setHead(String entityOrJurisdictionRef, UUID player, String playerName, String actor) {
      ViceCoreState.Institution institution = this.institutionForEntityOrJurisdiction(entityOrJurisdictionRef);
      if (institution != null && player != null) {
         String old = institution.founderOwnerUuid;
         institution.founderOwnerUuid = player.toString();
         if (playerName != null && !playerName.isBlank()) {
            institution.metadata.put("headName", playerName);
         }

         this.addEmployee(institution.id, player, ViceCoreState.EmployeeTier.OWNER, actor == null ? player.toString() : actor);
         this.log(actor, "vice-core", "jurisdiction.head.set", "institution", institution.id, old, player.toString(), Map.of());
         this.markInstitutionsDirty();
         return true;
      } else {
         return false;
      }
   }

   public boolean addAuthorized(String entityOrJurisdictionRef, UUID player, String actor) {
      ViceCoreState.Institution institution = this.institutionForEntityOrJurisdiction(entityOrJurisdictionRef);
      return institution != null && player != null && this.addEmployee(institution.id, player, ViceCoreState.EmployeeTier.OFFICER, actor);
   }

   public boolean removeAuthorized(String entityOrJurisdictionRef, UUID player, String actor) {
      ViceCoreState.Institution institution = this.institutionForEntityOrJurisdiction(entityOrJurisdictionRef);
      return institution != null && player != null && this.removeEmployee(institution.id, player, actor);
   }

   private ViceCoreState.Institution institutionForEntityOrJurisdiction(String ref) {
      ViceCoreState.Institution institution = this.findInstitution(ref);
      if (institution != null) {
         return institution;
      }

      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(ref);
      return jurisdiction == null ? null : this.institutions.get(jurisdiction.governingInstitutionId);
   }

   public boolean setEmployeeTier(String institutionId, UUID player, ViceCoreState.EmployeeTier tier, String actor) {
      ViceCoreState.Membership m = this.memberships.get(ViceCoreState.Membership.key(player.toString(), institutionId));
      if (m == null) {
         return false;
      }

      ViceCoreState.EmployeeTier old = m.tier;
      m.tier = tier;
      this.log(actor, "vice-core", "employee.tier", "membership", m.key(), old.name(), tier.name(), Map.of());
      this.markMembershipsDirty();
      return true;
   }

   public boolean grantPermission(String institutionId, String target, String permission, String actor) {
      if (!this.institutions.containsKey(institutionId)) {
         return false;
      }

      permission = permission.toLowerCase(Locale.ROOT);
      ViceCoreState.EmployeeTier tier = this.parseTier(target);
      if (tier != null) {
         this.tierPermissions.computeIfAbsent(tier.name(), k -> new LinkedHashSet<>()).add(permission);
      } else {
         ViceCoreState.Membership m = this.memberships.get(ViceCoreState.Membership.key(target, institutionId));
         if (m == null) {
            return false;
         }

         m.grantedPermissions.add(permission);
      }

      this.log(actor, "vice-core", "permission.grant", "institution", institutionId, null, permission, Map.of("target", target));
      ((ViceCoreEvents.PermissionChanged)ViceCoreEvents.PERMISSION_CHANGED.invoker()).onPermissionChanged(institutionId, target, permission, true);
      this.markPermissionsDirty();
      this.markMembershipsDirty();
      return true;
   }

   public boolean revokePermission(String institutionId, String target, String permission, String actor) {
      if (!this.institutions.containsKey(institutionId)) {
         return false;
      }

      permission = permission.toLowerCase(Locale.ROOT);
      ViceCoreState.EmployeeTier tier = this.parseTier(target);
      if (tier != null) {
         this.tierPermissions.computeIfAbsent(tier.name(), k -> new LinkedHashSet<>()).remove(permission);
      } else {
         ViceCoreState.Membership m = this.memberships.get(ViceCoreState.Membership.key(target, institutionId));
         if (m == null) {
            return false;
         }

         m.deniedPermissions.add(permission);
         m.grantedPermissions.remove(permission);
      }

      this.log(actor, "vice-core", "permission.revoke", "institution", institutionId, permission, null, Map.of("target", target));
      ((ViceCoreEvents.PermissionChanged)ViceCoreEvents.PERMISSION_CHANGED.invoker()).onPermissionChanged(institutionId, target, permission, false);
      this.markPermissionsDirty();
      this.markMembershipsDirty();
      return true;
   }

   private ViceCoreState.EmployeeTier parseTier(String target) {
      try {
         return ViceCoreState.EmployeeTier.valueOf(target.toUpperCase(Locale.ROOT));
      } catch (Exception ignored) {
         return null;
      }
   }

   public boolean can(UUID player, String permission, String institutionId) {
      return this.explain(player, permission, ViceCoreState.ScopeType.INSTITUTION, institutionId).allowed();
   }

   public boolean can(UUID player, String permission, ViceCoreState.ScopeType scopeType, String scopeId) {
      return this.explain(player, permission, scopeType, scopeId).allowed();
   }

   public ViceCoreState.PermissionExplanation explain(UUID player, String permission, ViceCoreState.ScopeType scopeType, String scopeId) {
      if (player == null) {
         return new ViceCoreState.PermissionExplanation(false, "DENY", "missing player");
      }

      permission = permission.toLowerCase(Locale.ROOT);
      String current = scopeType == ViceCoreState.ScopeType.INSTITUTION ? scopeId : this.institutionForScope(scopeType, scopeId);
      if (current == null && scopeType == ViceCoreState.ScopeType.GLOBAL) {
         current = scopeId;
      }

      while (current != null) {
         ViceCoreState.Membership m = this.memberships.get(ViceCoreState.Membership.key(player.toString(), current));
         if (m != null && m.status == ViceCoreState.MembershipStatus.ACTIVE) {
            if (m.deniedPermissions.contains(permission) || m.deniedPermissions.contains("*")) {
               return new ViceCoreState.PermissionExplanation(false, "DENY", "direct deny on " + current);
            }

            if (m.tier == ViceCoreState.EmployeeTier.OWNER) {
               return new ViceCoreState.PermissionExplanation(true, "ALLOW", "OWNER tier in " + current);
            }

            if (this.has(this.tierPermissions.get(m.tier.name()), permission)) {
               return new ViceCoreState.PermissionExplanation(true, "ALLOW", "tier permission " + m.tier + " in " + current);
            }

            if (this.has(m.grantedPermissions, permission)) {
               return new ViceCoreState.PermissionExplanation(true, "ALLOW", "direct grant in " + current);
            }
         }

         for (ViceCoreState.Delegation delegation : this.delegations.values()) {
            if (delegation.active() && delegation.toInstitutionId.equals(current) && delegation.matches(permission, scopeType, scopeId)) {
               ViceCoreState.Membership delegated = this.memberships.get(ViceCoreState.Membership.key(player.toString(), delegation.toInstitutionId));
               if (delegated != null && delegated.status == ViceCoreState.MembershipStatus.ACTIVE) {
                  return new ViceCoreState.PermissionExplanation(true, "ALLOW", "delegated from " + delegation.fromInstitutionId);
               }
            }
         }

         ViceCoreState.Institution i = this.institutions.get(current);
         current = i == null ? null : i.parentInstitutionId;
      }

      return new ViceCoreState.PermissionExplanation(false, "DENY", "missing permission");
   }

   private String institutionForScope(ViceCoreState.ScopeType scopeType, String scopeId) {
      if (scopeType == ViceCoreState.ScopeType.TERRITORY || scopeType == ViceCoreState.ScopeType.PROPERTY) {
         ViceCoreState.Territory t = this.territories.get(scopeId);
         return t == null ? null : firstNonBlank(t.controllerInstitutionId, t.ownerInstitutionId, t.legalOwnerInstitutionId);
      } else if (scopeType == ViceCoreState.ScopeType.DOCUMENT) {
         ViceCoreState.DocumentRecord d = this.documents.get(scopeId);
         return d == null ? null : d.issuerInstitutionId;
      } else if (scopeType == ViceCoreState.ScopeType.JURISDICTION) {
         ViceCoreState.Jurisdiction j = this.jurisdictions.get(scopeId);
         return j == null ? null : j.governingInstitutionId;
      } else {
         return scopeId;
      }
   }

   private static String firstNonBlank(String... values) {
      for (String value : values) {
         if (value != null && !value.isBlank()) {
            return value;
         }
      }

      return null;
   }

   private boolean has(Set<String> permissions, String permission) {
      return permissions != null && (permissions.contains("*") || permissions.contains(permission));
   }

   public boolean grantDelegation(
      String fromInstitution, String toInstitution, String permission, ViceCoreState.ScopeType scopeType, String scopeId, String actor
   ) {
      if (this.institutions.containsKey(fromInstitution) && this.institutions.containsKey(toInstitution)) {
         String id = "delegation-" + UUID.randomUUID();
         this.delegations
            .put(id, new ViceCoreState.Delegation(id, fromInstitution, toInstitution, permission.toLowerCase(Locale.ROOT), scopeType, scopeId, null, now()));
         this.log(actor, "vice-core", "delegation.grant", "delegation", id, null, permission, Map.of("from", fromInstitution, "to", toInstitution));
         this.markDelegationsDirty();
         return true;
      } else {
         return false;
      }
   }

   public boolean revokeDelegation(String delegationId, String actor) {
      ViceCoreState.Delegation d = this.delegations.remove(delegationId);
      if (d == null) {
         return false;
      }

      this.log(actor, "vice-core", "delegation.revoke", "delegation", delegationId, d.permission, null, Map.of());
      this.markDelegationsDirty();
      return true;
   }

   public boolean grantTerritoryRight(String territoryId, String target, ViceCoreState.TerritoryRight right, String actor) {
      ViceCoreState.Territory t = this.territories.get(territoryId);
      if (t == null) {
         return false;
      }

      t.rights.computeIfAbsent(target, k -> new LinkedHashSet<>()).add(right);
      this.log(actor, "vice-core", "territory.right.grant", "territory", territoryId, null, right.name(), Map.of("target", target));
      this.markTerritoriesDirty();
      return true;
   }

   public boolean revokeTerritoryRight(String territoryId, String target, ViceCoreState.TerritoryRight right, String actor) {
      ViceCoreState.Territory t = this.territories.get(territoryId);
      if (t == null) {
         return false;
      }

      Set<ViceCoreState.TerritoryRight> rights = t.rights.get(target);
      if (rights != null) {
         rights.remove(right);
      }

      this.log(actor, "vice-core", "territory.right.revoke", "territory", territoryId, right.name(), null, Map.of("target", target));
      this.markTerritoriesDirty();
      return true;
   }

   public ViceCoreState.PermissionExplanation explainTerritoryRight(UUID player, String territoryId, ViceCoreState.TerritoryRight right) {
      return this.explainTerritoryRight(player, null, territoryId, right);
   }

   public ViceCoreState.PermissionExplanation explainTerritoryRight(UUID player, String playerName, String territoryId, ViceCoreState.TerritoryRight right) {
      ViceCoreState.Territory t = this.territories.get(territoryId);
      if (t == null) {
         return new ViceCoreState.PermissionExplanation(false, "DENY", "unknown territory");
      }

      String playerUuid = player == null ? null : player.toString();
      if (playerUuid != null) {
         String playerKey = "player:" + playerUuid;
         if (t.rights.getOrDefault(playerKey, Set.of()).contains(right)) {
            return new ViceCoreState.PermissionExplanation(true, "ALLOW", "direct player UUID right");
         }
      }

      if (playerName != null && !playerName.isBlank()) {
         String playerNameKey = "player:" + playerName;
         if (t.rights.getOrDefault(playerNameKey, Set.of()).contains(right)) {
            return new ViceCoreState.PermissionExplanation(true, "ALLOW", "direct offline/name player right");
         }
      }

      if (player != null) {
         for (Entry<String, Set<ViceCoreState.TerritoryRight>> entry : t.rights.entrySet()) {
            String target = entry.getKey();
            if (target != null
               && target.toLowerCase(Locale.ROOT).startsWith("company:")
               && entry.getValue().contains(right)
               && ViceOwnerRefService.canAct(player, target, "COMPANY_PROPERTY_" + right.name())) {
               return new ViceCoreState.PermissionExplanation(true, "ALLOW", "company authority via " + target);
            }
         }

         if (t.legalOwnerInstitutionId != null
            && !t.legalOwnerInstitutionId.isBlank()
            && ViceOwnerRefService.canAct(player, "company:" + t.legalOwnerInstitutionId, "COMPANY_PROPERTY_" + right.name())) {
            return new ViceCoreState.PermissionExplanation(true, "ALLOW", "company legal-owner authority");
         }

         if (t.controllerInstitutionId != null
            && !t.controllerInstitutionId.isBlank()
            && ViceOwnerRefService.canAct(player, "company:" + t.controllerInstitutionId, "COMPANY_PROPERTY_" + right.name())) {
            return new ViceCoreState.PermissionExplanation(true, "ALLOW", "company controller authority");
         }
      }

      for (ViceCoreState.Membership m : this.memberships.values()) {
         if (playerUuid != null && m.playerUuid.equals(playerUuid) && m.status == ViceCoreState.MembershipStatus.ACTIVE) {
            if (t.rights.getOrDefault("institution:" + m.institutionId, Set.of()).contains(right)) {
               return new ViceCoreState.PermissionExplanation(true, "ALLOW", "institution right " + m.institutionId);
            }

            if (t.rights.getOrDefault("company:" + m.institutionId, Set.of()).contains(right)) {
               return new ViceCoreState.PermissionExplanation(true, "ALLOW", "company right " + m.institutionId);
            }

            if (t.rights.getOrDefault("tier:" + m.tier.name(), Set.of()).contains(right)) {
               return new ViceCoreState.PermissionExplanation(true, "ALLOW", "tier right " + m.tier);
            }
         }
      }

      if (playerUuid == null
         || !playerUuid.equals(t.legalOwnerPlayerUuid) && !playerUuid.equals(t.controllerPlayerUuid) && !playerUuid.equals(t.leaseHolderPlayerUuid)) {
         return playerName == null
               || playerName.isBlank()
               || !playerName.equals(t.legalOwnerPlayerUuid) && !playerName.equals(t.controllerPlayerUuid) && !playerName.equals(t.leaseHolderPlayerUuid)
            ? new ViceCoreState.PermissionExplanation(false, "DENY", "missing territory right")
            : new ViceCoreState.PermissionExplanation(true, "ALLOW", "offline/name ownership/control reference");
      } else {
         return new ViceCoreState.PermissionExplanation(true, "ALLOW", "ownership/control UUID reference");
      }
   }

   public ViceCoreState.Jurisdiction createJurisdiction(String name, String governingInstitution, String actor) {
      if (!this.institutions.containsKey(governingInstitution)) {
         return null;
      }

      String id = stableId("jurisdiction", name, this.jurisdictions.keySet());
      ViceCoreState.Jurisdiction j = new ViceCoreState.Jurisdiction(id, name, governingInstitution);
      this.jurisdictions.put(id, j);
      this.log(actor, "vice-core", "jurisdiction.create", "jurisdiction", id, null, name, Map.of("governingInstitution", governingInstitution));
      this.markJurisdictionsDirty();
      return j;
   }

   public ViceCoreState.Institution createState(String code, String displayName, UUID head, String headName, String actor) {
      String normalizedCode = normalizeJurisdictionCode(code);
      if (!normalizedCode.isBlank() && displayName != null && !displayName.isBlank()) {
         ViceCoreState.Institution existing = this.findStateByCode(normalizedCode);
         if (existing == null) {
            existing = this.findInstitutionByDisplayOrAlias(displayName, List.of("state", "country", "nation", "jurisdiction"));
         }

         if (existing == null) {
            String id = stableId("state", normalizedCode.toLowerCase(Locale.ROOT), this.institutions.keySet());
            existing = new ViceCoreState.Institution(id, displayName, ViceCoreState.InstitutionType.STATE, head == null ? null : head.toString(), now());
            this.applyTypeDefaults(existing, ViceCoreState.InstitutionType.STATE);
            this.institutions.put(id, existing);
            this.log(actor == null ? "system" : actor, "vice-core", "state.create", "state", id, null, displayName, Map.of("code", normalizedCode));
            ((ViceCoreEvents.InstitutionCreated)ViceCoreEvents.INSTITUTION_CREATED.invoker()).onInstitutionCreated(existing);
         } else {
            this.applyTypeDefaults(existing, ViceCoreState.InstitutionType.STATE);
            if (displayName != null && !displayName.isBlank()) {
               existing.displayName = displayName;
            }
         }

         this.ensureInstitutionShape(existing);
         existing.metadata.put("code", normalizedCode);
         existing.metadata.put("jurisdictionCode", normalizedCode);
         existing.aliases.add("country");
         existing.aliases.add("nation");
         existing.aliases.add("jurisdiction");
         existing.aliases.add(normalizedCode.toLowerCase(Locale.ROOT));
         existing.normalizedSearchName = normalizeSearchName(existing.displayName);
         existing.updatedTimestamp = now();
         String jurisdictionId = "state-" + normalizedCode.toLowerCase(Locale.ROOT);
         ViceCoreState.Jurisdiction jurisdiction = this.jurisdictions.get(jurisdictionId);
         if (jurisdiction == null) {
            jurisdiction = new ViceCoreState.Jurisdiction(jurisdictionId, existing.displayName, existing.id);
            this.jurisdictions.put(jurisdictionId, jurisdiction);
         }

         jurisdiction.code = normalizedCode;
         jurisdiction.type = "STATE";
         jurisdiction.name = existing.displayName;
         jurisdiction.governingInstitutionId = existing.id;
         jurisdiction.updatedTimestamp = now();
         existing.jurisdictionId = jurisdiction.id;
         if (head != null) {
            this.addEmployee(existing.id, head, ViceCoreState.EmployeeTier.OWNER, actor == null ? head.toString() : actor);
            existing.founderOwnerUuid = head.toString();
            if (headName != null && !headName.isBlank()) {
               existing.metadata.put("headName", headName);
            }
         }

         this.markInstitutionsDirty();
         this.markJurisdictionsDirty();
         return existing;
      } else {
         return null;
      }
   }

   public ViceCoreState.Institution findStateByCode(String code) {
      String normalized = normalizeJurisdictionCode(code);
      if (normalized.isBlank()) {
         return null;
      }

      for (ViceCoreState.Institution institution : this.institutions.values()) {
         if (institution != null) {
            this.ensureInstitutionShape(institution);
            if (institution.type == ViceCoreState.InstitutionType.STATE && normalized.equalsIgnoreCase(institution.metadata.getOrDefault("code", ""))) {
               return institution;
            }
         }
      }

      for (ViceCoreState.Jurisdiction jurisdiction : this.jurisdictions.values()) {
         if (jurisdiction != null && normalized.equalsIgnoreCase(jurisdiction.code)) {
            ViceCoreState.Institution governed = this.institutions.get(jurisdiction.governingInstitutionId);
            if (governed != null && governed.type == ViceCoreState.InstitutionType.STATE) {
               return governed;
            }
         }
      }

      return null;
   }

   public ViceCoreState.Institution createSubdivision(String parentRef, String kind, String displayName, UUID owner, String actor) {
      String code = normalizeJurisdictionCode(displayName);
      if (code.length() > 8) {
         code = code.substring(0, 8);
      }

      return this.createSubdivision(code, displayName, parentRef, kind, owner, owner == null ? null : owner.toString(), actor);
   }

   public ViceCoreState.Institution createSubdivision(String code, String displayName, String parentRef, String kind, UUID head, String headName, String actor) {
      ViceCoreState.Jurisdiction parent = this.findJurisdiction(parentRef);
      if (parent != null && displayName != null && !displayName.isBlank()) {
         String normalizedCode = normalizeJurisdictionCode(code);
         if (normalizedCode.isBlank()) {
            return null;
         }

         String normalizedKind = normalizeSubdivisionKind(kind);
         if (normalizedKind.isBlank()) {
            return null;
         }

         ViceCoreState.InstitutionType type = "MUNICIPALITY".equals(normalizedKind)
            ? ViceCoreState.InstitutionType.MUNICIPALITY
            : ("CITY".equals(normalizedKind) ? ViceCoreState.InstitutionType.CITY : ViceCoreState.InstitutionType.REGION);
         ViceCoreState.Jurisdiction byCode = this.jurisdictionByAnyCode(normalizedCode);
         if (byCode != null) {
            ViceCoreState.Institution existingInstitution = this.institutions.get(byCode.governingInstitutionId);
            return existingInstitution != null && existingInstitution.type == type ? existingInstitution : null;
         }

         for (ViceCoreState.Institution existing : this.institutions.values()) {
            this.ensureInstitutionShape(existing);
            if (existing.type == type
               && parent.id.equals(existing.metadata.get("parentJurisdictionId"))
               && normalizeSearchName(existing.displayName).equals(normalizeSearchName(displayName))) {
               return existing;
            }
         }

         String id = stableId(normalizedKind.toLowerCase(Locale.ROOT), normalizedCode.toLowerCase(Locale.ROOT), this.institutions.keySet());
         ViceCoreState.Institution inst = new ViceCoreState.Institution(id, displayName, type, head == null ? null : head.toString(), now());
         this.applyTypeDefaults(inst, type);
         inst.metadata.put("code", normalizedCode);
         inst.metadata.put("jurisdictionCode", normalizedCode);
         inst.metadata.put("jurisdictionType", normalizedKind);
         inst.metadata.put("parentJurisdictionId", parent.id);
         inst.metadata.put("parentJurisdictionName", parent.name == null ? parent.id : parent.name);
         if (headName != null && !headName.isBlank()) {
            inst.metadata.put("headName", headName);
         }

         this.institutions.put(id, inst);
         if (head != null) {
            this.addEmployee(id, head, ViceCoreState.EmployeeTier.OWNER, actor == null ? head.toString() : actor);
         }

         String jurisdictionId = parent.id + "-" + normalizedKind.toLowerCase(Locale.ROOT) + "-" + normalizedCode.toLowerCase(Locale.ROOT);
         ViceCoreState.Jurisdiction jurisdiction = new ViceCoreState.Jurisdiction(jurisdictionId, displayName, inst.id);
         jurisdiction.code = normalizedCode;
         jurisdiction.type = normalizedKind;
         jurisdiction.parentJurisdictionId = parent.id;
         this.jurisdictions.put(jurisdictionId, jurisdiction);
         inst.jurisdictionId = jurisdictionId;
         this.relate(normalizedKind + "_IN_JURISDICTION", inst.id, parent.id, "vice-core", Map.of("kind", normalizedKind));
         this.log(
            actor == null ? "system" : actor,
            "vice-core",
            "jurisdiction.subdivision.create",
            "jurisdiction",
            jurisdictionId,
            null,
            displayName,
            Map.of("parent", parent.id, "kind", normalizedKind)
         );
         this.markInstitutionsDirty();
         this.markJurisdictionsDirty();
         return inst;
      } else {
         return null;
      }
   }

   public ViceCoreState.Institution findSubdivisionByCode(String code) {
      ViceCoreState.Jurisdiction jurisdiction = this.jurisdictionByAnyCode(code);
      if (jurisdiction == null) {
         return null;
      } else {
         ViceCoreState.Institution institution = this.institutions.get(jurisdiction.governingInstitutionId);
         if (institution == null) {
            return null;
         } else {
            return institution.type != ViceCoreState.InstitutionType.REGION
                  && institution.type != ViceCoreState.InstitutionType.CITY
                  && institution.type != ViceCoreState.InstitutionType.MUNICIPALITY
                  && institution.type != ViceCoreState.InstitutionType.SUBDIVISION
               ? null
               : institution;
         }
      }
   }

   public ViceCoreState.Institution findMunicipalityByCode(String code) {
      ViceCoreState.Jurisdiction jurisdiction = this.jurisdictionByAnyCode(code);
      if (jurisdiction == null) {
         return null;
      }

      ViceCoreState.Institution institution = this.institutions.get(jurisdiction.governingInstitutionId);
      return institution != null && institution.type == ViceCoreState.InstitutionType.MUNICIPALITY ? institution : null;
   }

   public boolean assignTerritoryToJurisdiction(String jurisdictionRef, String territoryId, String actor) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      ViceCoreState.Territory territory = this.territories.get(territoryId);
      if (jurisdiction != null && territory != null) {
         territory.jurisdictionId = jurisdiction.id;
         territory.ownerInstitutionId = jurisdiction.governingInstitutionId;

         territory.purpose = switch (jurisdiction.type == null ? "" : jurisdiction.type.toUpperCase(Locale.ROOT)) {
            case "STATE" -> ViceCoreState.TerritoryPurpose.STATE_BORDER;
            case "REGION", "CITY", "SUBDIVISION" -> ViceCoreState.TerritoryPurpose.SUBDIVISION_BORDER;
            case "MUNICIPALITY" -> ViceCoreState.TerritoryPurpose.MUNICIPALITY_BORDER;
            default -> territory.purpose;
         };
         territory.updatedTimestamp = now();
         jurisdiction.territoryIds.add(territory.id);
         ViceCoreState.Institution owner = this.institutions.get(jurisdiction.governingInstitutionId);
         if (owner != null) {
            owner.mainTerritoryId = territory.id;
         }

         this.log(actor, "vice-core", "jurisdiction.territory.assign", "territory", territoryId, null, jurisdiction.id, Map.of());
         this.markTerritoriesDirty();
         this.markJurisdictionsDirty();
         this.markInstitutionsDirty();
         return true;
      } else {
         return false;
      }
   }

   public ViceCoreState.Institution createAuthority(
      String jurisdictionRef, String authorityType, String displayName, UUID owner, String actor, String sourceMod
   ) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      if (jurisdiction != null && displayName != null && !displayName.isBlank()) {
         this.ensureJurisdictionShape(jurisdiction);
         String normalizedType = normalizeAuthorityType(authorityType);
         ViceCoreState.Institution existing = this.findAuthorityInJurisdiction(jurisdiction.id, displayName, normalizedType);
         if (existing == null) {
            String scope = jurisdiction.code != null && !jurisdiction.code.isBlank() ? jurisdiction.code : jurisdiction.id;
            String id = stableId("authority", scope + "-" + normalizedType + "-" + displayName, this.institutions.keySet());
            existing = new ViceCoreState.Institution(id, displayName, ViceCoreState.InstitutionType.AUTHORITY, owner == null ? null : owner.toString(), now());
            this.applyTypeDefaults(existing, ViceCoreState.InstitutionType.AUTHORITY);
            this.institutions.put(id, existing);
            if (owner != null) {
               this.addEmployee(id, owner, ViceCoreState.EmployeeTier.OWNER, actor == null ? owner.toString() : actor);
            }

            ((ViceCoreEvents.InstitutionCreated)ViceCoreEvents.INSTITUTION_CREATED.invoker()).onInstitutionCreated(existing);
         }

         existing.jurisdictionId = jurisdiction.id;
         existing.parentInstitutionId = jurisdiction.governingInstitutionId;
         existing.metadata.put("authorityType", normalizedType);
         existing.metadata.put("jurisdictionId", jurisdiction.id);
         existing.metadata.put("jurisdictionName", jurisdiction.name == null ? jurisdiction.id : jurisdiction.name);
         existing.metadata.put("jurisdictionCode", jurisdiction.code == null ? "" : jurisdiction.code);
         existing.metadata.put("jurisdictionType", jurisdiction.type == null ? "OTHER" : jurisdiction.type.toUpperCase(Locale.ROOT));
         this.putJurisdictionChainMetadata(existing, jurisdiction);
         this.applyAuthorityCapabilities(existing, normalizedType);
         jurisdiction.metadata.put("authority." + normalizedType.toLowerCase(Locale.ROOT), existing.id);
         jurisdiction.updatedTimestamp = now();
         this.relate(
            "AUTHORITY_FOR",
            existing.id,
            jurisdiction.id,
            sourceMod == null ? "vice-core" : sourceMod,
            Map.of("authorityType", existing.metadata.get("authorityType"))
         );
         this.log(
            actor == null ? "system" : actor,
            sourceMod == null ? "vice-core" : sourceMod,
            "authority.create",
            "authority",
            existing.id,
            null,
            displayName,
            Map.of("jurisdiction", jurisdiction.id, "type", existing.metadata.get("authorityType"))
         );
         this.markInstitutionsDirty();
         this.markJurisdictionsDirty();
         return existing;
      } else {
         return null;
      }
   }

   public ViceCoreState.Institution findAuthorityInJurisdiction(String jurisdictionId, String displayName, String authorityType) {
      String search = normalizeSearchName(displayName);
      String type = normalizeAuthorityType(authorityType);

      for (ViceCoreState.Institution institution : this.institutions.values()) {
         this.ensureInstitutionShape(institution);
         if (institution.type == ViceCoreState.InstitutionType.AUTHORITY
            && Objects.equals(jurisdictionId, institution.jurisdictionId)
            && (type.isBlank() || type.equalsIgnoreCase(institution.metadata.getOrDefault("authorityType", "")))
            && (search.equals(institution.normalizedSearchName) || institution.aliases.stream().anyMatch(a -> normalizeSearchName(a).equals(search)))) {
            return institution;
         }
      }

      return null;
   }

   public List<ViceCoreState.Institution> authoritiesForJurisdictionTree(String jurisdictionRef) {
      ViceCoreState.Jurisdiction root = this.findJurisdiction(jurisdictionRef);
      if (root == null) {
         return List.of();
      }

      Set<String> ids = new LinkedHashSet<>();
      this.collectJurisdictionTree(root.id, ids);
      return this.institutions
         .values()
         .stream()
         .filter(i -> i != null && i.type == ViceCoreState.InstitutionType.AUTHORITY && ids.contains(i.jurisdictionId))
         .sorted(Comparator.comparing(i -> i.displayName == null ? "" : i.displayName))
         .toList();
   }

   public List<ViceCoreState.Institution> authoritiesInJurisdictionLineage(String jurisdictionRef) {
      ViceCoreState.Jurisdiction start = this.findJurisdiction(jurisdictionRef);
      if (start == null) {
         return List.of();
      }

      Set<String> ids = new LinkedHashSet<>();

      for (ViceCoreState.Jurisdiction current = start;
         current != null;
         current = current.parentJurisdictionId == null ? null : this.jurisdictions.get(current.parentJurisdictionId)
      ) {
         ids.add(current.id);
      }

      return this.institutions
         .values()
         .stream()
         .filter(i -> i != null && i.type == ViceCoreState.InstitutionType.AUTHORITY && ids.contains(i.jurisdictionId))
         .sorted(Comparator.comparing(i -> i.displayName == null ? "" : i.displayName))
         .toList();
   }

   private void collectJurisdictionTree(String id, Set<String> out) {
      if (id != null && out.add(id)) {
         for (ViceCoreState.Jurisdiction jurisdiction : this.jurisdictions.values()) {
            if (id.equals(jurisdiction.parentJurisdictionId)) {
               this.collectJurisdictionTree(jurisdiction.id, out);
            }
         }
      }
   }

   public ViceCoreState.Jurisdiction findJurisdiction(String ref) {
      if (ref != null && !ref.isBlank()) {
         String trimmed = ref.trim();
         ViceCoreState.Jurisdiction direct = this.jurisdictions.get(trimmed);
         if (direct != null) {
            return direct;
         }

         ViceCoreState.Institution state = this.findStateByCode(trimmed);
         if (state != null) {
            ViceCoreState.Jurisdiction stateJurisdiction = this.ensureStateJurisdiction(state);
            if (stateJurisdiction != null) {
               return stateJurisdiction;
            }
         }

         String token = normalizeToken(trimmed);

         for (ViceCoreState.Institution institution : this.institutions.values()) {
            this.ensureInstitutionShape(institution);
            if (token.equalsIgnoreCase(normalizeToken(institution.id)) || token.equalsIgnoreCase(normalizeToken(institution.displayName))) {
               if (institution.jurisdictionId != null && this.jurisdictions.containsKey(institution.jurisdictionId)) {
                  return this.jurisdictions.get(institution.jurisdictionId);
               }

               if (institution.type == ViceCoreState.InstitutionType.STATE) {
                  return this.ensureStateJurisdiction(institution);
               }
            }
         }

         for (ViceCoreState.Jurisdiction jurisdiction : this.jurisdictions.values()) {
            if (jurisdiction != null
               && (
                  token.equalsIgnoreCase(normalizeToken(jurisdiction.id))
                     || token.equalsIgnoreCase(normalizeToken(jurisdiction.name))
                     || token.equalsIgnoreCase(normalizeToken(jurisdiction.code))
               )) {
               return jurisdiction;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private ViceCoreState.Jurisdiction ensureStateJurisdiction(ViceCoreState.Institution state) {
      if (state != null && state.type == ViceCoreState.InstitutionType.STATE) {
         this.ensureInstitutionShape(state);
         String code = normalizeJurisdictionCode(state.metadata.getOrDefault("code", state.id));
         if (code.isBlank()) {
            code = normalizeToken(state.displayName);
         }

         String id = state.jurisdictionId != null && !state.jurisdictionId.isBlank() ? state.jurisdictionId : "state-" + code.toLowerCase(Locale.ROOT);
         ViceCoreState.Jurisdiction jurisdiction = this.jurisdictions.get(id);
         if (jurisdiction == null) {
            jurisdiction = new ViceCoreState.Jurisdiction(id, state.displayName, state.id);
            this.jurisdictions.put(id, jurisdiction);
         }

         jurisdiction.code = code;
         jurisdiction.type = "STATE";
         jurisdiction.name = state.displayName;
         jurisdiction.governingInstitutionId = state.id;
         state.jurisdictionId = jurisdiction.id;
         state.metadata.put("code", code);
         state.metadata.put("jurisdictionCode", code);
         this.markInstitutionsDirty();
         this.markJurisdictionsDirty();
         return jurisdiction;
      } else {
         return null;
      }
   }

   public List<String> jurisdictionRefs() {
      return this.jurisdictions.values().stream().map(j -> j.code != null && !j.code.isBlank() ? j.code : j.id).distinct().sorted().toList();
   }

   public boolean setJurisdictionVat(String jurisdictionRef, double rate, String actor) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      if (jurisdiction != null && !(rate < 0.0) && !(rate > 100.0)) {
         jurisdiction.metadata.put("vatRate", String.valueOf(rate));
         jurisdiction.updatedTimestamp = now();
         this.log(actor, "vice-core", "jurisdiction.vat.set", "jurisdiction", jurisdiction.id, null, String.valueOf(rate), Map.of());
         this.markJurisdictionsDirty();
         return true;
      } else {
         return false;
      }
   }

   public boolean setJurisdictionTreasury(String jurisdictionRef, String accountNumber, String actor) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      if (jurisdiction != null && accountNumber != null && !accountNumber.isBlank()) {
         String old = jurisdiction.metadata.get("treasuryAccount");
         jurisdiction.metadata.put("treasuryAccount", accountNumber.trim());
         jurisdiction.updatedTimestamp = now();
         this.log(actor, "vice-core", "jurisdiction.treasury.set", "jurisdiction", jurisdiction.id, old, accountNumber.trim(), Map.of());
         this.markJurisdictionsDirty();
         return true;
      } else {
         return false;
      }
   }

   public boolean clearJurisdictionTreasury(String jurisdictionRef, String actor) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      if (jurisdiction == null) {
         return false;
      }

      String old = jurisdiction.metadata.remove("treasuryAccount");
      jurisdiction.updatedTimestamp = now();
      this.log(actor, "vice-core", "jurisdiction.treasury.clear", "jurisdiction", jurisdiction.id, old, null, Map.of());
      this.markJurisdictionsDirty();
      return true;
   }

   public String getTreasuryAccount(String jurisdictionRef) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      return jurisdiction == null ? null : jurisdiction.metadata.get("treasuryAccount");
   }

   public ViceCoreState.ResolveResult resolveTreasuryAccountForJurisdiction(String jurisdictionRef) {
      ViceCoreState.Jurisdiction start = this.findJurisdiction(jurisdictionRef);
      ViceCoreState.ResolveResult result = new ViceCoreState.ResolveResult("treasury", jurisdictionRef);

      for (ViceCoreState.Jurisdiction current = start;
         current != null;
         current = current.parentJurisdictionId == null ? null : this.jurisdictions.get(current.parentJurisdictionId)
      ) {
         String account = current.metadata.get("treasuryAccount");
         result.checked.add(current.id + " " + current.name + " treasury=" + (account != null && !account.isBlank() ? account : "-"));
         if (account != null && !account.isBlank()) {
            result.resolvedJurisdictionId = current.id;
            result.resolvedValue = account;
            result.success = true;
            return result;
         }
      }

      result.failureReason = start == null ? "unknown jurisdiction" : "no treasury in jurisdiction hierarchy";
      return result;
   }

   public boolean setJurisdictionAuthority(String jurisdictionRef, String authorityType, String institutionRef, String actor) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      ViceCoreState.Institution authority = this.findInstitution(institutionRef);
      String type = normalizeAuthorityType(authorityType);
      if (jurisdiction != null && authority != null && !type.isBlank()) {
         this.ensureJurisdictionShape(jurisdiction);
         this.ensureInstitutionShape(authority);
         this.applyAuthorityCapabilities(authority, type);
         if (!this.authorityHasCapabilityForType(authority, type)) {
            return false;
         }

         String key = "authority." + type.toLowerCase(Locale.ROOT);
         String old = jurisdiction.metadata.put(key, authority.id);
         jurisdiction.updatedTimestamp = now();
         authority.type = ViceCoreState.InstitutionType.AUTHORITY;
         authority.jurisdictionId = jurisdiction.id;
         authority.parentInstitutionId = jurisdiction.governingInstitutionId;
         authority.metadata.put("authorityType", type);
         authority.metadata.put("jurisdictionId", jurisdiction.id);
         authority.metadata.put("jurisdictionName", jurisdiction.name == null ? jurisdiction.id : jurisdiction.name);
         authority.metadata.put("jurisdictionCode", jurisdiction.code == null ? "" : jurisdiction.code);
         authority.metadata.put("jurisdictionType", jurisdiction.type == null ? "OTHER" : jurisdiction.type.toUpperCase(Locale.ROOT));
         this.putJurisdictionChainMetadata(authority, jurisdiction);
         this.relate("AUTHORITY_FOR", authority.id, jurisdiction.id, "vice-core", Map.of("authorityType", type));
         this.log(actor, "vice-core", "jurisdiction.authority.set", "jurisdiction", jurisdiction.id, old, authority.id, Map.of("authorityType", type));
         this.markJurisdictionsDirty();
         this.markInstitutionsDirty();
         return true;
      } else {
         return false;
      }
   }

   public boolean clearJurisdictionAuthority(String jurisdictionRef, String authorityType, String actor) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      String type = normalizeAuthorityType(authorityType);
      if (jurisdiction != null && !type.isBlank()) {
         String old = jurisdiction.metadata.remove("authority." + type.toLowerCase(Locale.ROOT));
         this.log(actor, "vice-core", "jurisdiction.authority.clear", "jurisdiction", jurisdiction.id, old, null, Map.of("authorityType", type));
         this.markJurisdictionsDirty();
         return true;
      } else {
         return false;
      }
   }

   public Map<String, String> getAuthoritiesFor(String jurisdictionRef) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      if (jurisdiction == null) {
         return Map.of();
      }

      Map<String, String> out = new LinkedHashMap<>();

      for (Entry<String, String> entry : jurisdiction.metadata.entrySet()) {
         if (entry.getKey().startsWith("authority.")) {
            out.put(entry.getKey().substring("authority.".length()).toUpperCase(Locale.ROOT), entry.getValue());
         }
      }

      return out;
   }

   public ViceCoreState.ResolveResult resolveAuthorityForJurisdiction(String jurisdictionRef, String authorityType) {
      ViceCoreState.Jurisdiction start = this.findJurisdiction(jurisdictionRef);
      String type = normalizeAuthorityType(authorityType);
      ViceCoreState.ResolveResult result = new ViceCoreState.ResolveResult(type, jurisdictionRef);
      if (type.isBlank()) {
         result.failureReason = "invalid authority type";
         return result;
      }

      if (start == null) {
         result.failureReason = "unknown jurisdiction";
         return result;
      }

      for (ViceCoreState.Jurisdiction current = start;
         current != null;
         current = current.parentJurisdictionId == null ? null : this.jurisdictions.get(current.parentJurisdictionId)
      ) {
         String authorityId = this.authorityIdForType(current, type);
         result.checked.add(current.id + " " + current.name + " authority=" + (authorityId != null && !authorityId.isBlank() ? authorityId : "-"));
         if (authorityId != null && !authorityId.isBlank()) {
            result.resolvedJurisdictionId = current.id;
            result.resolvedValue = authorityId;
            result.success = true;
            return result;
         }
      }

      Set<String> descendants = new LinkedHashSet<>();
      this.collectJurisdictionTree(start.id, descendants);
      descendants.remove(start.id);

      for (String descendantId : descendants) {
         ViceCoreState.Jurisdiction current = this.jurisdictions.get(descendantId);
         if (current != null) {
            String authorityId = this.authorityIdForType(current, type);
            result.checked.add(current.id + " " + current.name + " delegated authority=" + (authorityId != null && !authorityId.isBlank() ? authorityId : "-"));
            if (authorityId != null && !authorityId.isBlank()) {
               result.resolvedJurisdictionId = current.id;
               result.resolvedValue = authorityId;
               result.success = true;
               return result;
            }
         }
      }

      result.failureReason = "no " + type + " authority in jurisdiction hierarchy or delegated subdivisions";
      return result;
   }

   public double jurisdictionVatRate(String jurisdictionRef) {
      ViceCoreState.Jurisdiction jurisdiction = this.findJurisdiction(jurisdictionRef);
      if (jurisdiction == null) {
         return 0.0;
      }

      try {
         return Double.parseDouble(jurisdiction.metadata.getOrDefault("vatRate", "0"));
      } catch (Exception ignored) {
         return 0.0;
      }
   }

   public ViceCoreState.Jurisdiction jurisdictionByCode(String code) {
      ViceCoreState.Institution state = this.findStateByCode(code);
      return state != null && state.jurisdictionId != null ? this.jurisdictions.get(state.jurisdictionId) : null;
   }

   public ViceCoreState.Jurisdiction jurisdictionByAnyCode(String code) {
      String normalized = normalizeJurisdictionCode(code);
      if (normalized.isBlank()) {
         return null;
      }

      for (ViceCoreState.Jurisdiction jurisdiction : this.jurisdictions.values()) {
         if (jurisdiction != null && normalized.equalsIgnoreCase(jurisdiction.code)) {
            return jurisdiction;
         }
      }

      return null;
   }

   public List<String> jurisdictionCodes() {
      return this.jurisdictions
         .values()
         .stream()
         .filter(j -> j != null)
         .map(j -> j.code)
         .filter(code -> code != null && !code.isBlank())
         .distinct()
         .sorted()
         .toList();
   }

   public String unknownJurisdictionMessage(String code) {
      String existing = String.join(", ", this.jurisdictionRefs());
      return "§cUnknown jurisdiction '"
         + code
         + "'. VICE Core could not resolve it as a state/region/city/municipality code, display name, or id.\n§7Create a state with: §f/vice state create <code> \"<display name>\"\n§7Create a subdivision with: §f/vice state sub <region|city|municipality> <parent-code> \"<display name>\"\n§7Existing jurisdiction refs: §f"
         + (existing.isBlank() ? "(none)" : existing);
   }

   public boolean hasCapability(String institutionId, String capability) {
      ViceCoreState.Institution institution = this.institutions.get(institutionId);
      if (institution == null) {
         return false;
      }

      this.ensureInstitutionShape(institution);
      return institution.capabilities.contains(normalizeToken(capability));
   }

   public List<ViceCoreState.Institution> institutionsWithCapability(String capability) {
      String normalized = normalizeToken(capability);
      return this.institutions
         .values()
         .stream()
         .filter(i -> i != null)
         .peek(this::ensureInstitutionShape)
         .filter(i -> i.capabilities.contains(normalized))
         .toList();
   }

   public List<ViceCoreState.Institution> companies() {
      return this.institutions
         .values()
         .stream()
         .filter(i -> i != null)
         .peek(this::ensureInstitutionShape)
         .filter(
            i -> i.type == ViceCoreState.InstitutionType.COMPANY
               || i.capabilities.contains("can_receive_payments")
               || i.capabilities.contains("mobile_operator")
         )
         .toList();
   }

   public ViceCoreState.Institution findCompany(String nameOrId) {
      if (nameOrId != null && !nameOrId.isBlank()) {
         ViceCoreState.Institution direct = this.institutions.get(nameOrId);
         if (direct == null || direct.type != ViceCoreState.InstitutionType.COMPANY && !this.hasCapability(direct.id, "can_receive_payments")) {
            ViceCoreState.Institution found = this.findInstitutionByDisplayOrAlias(nameOrId, List.of("company"));
            return found == null || found.type != ViceCoreState.InstitutionType.COMPANY && !this.hasCapability(found.id, "can_receive_payments") ? null : found;
         } else {
            return direct;
         }
      } else {
         return null;
      }
   }

   public ViceCoreState.Institution findInstitution(String ref) {
      if (ref != null && !ref.isBlank()) {
         ViceCoreState.Institution direct = this.institutions.get(ref);
         return direct != null ? direct : this.findInstitutionByDisplayOrAlias(ref, List.of());
      } else {
         return null;
      }
   }

   private void ensureJurisdictionShape(ViceCoreState.Jurisdiction jurisdiction) {
      if (jurisdiction.metadata == null) {
         jurisdiction.metadata = new LinkedHashMap<>();
      }

      if (jurisdiction.territoryIds == null) {
         jurisdiction.territoryIds = new LinkedHashSet<>();
      }

      if (jurisdiction.type == null || jurisdiction.type.isBlank()) {
         jurisdiction.type = "OTHER";
      }

      if (jurisdiction.createdTimestamp == null || jurisdiction.createdTimestamp.isBlank()) {
         jurisdiction.createdTimestamp = now();
      }

      if (jurisdiction.updatedTimestamp == null || jurisdiction.updatedTimestamp.isBlank()) {
         jurisdiction.updatedTimestamp = jurisdiction.createdTimestamp;
      }
   }

   private String authorityIdForType(ViceCoreState.Jurisdiction jurisdiction, String authorityType) {
      if (jurisdiction == null) {
         return null;
      }

      this.ensureJurisdictionShape(jurisdiction);
      String type = normalizeAuthorityType(authorityType);
      String authorityId = jurisdiction.metadata.get("authority." + type.toLowerCase(Locale.ROOT));
      if ((authorityId == null || authorityId.isBlank()) && ("TAX".equals(type) || "TAXATION".equals(type))) {
         authorityId = this.firstAuthorityInJurisdiction(jurisdiction.id, "TAX");
      }

      if ((authorityId == null || authorityId.isBlank()) && "DOCUMENT_ISSUER".equals(type)) {
         authorityId = this.firstAuthorityInJurisdiction(jurisdiction.id, "DOCUMENT_ISSUER");
      }

      if ((authorityId == null || authorityId.isBlank()) && "POLICE".equals(type)) {
         authorityId = this.firstAuthorityInJurisdiction(jurisdiction.id, "POLICE");
      }

      return authorityId;
   }

   private void applyAuthorityCapabilities(ViceCoreState.Institution authority, String authorityType) {
      this.ensureInstitutionShape(authority);
      String type = normalizeAuthorityType(authorityType);
      authority.capabilities.add("authority");
      switch (type) {
         case "TAX":
         case "TAXATION":
            authority.metadata.put("authorityType", "TAX");
            authority.capabilities.add("tax_authority");
            authority.capabilities.add("tax_notice_issuer");
            authority.capabilities.add("vat_collector");
            authority.capabilities.add("treasury_owner");
            break;
         case "DOCUMENT_ISSUER":
            authority.metadata.put("authorityType", "DOCUMENT_ISSUER");
            authority.capabilities.add("document_issuer");
            authority.capabilities.add("document_authority");
            break;
         case "POLICE":
            authority.metadata.put("authorityType", "POLICE");
            authority.capabilities.add("police_authority");
            authority.capabilities.add("law_enforcement");
            authority.capabilities.add("fine_issuer");
            authority.capabilities.add("warrant_requester");
            authority.capabilities.add("document_issuer");
            authority.capabilities.add("document_authority");
            break;
         case "COURT":
            authority.metadata.put("authorityType", "COURT");
            authority.capabilities.add("court_authority");
            authority.capabilities.add("warrant_issuer");
            authority.capabilities.add("sentence_executor");
            authority.capabilities.add("document_issuer");
            authority.capabilities.add("document_authority");
            break;
         case "PROSECUTOR":
            authority.metadata.put("authorityType", "PROSECUTOR");
            authority.capabilities.add("prosecutor_authority");
            authority.capabilities.add("case_authority");
            authority.capabilities.add("warrant_requester");
            break;
         case "PRISON":
         case "DETENTION":
            authority.metadata.put("authorityType", "PRISON".equals(type) ? "PRISON" : "DETENTION");
            authority.capabilities.add("prison_authority");
            authority.capabilities.add("detention_authority");
            authority.capabilities.add("sentence_executor");
            break;
         case "BUSINESS_REGISTRY":
            authority.metadata.put("authorityType", "BUSINESS_REGISTRY");
            authority.capabilities.add("business_registry");
            break;
         case "PROPERTY_REGISTRY":
            authority.metadata.put("authorityType", "PROPERTY_REGISTRY");
            authority.capabilities.add("property_registry");
            authority.capabilities.add("land_registry");
            authority.capabilities.add("document_issuer");
            authority.capabilities.add("document_authority");
            break;
         default:
            authority.metadata.put("authorityType", type);
      }
   }

   private void putJurisdictionChainMetadata(ViceCoreState.Institution authority, ViceCoreState.Jurisdiction jurisdiction) {
      this.ensureInstitutionShape(authority);
      List<ViceCoreState.Jurisdiction> chain = new ArrayList<>();

      for (ViceCoreState.Jurisdiction current = jurisdiction;
         current != null;
         current = current.parentJurisdictionId == null ? null : this.jurisdictions.get(current.parentJurisdictionId)
      ) {
         chain.add(current);
      }

      Collections.reverse(chain);
      authority.metadata.put("jurisdictionChain", chain.stream().map(jx -> jx.id).reduce((a, b) -> a + ">" + b).orElse(jurisdiction.id));

      for (ViceCoreState.Jurisdiction j : chain) {
         String type = j.type == null ? "OTHER" : j.type.toUpperCase(Locale.ROOT);
         if ("STATE".equals(type)) {
            authority.metadata.put("stateJurisdictionId", j.id);
            authority.metadata.put("stateCode", j.code == null ? "" : j.code);
            authority.metadata.put("stateName", j.name == null ? j.id : j.name);
         } else if ("REGION".equals(type)) {
            authority.metadata.put("regionJurisdictionId", j.id);
            authority.metadata.put("regionCode", j.code == null ? "" : j.code);
            authority.metadata.put("regionName", j.name == null ? j.id : j.name);
         } else if ("CITY".equals(type)) {
            authority.metadata.put("cityJurisdictionId", j.id);
            authority.metadata.put("cityCode", j.code == null ? "" : j.code);
            authority.metadata.put("cityName", j.name == null ? j.id : j.name);
         } else if ("MUNICIPALITY".equals(type)) {
            authority.metadata.put("municipalityJurisdictionId", j.id);
            authority.metadata.put("municipalityCode", j.code == null ? "" : j.code);
            authority.metadata.put("municipalityName", j.name == null ? j.id : j.name);
         }
      }
   }

   private boolean authorityHasCapabilityForType(ViceCoreState.Institution authority, String authorityType) {
      if (authority == null) {
         return false;
      }

      this.ensureInstitutionShape(authority);
      String type = normalizeAuthorityType(authorityType);
      if (authority.capabilities.contains("authority")) {
         return true;
      }

      return switch (type) {
         case "TAX", "TAXATION" -> authority.capabilities.contains("tax_authority");
         case "DOCUMENT", "DOCUMENT_ISSUER" -> authority.capabilities.contains("document_issuer") || authority.capabilities.contains("document_authority");
         case "BUSINESS", "BUSINESS_REGISTRY" -> authority.capabilities.contains("business_registry");
         case "PROPERTY", "PROPERTY_REGISTRY" -> authority.capabilities.contains("property_registry");
         case "POLICE", "INTERNAL" -> authority.capabilities.contains("police_authority");
         case "COURT" -> authority.capabilities.contains("court_authority");
         case "PROSECUTOR" -> authority.capabilities.contains("prosecutor_authority");
         case "PRISON", "DETENTION" -> authority.capabilities.contains("prison_authority") || authority.capabilities.contains("detention_authority");
         default -> true;
      };
   }

   private String firstAuthorityInJurisdiction(String jurisdictionId, String authorityType) {
      String type = normalizeAuthorityType(authorityType);

      for (ViceCoreState.Institution institution : this.institutions.values()) {
         if (institution != null && institution.type == ViceCoreState.InstitutionType.AUTHORITY) {
            this.ensureInstitutionShape(institution);
            if (Objects.equals(jurisdictionId, institution.jurisdictionId) && type.equalsIgnoreCase(institution.metadata.getOrDefault("authorityType", ""))) {
               return institution.id;
            }
         }
      }

      return null;
   }

   public ViceCoreState.ViceEntityRelationship relate(String type, String sourceEntityId, String targetEntityId, String sourceMod, Map<String, String> metadata) {
      if ((this.institutions.containsKey(sourceEntityId) || this.jurisdictions.containsKey(sourceEntityId))
         && (this.institutions.containsKey(targetEntityId) || this.jurisdictions.containsKey(targetEntityId))) {
         String normalizedType = normalizeToken(type).toUpperCase(Locale.ROOT);
         String id = normalizedType + ":" + sourceEntityId + "->" + targetEntityId;
         ViceCoreState.ViceEntityRelationship relationship = this.relationships.get(id);
         if (relationship == null) {
            relationship = new ViceCoreState.ViceEntityRelationship(id, normalizedType, sourceEntityId, targetEntityId, sourceMod, now());
            this.relationships.put(id, relationship);
         }

         relationship.metadata.putAll(metadata == null ? Map.of() : metadata);
         relationship.updatedTimestamp = now();
         this.markRelationshipsDirty();
         return relationship;
      } else {
         return null;
      }
   }

   public boolean setJurisdictionParent(String child, String parent, String actor) {
      ViceCoreState.Jurisdiction c = this.jurisdictions.get(child);
      if (c != null && this.jurisdictions.containsKey(parent)) {
         String old = c.parentJurisdictionId;
         c.parentJurisdictionId = parent;
         this.log(actor, "vice-core", "jurisdiction.set_parent", "jurisdiction", child, old, parent, Map.of());
         this.markJurisdictionsDirty();
         return true;
      } else {
         return false;
      }
   }

   public ViceCoreState.DocumentRecord createDocument(
      ViceCoreState.DocumentType type, String issuerInstitutionId, String targetId, String title, Long amount, String currency, String sourceMod
   ) {
      String id = "doc-" + UUID.randomUUID();
      ViceCoreState.DocumentRecord d = new ViceCoreState.DocumentRecord(id, type, issuerInstitutionId, targetId, title, now());
      d.amount = amount;
      d.currency = currency;
      this.documents.put(id, d);
      this.log("system", sourceMod, "document.create", "document", id, null, title, Map.of("type", type.name()));
      ((ViceCoreEvents.DocumentCreated)ViceCoreEvents.DOCUMENT_CREATED.invoker()).onDocumentCreated(d);
      this.markDocumentsDirty();
      return d;
   }

   public ViceCoreState.Institution findInstitutionByDisplayOrAlias(String displayName, Collection<String> requiredAliases) {
      String normalized = normalizeSearchName(displayName);
      if (normalized.isBlank()) {
         return null;
      }

      Set<String> required = normalizeAliases(requiredAliases);

      for (ViceCoreState.Institution institution : this.institutions.values()) {
         if (institution != null) {
            this.ensureInstitutionShape(institution);
            if (required.isEmpty()
               || !Collections.disjoint(institution.aliases, required)
               || required.contains(institution.type.name().toLowerCase(Locale.ROOT))) {
               if (normalized.equals(institution.normalizedSearchName) || normalizeSearchName(institution.displayName).equals(normalized)) {
                  return institution;
               }

               for (String alias : institution.aliases) {
                  if (normalizeSearchName(alias).equals(normalized)) {
                     return institution;
                  }
               }
            }
         }
      }

      return null;
   }

   public boolean addCapability(String institutionId, String capability, String actor, String sourceMod) {
      ViceCoreState.Institution institution = this.institutions.get(institutionId);
      if (institution != null && capability != null && !capability.isBlank()) {
         this.ensureInstitutionShape(institution);
         String normalized = normalizeToken(capability);
         boolean changed = institution.capabilities.add(normalized);
         this.integrationRegistry
            .capabilities
            .put(normalized, new ViceCoreState.CapabilityRecord(normalized, sourceMod == null ? "vice-core" : sourceMod, "registered"));
         if (changed) {
            institution.updatedTimestamp = now();
            this.log(
               actor == null ? "system" : actor,
               sourceMod == null ? "vice-core" : sourceMod,
               "institution.capability.add",
               "institution",
               institutionId,
               null,
               normalized,
               Map.of()
            );
            ((ViceCoreEvents.InstitutionCapabilityAdded)ViceCoreEvents.INSTITUTION_CAPABILITY_ADDED.invoker())
               .onInstitutionCapabilityAdded(institution, normalized);
            this.markInstitutionsDirty();
         }

         this.markIntegrationsDirty();
         return true;
      } else {
         return false;
      }
   }

   public boolean addAlias(String institutionId, String alias, String actor) {
      ViceCoreState.Institution institution = this.institutions.get(institutionId);
      if (institution != null && alias != null && !alias.isBlank()) {
         this.ensureInstitutionShape(institution);
         boolean changed = institution.aliases.add(normalizeToken(alias));
         if (changed) {
            institution.updatedTimestamp = now();
            this.log(actor == null ? "system" : actor, "vice-core", "institution.alias.add", "institution", institutionId, null, alias, Map.of());
            this.markInstitutionsDirty();
         }

         return true;
      } else {
         return false;
      }
   }

   public ViceCoreState.DomainNumberRecord registerDomainNumber(
      String providerId, String value, String ownerId, String displayValue, String sourceMod, Map<String, String> metadata
   ) {
      String key = normalizeToken(providerId) + ":" + normalizeSearchName(value);
      ViceCoreState.DomainNumberRecord existing = this.domainNumbers.get(key);
      if (existing != null) {
         return existing;
      }

      ViceCoreState.DomainNumberRecord record = new ViceCoreState.DomainNumberRecord(
         key, normalizeToken(providerId), value, displayValue != null && !displayValue.isBlank() ? displayValue : value, ownerId, sourceMod, now()
      );
      record.metadata.putAll(metadata == null ? Map.of() : metadata);
      this.domainNumbers.put(key, record);
      this.markDomainNumbersDirty();
      return record;
   }

   public String nextReference(String prefix, Set<String> existing) {
      String cleanPrefix = normalizeToken(prefix).toUpperCase(Locale.ROOT).replace('-', '_');
      if (cleanPrefix.isBlank()) {
         cleanPrefix = "REF";
      }

      String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

      for (int tries = 0; tries < 10000; tries++) {
         StringBuilder sb = new StringBuilder(cleanPrefix).append("-");

         for (int group = 0; group < 3; group++) {
            if (group > 0) {
               sb.append("-");
            }

            for (int i = 0; i < 4; i++) {
               sb.append(alphabet.charAt(new SecureRandom().nextInt(alphabet.length())));
            }
         }

         String id = sb.toString();
         if (existing == null || !existing.contains(id)) {
            return id;
         }
      }

      return cleanPrefix + "-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase(Locale.ROOT);
   }

   public ViceCoreState.ViceNotification notify(String type, String target, String title, String body, String sourceMod) {
      String id = this.nextReference("NTF", this.notifications.keySet());
      ViceCoreState.ViceNotification notification = new ViceCoreState.ViceNotification(id, normalizeToken(type), target, title, body, sourceMod, now());
      this.notifications.put(id, notification);
      this.markNotificationsDirty();
      ((ViceCoreEvents.NotificationCreated)ViceCoreEvents.NOTIFICATION_CREATED.invoker()).onNotificationCreated(notification);
      return notification;
   }

   public ViceCoreState.ViceScheduledTask schedule(String type, String target, String runAt, String payload, String sourceMod) {
      String id = this.nextReference("SCH", this.scheduledTasks.keySet());
      ViceCoreState.ViceScheduledTask task = new ViceCoreState.ViceScheduledTask(id, normalizeToken(type), target, runAt, payload, sourceMod, now());
      this.scheduledTasks.put(id, task);
      this.markScheduledTasksDirty();
      return task;
   }

   public List<String> search(String query) {
      String q = normalizeSearchName(query);
      if (q.isBlank()) {
         return List.of("§cSearch query is empty.");
      }

      List<String> out = new ArrayList<>();

      for (ViceCoreState.Institution i : this.institutions.values()) {
         this.ensureInstitutionShape(i);
         if (containsSearch(i.displayName, q)
            || containsSearch(i.id, q)
            || i.aliases.stream().anyMatch(a -> containsSearch(a, q))
            || i.capabilities.stream().anyMatch(c -> containsSearch(c, q))) {
            out.add("§eInstitution §f" + i.displayName + " §7" + i.id + " §8" + i.type + " " + i.capabilities);
         }
      }

      for (ViceCoreState.Territory t : this.territories.values()) {
         if (containsSearch(t.name, q) || containsSearch(t.id, q)) {
            out.add("§aTerritory §f" + t.name + " §7" + t.id + " §8" + t.purpose);
         }
      }

      for (ViceCoreState.DocumentRecord d : this.documents.values()) {
         if (containsSearch(d.title, q) || containsSearch(d.id, q) || containsSearch(d.targetId, q)) {
            out.add("§bDocument §f" + d.title + " §7" + d.id + " §8" + d.type);
         }
      }

      for (ViceCoreState.DomainNumberRecord n : this.domainNumbers.values()) {
         if (containsSearch(n.value, q) || containsSearch(n.displayValue, q) || containsSearch(n.ownerId, q)) {
            out.add("§dNumber §f" + n.displayValue + " §7" + n.providerId + " §8" + n.ownerId);
         }
      }

      if (out.isEmpty()) {
         out.add("§7No VICE registry results for §f" + query);
      }

      return out.stream().limit(25L).toList();
   }

   public List<String> registryLines() {
      List<String> out = new ArrayList<>();
      out.add("§bVICE Registry");
      out.add("§7Entity types: §f" + Arrays.toString(ViceCoreState.InstitutionType.values()));
      out.add("§7Capabilities: §f" + String.join(", ", this.integrationRegistry.capabilities.keySet()));
      out.add("§7Number providers: §f" + String.join(", ", this.integrationRegistry.numberProviders.keySet()));
      out.add("§7Add-ons: §f" + this.integrationRegistry.providers.keySet());
      out.add("§7State/country codes: §f" + String.join(", ", this.jurisdictionCodes()));
      out.add(
         "§7Institutions: §f"
            + this.institutions.size()
            + " §7Jurisdictions: §f"
            + this.jurisdictions.size()
            + " §7Relationships: §f"
            + this.relationships.size()
            + " §7Territories: §f"
            + this.territories.size()
            + " §7Documents: §f"
            + this.documents.size()
      );

      for (ViceCoreState.Institution i : this.institutions.values()) {
         this.ensureInstitutionShape(i);
         out.add("§e" + i.id + " §f" + i.displayName + " §7" + i.type + " §8aliases=" + i.aliases + " capabilities=" + i.capabilities);
      }

      return out;
   }

   public boolean setDocumentStatus(String id, ViceCoreState.DocumentStatus status, String actor) {
      ViceCoreState.DocumentRecord d = this.documents.get(id);
      if (d == null) {
         return false;
      }

      ViceCoreState.DocumentStatus old = d.status;
      d.status = status;
      this.log(actor, "vice-core", "document.status", "document", id, old.name(), status.name(), Map.of());
      ((ViceCoreEvents.DocumentStatusChanged)ViceCoreEvents.DOCUMENT_STATUS_CHANGED.invoker()).onDocumentStatusChanged(d, old, status);
      this.markDocumentsDirty();
      return true;
   }

   public ViceCoreState.Territory get2DTerritoryAt(int x, int z) {
      ViceCoreState.Territory found = null;

      for (String id : TerritorySpatialIndex.INSTANCE.query(x, z)) {
         ViceCoreState.Territory t = this.territories.get(id);
         if (t != null && t.status == ViceCoreState.TerritoryStatus.ACTIVE && t.mode == ViceCoreState.TerritoryMode.TWO_D && this.territoryContains2D(t, x, z)) {
            found = t;
         }
      }

      return found;
   }

   public List<ViceCoreState.Territory> getVolumesAt(int x, int y, int z) {
      List<ViceCoreState.Territory> result = new ArrayList<>();

      for (String id : TerritorySpatialIndex.INSTANCE.query(x, z)) {
         ViceCoreState.Territory t = this.territories.get(id);
         if (t != null && t.status == ViceCoreState.TerritoryStatus.ACTIVE && t.mode == ViceCoreState.TerritoryMode.THREE_D && this.isInside3D(t, x, y, z)) {
            result.add(t);
         }
      }

      return result;
   }

   public boolean isInside3D(ViceCoreState.Territory t, int x, int y, int z) {
      if (t.minY != null && y < t.minY) {
         return false;
      } else {
         return t.maxY != null && y > t.maxY ? false : this.territoryContains2D(t, x, z);
      }
   }

   public boolean territoryContains2D(ViceCoreState.Territory t, int x, int z) {
      boolean inside = pointInPolygon(x, z, t.points);
      if (!inside && t.addedAreas != null) {
         for (List<ViceCoreState.XZPoint> area : t.addedAreas) {
            if (pointInPolygon(x, z, area)) {
               inside = true;
            }
         }
      }

      if (inside && t.removedAreas != null) {
         for (List<ViceCoreState.XZPoint> area : t.removedAreas) {
            if (pointInPolygon(x, z, area)) {
               return false;
            }
         }
      }

      return inside;
   }

   public boolean deleteTerritory(String id, String actor) {
      ViceCoreState.Territory t = this.territories.get(id);
      if (t == null) {
         return false;
      }

      ViceCoreState.TerritoryStatus old = t.status;
      t.status = ViceCoreState.TerritoryStatus.DELETED;
      this.log(actor, "vice-core", "territory.delete", "territory", id, old.name(), "DELETED", Map.of());
      ((ViceCoreEvents.TerritoryDeleted)ViceCoreEvents.TERRITORY_DELETED.invoker()).onTerritoryDeleted(t);
      TerritorySpatialIndex.INSTANCE.remove(id);
      this.markTerritoriesDirty();
      return true;
   }

   public boolean setTerritoryPurpose(String id, ViceCoreState.TerritoryPurpose purpose, String actor) {
      ViceCoreState.Territory t = this.territories.get(id);
      if (t == null) {
         return false;
      }

      ViceCoreState.TerritoryPurpose old = t.purpose;
      t.purpose = purpose == null ? ViceCoreState.TerritoryPurpose.OTHER : purpose;
      this.log(actor, "vice-core", "territory.set_purpose", "territory", id, old == null ? "" : old.name(), t.purpose.name(), Map.of());
      this.markTerritoriesDirty();
      return true;
   }

   public boolean setTerritoryMode(String id, ViceCoreState.TerritoryMode mode, String actor) {
      ViceCoreState.Territory t = this.territories.get(id);
      if (t != null && mode != null) {
         ViceCoreState.TerritoryMode old = t.mode;
         t.mode = mode;
         if (mode == ViceCoreState.TerritoryMode.TWO_D) {
            t.minY = null;
            t.maxY = null;
         }

         t.updatedTimestamp = now();
         TerritorySpatialIndex.INSTANCE.remove(id);
         TerritorySpatialIndex.INSTANCE.index(t);
         this.log(actor, "vice-core", "territory.set_mode", "territory", id, old == null ? "" : old.name(), t.mode.name(), Map.of());
         this.markTerritoriesDirty();
         return true;
      } else {
         return false;
      }
   }

   public boolean setTerritoryYRange(String id, int minY, int maxY, String actor) {
      ViceCoreState.Territory t = this.territories.get(id);
      if (t == null) {
         return false;
      }

      if (minY > maxY) {
         int tmp = minY;
         minY = maxY;
         maxY = tmp;
      }

      t.mode = ViceCoreState.TerritoryMode.THREE_D;
      t.minY = minY;
      t.maxY = maxY;
      t.updatedTimestamp = now();
      TerritorySpatialIndex.INSTANCE.remove(id);
      TerritorySpatialIndex.INSTANCE.index(t);
      this.log(actor, "vice-core", "territory.set_y_range", "territory", id, null, minY + ".." + maxY, Map.of());
      this.markTerritoriesDirty();
      return true;
   }

   public ViceCoreState.AuditRecord log(
      String actor, String sourceMod, String action, String targetType, String targetId, String oldValue, String newValue, Map<String, String> metadata
   ) {
      ViceCoreState.AuditRecord r = new ViceCoreState.AuditRecord(
         now(), actor, sourceMod, action, targetType, targetId, oldValue, newValue, metadata == null ? new LinkedHashMap<>() : new LinkedHashMap<>(metadata)
      );
      r.reference = this.nextReference("AUD", this.audit.stream().map(a -> a.reference).filter(Objects::nonNull).collect(Collectors.toSet()));
      this.audit.add(r);
      this.pendingAuditWrites.add(r);
      this.markAuditDirty();
      if (this.audit.size() > 250) {
         this.audit = new ArrayList<>(this.audit.subList(this.audit.size() - 250, this.audit.size()));
      }

      ((ViceCoreEvents.AuditLogged)ViceCoreEvents.AUDIT_LOGGED.invoker()).onAuditLogged(r);
      return r;
   }

   public List<ViceCoreState.AuditRecord> recentAudit() {
      if (this.storage != null) {
         return this.storage.readRecentAudit(25);
      }

      int from = Math.max(0, this.audit.size() - 25);
      List<ViceCoreState.AuditRecord> out = new ArrayList<>(this.audit.subList(from, this.audit.size()));
      Collections.reverse(out);
      return out;
   }

   public List<ViceCoreState.AuditRecord> auditForEntity(String id) {
      return this.storage != null ? this.storage.searchAudit(id, false) : this.audit.stream().filter(a -> id.equals(a.targetId)).toList();
   }

   public List<ViceCoreState.AuditRecord> auditForActor(String actor) {
      return this.storage != null ? this.storage.searchAudit(actor, true) : this.audit.stream().filter(a -> actor.equals(a.actor)).toList();
   }

   public List<String> doctor() {
      List<String> out = new ArrayList<>();

      for (ViceCoreState.Institution i : this.institutions.values()) {
         if (i.parentInstitutionId != null && !this.institutions.containsKey(i.parentInstitutionId)) {
            out.add("§cBroken parent for institution " + i.id);
         }

         if (i.jurisdictionId != null && !this.jurisdictions.containsKey(i.jurisdictionId)) {
            out.add("§cInvalid jurisdiction for institution " + i.id);
         }

         if (i.type == ViceCoreState.InstitutionType.STATE && (i.metadata == null || i.metadata.getOrDefault("code", "").isBlank())) {
            out.add("§cState has no canonical code " + i.id);
         }

         if (i.mainTerritoryId != null && !this.territories.containsKey(i.mainTerritoryId)) {
            out.add("§cInvalid territory for institution " + i.id);
         }
      }

      for (ViceCoreState.Membership m : this.memberships.values()) {
         if (!this.institutions.containsKey(m.institutionId)) {
            out.add("§cOrphaned employee " + m.key());
         }
      }

      for (ViceCoreState.Jurisdiction j : this.jurisdictions.values()) {
         if (!this.institutions.containsKey(j.governingInstitutionId)) {
            out.add("§cInvalid governing institution for jurisdiction " + j.id);
         }

         if ("STATE".equalsIgnoreCase(j.type) && (j.code == null || j.code.isBlank())) {
            out.add("§cState jurisdiction has no code " + j.id);
         }

         if (j.parentJurisdictionId != null && !this.jurisdictions.containsKey(j.parentJurisdictionId)) {
            out.add("§cBroken parent jurisdiction " + j.id);
         }
      }

      for (ViceCoreState.Territory t : this.territories.values()) {
         if (t.ownerInstitutionId != null && !this.institutions.containsKey(t.ownerInstitutionId)) {
            out.add("§cInvalid owner institution for territory " + t.id);
         }

         if (t.jurisdictionId != null && !this.jurisdictions.containsKey(t.jurisdictionId)) {
            out.add("§cInvalid jurisdiction for territory " + t.id);
         }

         if (t.status == ViceCoreState.TerritoryStatus.ACTIVE && !validPolygon(t.points)) {
            out.add("§cInvalid polygon for territory " + t.id);
         }
      }

      for (ViceCoreState.DocumentRecord d : this.documents.values()) {
         if (d.issuerInstitutionId != null && !this.institutions.containsKey(d.issuerInstitutionId)) {
            out.add("§cInvalid document issuer " + d.id);
         }
      }

      if (TerritorySpatialIndex.INSTANCE.indexedTerritories() == 0
         && this.territories.values().stream().anyMatch(t -> t.status == ViceCoreState.TerritoryStatus.ACTIVE)) {
         out.add("§eTerritory spatial index is empty; run /territory index rebuild.");
      }

      for (String pending : ViceMigrationManager.INSTANCE.pending(this)) {
         out.add("§ePending migration: " + pending);
      }

      for (Entry<String, String> failed : this.migrations.failedMigrations.entrySet()) {
         out.add("§cFailed migration: " + failed.getKey() + " " + failed.getValue());
      }

      if (out.isEmpty()) {
         out.add("§aVICE Core doctor found no structural issues.");
      }

      return out;
   }

   public int runAdditiveMigration(String actor) {
      int ran = ViceMigrationManager.INSTANCE.runPending(this, actor);
      this.flushNow();
      return ran;
   }

   public String debugEntity(String id) {
      if (this.institutions.containsKey(id)) {
         return GSON.toJson(this.institutions.get(id));
      } else if (this.jurisdictions.containsKey(id)) {
         return GSON.toJson(this.jurisdictions.get(id));
      } else if (this.territories.containsKey(id)) {
         return GSON.toJson(this.territories.get(id));
      } else {
         return this.documents.containsKey(id) ? GSON.toJson(this.documents.get(id)) : "§cNo core entity with id " + id;
      }
   }

   public String debugStorage() {
      return "§bVICE Core storage\n§7Format: §f"
         + this.storageFormatVersion
         + "\n§7Institutions: §f"
         + this.institutions.size()
         + "\n§7Memberships: §f"
         + this.memberships.size()
         + "\n§7Jurisdictions: §f"
         + this.jurisdictions.size()
         + "\n§7Relationships: §f"
         + this.relationships.size()
         + "\n§7Territories: §f"
         + this.territories.size()
         + "\n§7Documents: §f"
         + this.documents.size()
         + "\n§7Audit segments: §f"
         + (this.storage == null ? 0 : this.storage.auditSegmentCount())
         + "\n§7World storage root: §f"
         + (this.storage == null ? "-" : this.storage.root())
         + "\n§7Legacy state found: §f"
         + this.legacyStateFound
         + "\n§7Last migration version: §f"
         + this.migrations.lastMigrationVersion;
   }

   public static boolean validPolygon(List<ViceCoreState.XZPoint> points) {
      return TerritoryGeometryService.INSTANCE.validate(points).ok();
   }

   public static boolean pointInPolygon(int x, int z, List<ViceCoreState.XZPoint> points) {
      return TerritoryGeometryService.INSTANCE.pointInPolygon(x, z, points);
   }

   public static String stableId(String prefix, String name, Set<String> existing) {
      String base = name == null ? "entity" : name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
      if (base.isBlank()) {
         base = "entity";
      }

      String id = prefix + "-" + base;
      int i = 2;

      while (existing.contains(id)) {
         id = prefix + "-" + base + "-" + i++;
      }

      return id;
   }

   public static String generatedEntityId(String prefix, Set<String> existing) {
      String clean = normalizeToken(prefix);
      if (clean.isBlank()) {
         clean = "entity";
      }

      String id;
      do {
         id = clean + "-" + UUID.randomUUID().toString().substring(0, 8);
      } while (existing.contains(id));

      return id;
   }

   public static String normalizeSearchName(String value) {
      if (value == null) {
         return "";
      }

      String normalized = Normalizer.normalize(value, Form.NFKC);
      return normalized.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
   }

   public static String normalizeToken(String value) {
      return value == null
         ? ""
         : Normalizer.normalize(value, Form.NFKD)
            .replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9_.-]+", "_")
            .replaceAll("(^_+|_+$)", "");
   }

   public static String normalizeJurisdictionCode(String value) {
      return value == null ? "" : Normalizer.normalize(value, Form.NFKD).replaceAll("\\p{M}+", "").toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
   }

   private static boolean containsSearch(String value, String q) {
      return normalizeSearchName(value).contains(q);
   }

   private static Set<String> normalizeAliases(Collection<String> aliases) {
      Set<String> out = new LinkedHashSet<>();
      if (aliases != null) {
         for (String alias : aliases) {
            String token = normalizeToken(alias);
            if (!token.isBlank()) {
               out.add(token);
            }
         }
      }

      return out;
   }

   public static String normalizeSubdivisionKind(String kind) {
      String k = normalizeToken(kind);
      if (k.equals("region") || k.equals("province") || k.equals("county") || k.equals("subdivision")) {
         return "REGION";
      } else if (k.equals("city") || k.equals("town")) {
         return "CITY";
      } else {
         return !k.equals("municipality") && !k.equals("municipal") ? "" : "MUNICIPALITY";
      }
   }

   public static String normalizeAuthorityType(String type) {
      String t = normalizeToken(type);
      if (t.equals("taxation") || t.equals("tax") || t.equals("vat") || t.equals("tax_authority")) {
         return "TAX";
      } else if (t.equals("document") || t.equals("document_issuer") || t.equals("document_authority")) {
         return "DOCUMENT_ISSUER";
      } else if (t.equals("business") || t.equals("business_registry")) {
         return "BUSINESS_REGISTRY";
      } else if (t.equals("property") || t.equals("property_registry")) {
         return "PROPERTY_REGISTRY";
      } else if (t.equals("police") || t.equals("police_authority") || t.equals("internal")) {
         return "POLICE";
      } else if (t.equals("court") || t.equals("court_authority")) {
         return "COURT";
      } else if (t.equals("prosecutor") || t.equals("prosecutor_authority")) {
         return "PROSECUTOR";
      } else if (t.equals("prison") || t.equals("prison_authority")) {
         return "PRISON";
      } else if (!t.equals("detention") && !t.equals("detention_authority")) {
         return t.isBlank() ? "GENERAL" : t.toUpperCase(Locale.ROOT);
      } else {
         return "DETENTION";
      }
   }

   private void ensureInstitutionShape(ViceCoreState.Institution institution) {
      if (institution.normalizedSearchName == null || institution.normalizedSearchName.isBlank()) {
         institution.normalizedSearchName = normalizeSearchName(institution.displayName);
      }

      if (institution.aliases == null) {
         institution.aliases = new LinkedHashSet<>();
      }

      if (institution.capabilities == null) {
         institution.capabilities = new LinkedHashSet<>();
      }

      if (institution.metadata == null) {
         institution.metadata = new LinkedHashMap<>();
      }

      if (institution.createdTimestamp == null || institution.createdTimestamp.isBlank()) {
         institution.createdTimestamp = now();
      }

      if (institution.updatedTimestamp == null || institution.updatedTimestamp.isBlank()) {
         institution.updatedTimestamp = institution.createdTimestamp;
      }
   }

   private void applyTypeDefaults(ViceCoreState.Institution institution, ViceCoreState.InstitutionType type) {
      this.ensureInstitutionShape(institution);
      institution.type = type;
      institution.normalizedSearchName = normalizeSearchName(institution.displayName);
      institution.aliases.addAll(aliasesForType(type));
      institution.capabilities.addAll(capabilitiesForType(type));
      institution.updatedTimestamp = now();
   }

   private static Set<String> aliasesForType(ViceCoreState.InstitutionType type) {
      if (type == ViceCoreState.InstitutionType.STATE) {
         return new LinkedHashSet<>(List.of("state", "country", "nation"));
      } else if (type == ViceCoreState.InstitutionType.BANK) {
         return new LinkedHashSet<>(List.of("bank", "company"));
      } else if (type == ViceCoreState.InstitutionType.MOBILE_OPERATOR) {
         return new LinkedHashSet<>(List.of("mobile_operator", "operator", "company"));
      } else if (type == ViceCoreState.InstitutionType.STOCK_EXCHANGE) {
         return new LinkedHashSet<>(List.of("stock_exchange", "exchange", "market_operator", "institution"));
      } else if (type == ViceCoreState.InstitutionType.REGION) {
         return new LinkedHashSet<>(List.of("region", "subdivision", "jurisdiction"));
      } else if (type == ViceCoreState.InstitutionType.CITY) {
         return new LinkedHashSet<>(List.of("city", "municipality", "subdivision", "jurisdiction"));
      } else if (type == ViceCoreState.InstitutionType.MUNICIPALITY) {
         return new LinkedHashSet<>(List.of("municipality", "city", "subdivision", "jurisdiction"));
      } else {
         return type == ViceCoreState.InstitutionType.AUTHORITY
            ? new LinkedHashSet<>(List.of("authority", "institution"))
            : new LinkedHashSet<>(List.of(type.name().toLowerCase(Locale.ROOT)));
      }
   }

   private static Set<String> capabilitiesForType(ViceCoreState.InstitutionType type) {
      return switch (type) {
         case COMPANY -> new LinkedHashSet(List.of("can_own_bank_account", "can_receive_payments", "can_employ_players"));
         case BANK -> new LinkedHashSet(List.of("bank", "account_provider", "loan_provider", "pos_provider", "can_own_bank_account", "can_receive_payments"));
         case MOBILE_OPERATOR -> new LinkedHashSet(List.of("mobile_operator", "sim_issuer", "antenna_operator"));
         case STOCK_EXCHANGE -> new LinkedHashSet(
            List.of("stock_exchange", "exchange_operator", "market_operator", "can_own_bank_account", "can_receive_payments")
         );
         case STATE -> new LinkedHashSet(List.of("territory_owner", "jurisdiction", "tax_jurisdiction", "document_issuer", "treasury_owner"));
         case REGION, CITY, SUBDIVISION, MUNICIPALITY -> new LinkedHashSet(List.of("territory_owner", "jurisdiction"));
         case AUTHORITY -> new LinkedHashSet(List.of("authority"));
         default -> new LinkedHashSet();
      };
   }

   public static String now() {
      return Instant.now().toString();
   }

   public static class AuditRecord {
      public String reference;
      public String timestamp;
      public String actor;
      public String sourceMod;
      public String action;
      public String targetType;
      public String targetId;
      public String oldValue;
      public String newValue;
      public Map<String, String> metadata = new LinkedHashMap<>();

      public AuditRecord() {
      }

      public AuditRecord(
         String timestamp,
         String actor,
         String sourceMod,
         String action,
         String targetType,
         String targetId,
         String oldValue,
         String newValue,
         Map<String, String> metadata
      ) {
         this.timestamp = timestamp;
         this.actor = actor;
         this.sourceMod = sourceMod;
         this.action = action;
         this.targetType = targetType;
         this.targetId = targetId;
         this.oldValue = oldValue;
         this.newValue = newValue;
         this.metadata = metadata;
      }

      public String toLine() {
         return "§7"
            + this.timestamp
            + " §b"
            + (this.reference == null ? "" : this.reference + " ")
            + "§e"
            + this.action
            + " §f"
            + this.targetType
            + ":"
            + this.targetId
            + " §7by §f"
            + this.actor;
      }
   }

   public static class CapabilityRecord {
      public String id;
      public String sourceMod;
      public String description;

      public CapabilityRecord() {
      }

      public CapabilityRecord(String id, String sourceMod, String description) {
         this.id = id;
         this.sourceMod = sourceMod;
         this.description = description;
      }
   }

   public static class Delegation {
      public String id;
      public String fromInstitutionId;
      public String toInstitutionId;
      public String permission;
      public ViceCoreState.ScopeType scopeType;
      public String scopeId;
      public String expiresAt;
      public String createdTimestamp;
      public Map<String, String> metadata = new LinkedHashMap<>();

      public Delegation() {
      }

      public Delegation(
         String id,
         String fromInstitutionId,
         String toInstitutionId,
         String permission,
         ViceCoreState.ScopeType scopeType,
         String scopeId,
         String expiresAt,
         String createdTimestamp
      ) {
         this.id = id;
         this.fromInstitutionId = fromInstitutionId;
         this.toInstitutionId = toInstitutionId;
         this.permission = permission;
         this.scopeType = scopeType;
         this.scopeId = scopeId;
         this.expiresAt = expiresAt;
         this.createdTimestamp = createdTimestamp;
      }

      public boolean active() {
         return this.expiresAt == null || this.expiresAt.isBlank() || Instant.parse(this.expiresAt).isAfter(Instant.now());
      }

      public boolean matches(String requestedPermission, ViceCoreState.ScopeType requestedScopeType, String requestedScopeId) {
         boolean permissionMatches = requestedPermission.equals(this.permission)
            || requestedPermission.startsWith(this.permission.endsWith(".") ? this.permission : this.permission + ".");
         boolean scopeMatches = this.scopeType == ViceCoreState.ScopeType.GLOBAL
            || this.scopeType == requestedScopeType && Objects.equals(this.scopeId, requestedScopeId);
         return permissionMatches && scopeMatches;
      }
   }

   public static class DocumentRecord {
      public String id;
      public ViceCoreState.DocumentType type;
      public String issuerInstitutionId;
      public String targetId;
      public ViceCoreState.DocumentStatus status = ViceCoreState.DocumentStatus.ACTIVE;
      public String title;
      public String createdTimestamp;
      public String dueTimestamp;
      public Long amount;
      public String currency;
      public Map<String, String> metadata = new LinkedHashMap<>();

      public DocumentRecord() {
      }

      public DocumentRecord(String id, ViceCoreState.DocumentType type, String issuerInstitutionId, String targetId, String title, String createdTimestamp) {
         this.id = id;
         this.type = type;
         this.issuerInstitutionId = issuerInstitutionId;
         this.targetId = targetId;
         this.title = title;
         this.createdTimestamp = createdTimestamp;
      }
   }

   public enum DocumentStatus {
      DRAFT,
      PENDING,
      ACTIVE,
      SUSPENDED,
      EXPIRED,
      REVOKED,
      CANCELLED,
      SETTLED,
      VOIDED;
   }

   public enum DocumentType {
      RECEIPT,
      INVOICE,
      CONTRACT,
      TAX_NOTICE,
      LICENSE,
      PERMIT,
      LEASE,
      FINE,
      CERTIFICATE,
      MANDATE,
      PASSPORT,
      IDENTITY_DOCUMENT,
      OTHER;
   }

   public static class DomainNumberRecord {
      public String id;
      public String providerId;
      public String value;
      public String displayValue;
      public String ownerId;
      public String sourceMod;
      public String createdTimestamp;
      public Map<String, String> metadata = new LinkedHashMap<>();

      public DomainNumberRecord() {
      }

      public DomainNumberRecord(String id, String providerId, String value, String displayValue, String ownerId, String sourceMod, String createdTimestamp) {
         this.id = id;
         this.providerId = providerId;
         this.value = value;
         this.displayValue = displayValue;
         this.ownerId = ownerId;
         this.sourceMod = sourceMod;
         this.createdTimestamp = createdTimestamp;
      }
   }

   public enum EmployeeTier {
      OWNER,
      DIRECTOR,
      MANAGER,
      SUPERVISOR,
      OFFICER,
      EMPLOYEE,
      CONTRACTOR,
      TRAINEE;
   }

   public static class Institution {
      public String id;
      public String displayName;
      public String normalizedSearchName;
      public ViceCoreState.InstitutionType type;
      public Set<String> aliases = new LinkedHashSet<>();
      public Set<String> capabilities = new LinkedHashSet<>();
      public String parentInstitutionId;
      public Set<String> childInstitutionIds = new LinkedHashSet<>();
      public ViceCoreState.InstitutionStatus status = ViceCoreState.InstitutionStatus.ACTIVE;
      public String jurisdictionId;
      public String mainTerritoryId;
      public String founderOwnerUuid;
      public String createdTimestamp;
      public String updatedTimestamp;
      public Map<String, String> metadata = new LinkedHashMap<>();

      public Institution() {
      }

      public Institution(String id, String displayName, ViceCoreState.InstitutionType type, String founderOwnerUuid, String createdTimestamp) {
         this.id = id;
         this.displayName = displayName;
         this.normalizedSearchName = ViceCoreState.normalizeSearchName(displayName);
         this.type = type;
         this.founderOwnerUuid = founderOwnerUuid;
         this.createdTimestamp = createdTimestamp;
         this.updatedTimestamp = createdTimestamp;
      }
   }

   public enum InstitutionStatus {
      DRAFT,
      ACTIVE,
      SUSPENDED,
      REVOKED,
      CLOSED,
      ARCHIVED;
   }

   public enum InstitutionType {
      COMPANY,
      BANK,
      MOBILE_OPERATOR,
      STOCK_EXCHANGE,
      STATE,
      REGION,
      CITY,
      SUBDIVISION,
      MUNICIPALITY,
      AUTHORITY,
      MINISTRY,
      COURT,
      UTILITY,
      NONPROFIT,
      DEPARTMENT,
      BRANCH,
      OTHER;
   }

   public static class IntegrationRegistry {
      public Map<String, ViceCoreState.ProviderRecord> providers = new LinkedHashMap<>();
      public Map<String, ViceCoreState.TypeRecord> entityTypes = new LinkedHashMap<>();
      public Map<String, ViceCoreState.CapabilityRecord> capabilities = new LinkedHashMap<>();
      public Map<String, ViceCoreState.NumberProviderRecord> numberProviders = new LinkedHashMap<>();
      public Map<String, String> commandSubtrees = new LinkedHashMap<>();

      public void register(String kind, String modId, String version) {
         this.providers.put(kind, new ViceCoreState.ProviderRecord(kind, modId, version));
         ViceCoreState.INSTANCE.markIntegrationsDirty();
      }

      public void registerEntityType(String id, String label, String sourceMod) {
         this.entityTypes.put(ViceCoreState.normalizeToken(id), new ViceCoreState.TypeRecord(ViceCoreState.normalizeToken(id), label, sourceMod));
         ViceCoreState.INSTANCE.markIntegrationsDirty();
      }

      public void registerCapability(String id, String sourceMod, String description) {
         this.capabilities.put(ViceCoreState.normalizeToken(id), new ViceCoreState.CapabilityRecord(ViceCoreState.normalizeToken(id), sourceMod, description));
         ViceCoreState.INSTANCE.markIntegrationsDirty();
      }

      public void registerNumberProvider(String id, String sourceMod, String description, boolean globalReference) {
         this.numberProviders
            .put(
               ViceCoreState.normalizeToken(id),
               new ViceCoreState.NumberProviderRecord(ViceCoreState.normalizeToken(id), sourceMod, description, globalReference)
            );
         ViceCoreState.INSTANCE.markIntegrationsDirty();
      }

      public void registerCommandSubtree(String root, String sourceMod) {
         this.commandSubtrees.put(root, sourceMod);
         ViceCoreState.INSTANCE.markIntegrationsDirty();
      }
   }

   public static class Jurisdiction {
      public String id;
      public String code;
      public String name;
      public String type = "OTHER";
      public String governingInstitutionId;
      public String parentJurisdictionId;
      public String createdTimestamp = ViceCoreState.now();
      public String updatedTimestamp = ViceCoreState.now();
      public Set<String> territoryIds = new LinkedHashSet<>();
      public Map<String, String> metadata = new LinkedHashMap<>();

      public Jurisdiction() {
      }

      public Jurisdiction(String id, String name, String governingInstitutionId) {
         this.id = id;
         this.name = name;
         this.governingInstitutionId = governingInstitutionId;
      }
   }

   public static class Membership {
      public String playerUuid;
      public String institutionId;
      public ViceCoreState.EmployeeTier tier;
      public String customRoleName;
      public Set<String> grantedPermissions = new LinkedHashSet<>();
      public Set<String> deniedPermissions = new LinkedHashSet<>();
      public ViceCoreState.MembershipStatus status = ViceCoreState.MembershipStatus.ACTIVE;
      public String createdTimestamp;

      public Membership() {
      }

      public Membership(String playerUuid, String institutionId, ViceCoreState.EmployeeTier tier, String createdTimestamp) {
         this.playerUuid = playerUuid;
         this.institutionId = institutionId;
         this.tier = tier;
         this.createdTimestamp = createdTimestamp;
      }

      public String key() {
         return key(this.playerUuid, this.institutionId);
      }

      public static String key(String playerUuid, String institutionId) {
         return playerUuid + "@" + institutionId;
      }
   }

   public enum MembershipStatus {
      ACTIVE,
      SUSPENDED;
   }

   public static class MigrationState {
      public int storageFormatVersion = 2;
      public int lastMigrationVersion = 0;
      public Map<String, String> completedMigrations = new LinkedHashMap<>();
      public Map<String, String> failedMigrations = new LinkedHashMap<>();
   }

   public static class NumberProviderRecord {
      public String id;
      public String sourceMod;
      public String description;
      public boolean globalReference;

      public NumberProviderRecord() {
      }

      public NumberProviderRecord(String id, String sourceMod, String description, boolean globalReference) {
         this.id = id;
         this.sourceMod = sourceMod;
         this.description = description;
         this.globalReference = globalReference;
      }
   }

   public enum PermissionDecision {
      ALLOW,
      DENY,
      INHERIT;
   }

   public record PermissionExplanation(boolean allowed, String decision, String reason) {
      public String toLine() {
         return (this.allowed ? "§aALLOW" : "§cDENY") + " §7" + this.reason;
      }
   }

   public static class ProviderRecord {
      public String kind;
      public String modId;
      public String version;

      public ProviderRecord() {
      }

      public ProviderRecord(String kind, String modId, String version) {
         this.kind = kind;
         this.modId = modId;
         this.version = version;
      }
   }

   public enum RelationshipType {
      BANK_IN_JURISDICTION,
      COMPANY_REGISTERED_IN,
      OPERATOR_LICENSED_IN,
      TAX_AUTHORITY_FOR,
      AUTHORITY_FOR,
      DOCUMENT_ISSUER_FOR,
      ACCOUNT_OWNED_BY,
      SHOP_OPERATED_BY,
      POS_BOUND_TO,
      REGION_IN_JURISDICTION,
      CITY_IN_JURISDICTION,
      MUNICIPALITY_IN_JURISDICTION;
   }

   public static class ResolveResult {
      public boolean success;
      public String kind;
      public String requestedRef;
      public String resolvedJurisdictionId;
      public String resolvedValue;
      public String failureReason;
      public List<String> checked = new ArrayList<>();

      public ResolveResult() {
      }

      public ResolveResult(String kind, String requestedRef) {
         this.kind = kind;
         this.requestedRef = requestedRef;
      }

      public String toDebugLines() {
         StringBuilder out = new StringBuilder("§bVICE jurisdiction resolve §7").append(this.kind == null ? "" : this.kind).append("\n");

         for (String line : this.checked) {
            out.append("§7- §f").append(line).append("\n");
         }

         if (this.success) {
            out.append("§aResolved: §f").append(this.resolvedValue).append(" §7at §f").append(this.resolvedJurisdictionId);
         } else {
            out.append("§cUnresolved: §f").append(this.failureReason == null ? "unknown" : this.failureReason);
         }

         return out.toString();
      }
   }

   public enum ScopeType {
      GLOBAL,
      INSTITUTION,
      TERRITORY,
      DOCUMENT,
      PROPERTY,
      JURISDICTION;
   }

   public static class Territory {
      public String id;
      public String name;
      public ViceCoreState.TerritoryMode mode = ViceCoreState.TerritoryMode.TWO_D;
      public ViceCoreState.TerritoryPurpose purpose = ViceCoreState.TerritoryPurpose.OTHER;
      public String ownerInstitutionId;
      public String ownerPlayerUuid;
      public String legalOwnerPlayerUuid;
      public String legalOwnerInstitutionId;
      public String controllerPlayerUuid;
      public String controllerInstitutionId;
      public String operatorInstitutionId;
      public String leaseHolderPlayerUuid;
      public String leaseHolderInstitutionId;
      public String jurisdictionId;
      public String parentTerritoryId;
      public List<ViceCoreState.XZPoint> points = new ArrayList<>();
      public List<List<ViceCoreState.XZPoint>> addedAreas = new ArrayList<>();
      public List<List<ViceCoreState.XZPoint>> removedAreas = new ArrayList<>();
      public Integer minY;
      public Integer maxY;
      public ViceCoreState.TerritoryStatus status = ViceCoreState.TerritoryStatus.DRAFT;
      public String createdTimestamp = ViceCoreState.now();
      public String updatedTimestamp = ViceCoreState.now();
      public Map<String, String> metadata = new LinkedHashMap<>();
      public Map<String, Set<ViceCoreState.TerritoryRight>> rights = new LinkedHashMap<>();
      public List<ViceCoreState.TerritoryHistory> history = new ArrayList<>();
   }

   public enum TerritoryChangeType {
      ADD_AREA,
      REMOVE_AREA,
      REPLACE_BORDER,
      CREATE;
   }

   public static class TerritoryHistory {
      public String timestamp;
      public ViceCoreState.TerritoryChangeType changeType;
      public List<ViceCoreState.XZPoint> points = new ArrayList<>();

      public TerritoryHistory() {
      }

      public TerritoryHistory(String timestamp, ViceCoreState.TerritoryChangeType changeType, List<ViceCoreState.XZPoint> points) {
         this.timestamp = timestamp;
         this.changeType = changeType;
         this.points = points;
      }
   }

   public enum TerritoryMode {
      TWO_D,
      THREE_D;
   }

   public enum TerritoryPurpose {
      STATE_BORDER,
      SUBDIVISION_BORDER,
      MUNICIPALITY_BORDER,
      TAX_ZONE,
      PROPERTY_PLOT,
      BUILDING,
      CONDO_UNIT,
      RENTAL_UNIT,
      SHOP_UNIT,
      GARAGE,
      STORAGE_UNIT,
      JAIL,
      PRISON,
      DETENTION_CENTER,
      COURT_HOLDING_CELL,
      DETENTION_CELL,
      SHOP_DISTRICT,
      PROTECTED_ZONE,
      UTILITY_ZONE,
      OTHER;
   }

   public enum TerritoryRight {
      BUILD,
      DESTROY,
      INTERACT,
      CONTAINER_ACCESS,
      DOOR_ACCESS,
      MANAGE_MEMBERS,
      SUBDIVIDE,
      LEASE,
      SELL,
      TRANSFER,
      OVERRIDE_ACCESS;
   }

   public enum TerritoryStatus {
      DRAFT,
      PENDING_CONFIRMATION,
      ACTIVE,
      SUSPENDED,
      REVOKED,
      DELETED;
   }

   public static class TypeRecord {
      public String id;
      public String label;
      public String sourceMod;

      public TypeRecord() {
      }

      public TypeRecord(String id, String label, String sourceMod) {
         this.id = id;
         this.label = label;
         this.sourceMod = sourceMod;
      }
   }

   public static class ViceEntityRelationship {
      public String id;
      public String relationshipType;
      public String sourceEntityId;
      public String targetEntityId;
      public String sourceMod;
      public String createdTimestamp;
      public String updatedTimestamp;
      public Map<String, String> metadata = new LinkedHashMap<>();

      public ViceEntityRelationship() {
      }

      public ViceEntityRelationship(String id, String relationshipType, String sourceEntityId, String targetEntityId, String sourceMod, String createdTimestamp) {
         this.id = id;
         this.relationshipType = relationshipType;
         this.sourceEntityId = sourceEntityId;
         this.targetEntityId = targetEntityId;
         this.sourceMod = sourceMod;
         this.createdTimestamp = createdTimestamp;
         this.updatedTimestamp = createdTimestamp;
      }
   }

   public static class ViceNotification {
      public String id;
      public String type;
      public String target;
      public String title;
      public String body;
      public String sourceMod;
      public String createdTimestamp;
      public boolean read;

      public ViceNotification() {
      }

      public ViceNotification(String id, String type, String target, String title, String body, String sourceMod, String createdTimestamp) {
         this.id = id;
         this.type = type;
         this.target = target;
         this.title = title;
         this.body = body;
         this.sourceMod = sourceMod;
         this.createdTimestamp = createdTimestamp;
      }
   }

   public static class ViceScheduledTask {
      public String id;
      public String type;
      public String target;
      public String runAt;
      public String payload;
      public String sourceMod;
      public String createdTimestamp;
      public boolean completed;

      public ViceScheduledTask() {
      }

      public ViceScheduledTask(String id, String type, String target, String runAt, String payload, String sourceMod, String createdTimestamp) {
         this.id = id;
         this.type = type;
         this.target = target;
         this.runAt = runAt;
         this.payload = payload;
         this.sourceMod = sourceMod;
         this.createdTimestamp = createdTimestamp;
      }
   }

   public static class XZPoint {
      public int x;
      public int z;

      public XZPoint() {
      }

      public XZPoint(int x, int z) {
         this.x = x;
         this.z = z;
      }
   }
}
