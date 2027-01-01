package com.leon.vicemobile.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceCompanyService;
import com.leon.vicecore.api.ViceJurisdictionService;
import com.leon.vicecore.api.ViceNumberRegistry;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.api.ViceRelationshipService;
import com.leon.vicecore.beta.ViceExpansion072State;
import com.leon.vicecore.storage.ViceWorldStorage;
import com.leon.vicemobile.MobileOperatorsMod;
import com.leon.vicemobile.integration.CountryCurrencyBridge;
import com.leon.vicemobile.integration.ViceMobileBridge;
import com.leon.vicemobile.item.ModItems;
import com.leon.vicemobile.item.SimCardItem;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

public class MobileState {
   public static final MobileState INSTANCE = new MobileState();
   public static final int CURRENT_SCHEMA_VERSION = 4;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public final Map<String, MobileState.Operator> operators = new HashMap<>();
   public final Map<String, MobileState.Plan> plans = new HashMap<>();
   public final Map<String, MobileState.Sim> simsByNumber = new HashMap<>();
   public final Map<UUID, String> activeSimNumber = new HashMap<>();
   public final Map<String, String> lastReplyBySim = new HashMap<>();
   public final List<MobileState.Antenna> antennas = new ArrayList<>();
   public final Map<String, MobileState.RoamingAgreement> roamingAgreements = new HashMap<>();
   public final Map<String, String> countryCallingCodes = new HashMap<>();
   public final Map<String, Map<String, Object>> addonData = new HashMap<>();
   private int nextNumber = 5550000;
   private MinecraftServer server;

   public void attachServer(MinecraftServer server) {
      this.resetPersistentState();
      this.server = server;
      this.load(server);
      ViceMobileBridge.migrateLegacyOperators(this);
   }

   private void resetPersistentState() {
      this.operators.clear();
      this.plans.clear();
      this.simsByNumber.clear();
      this.activeSimNumber.clear();
      this.lastReplyBySim.clear();
      this.antennas.clear();
      this.roamingAgreements.clear();
      this.countryCallingCodes.clear();
      this.addonData.clear();
      this.nextNumber = 5550000;
   }

   public void save() {
      if (this.server != null) {
         try {
            Path file = this.storageFile(this.server);
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
               Files.copy(file, this.backupFile(this.server), StandardCopyOption.REPLACE_EXISTING);
            }

            Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");

            try (Writer writer = Files.newBufferedWriter(tmp, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
               GSON.toJson(this.toSaveData(), writer);
            }

            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (IOException atomicMoveFailed) {
            try {
               Path file = this.storageFile(this.server);
               Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");
               Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
               System.err.println("[VICE Mobile] Failed to save state: " + e.getMessage());
            }
         }
      }
   }

   private void load(MinecraftServer server) {
      Path file = this.storageFile(server);
      if (Files.exists(file)) {
         try (Reader reader = Files.newBufferedReader(file)) {
            MobileState.SaveData data = (MobileState.SaveData)GSON.fromJson(reader, MobileState.SaveData.class);
            if (data != null) {
               this.operators.clear();
               this.plans.clear();
               this.simsByNumber.clear();
               this.activeSimNumber.clear();
               this.lastReplyBySim.clear();
               this.antennas.clear();
               this.roamingAgreements.clear();
               this.countryCallingCodes.clear();
               this.addonData.clear();
               this.nextNumber = Math.max(100000, data.nextNumber);
               if (data.addonData != null) {
                  this.addonData.putAll(data.addonData);
               }

               if (data.countryCallingCodes != null) {
                  for (Entry<String, String> e : data.countryCallingCodes.entrySet()) {
                     String cc = normalizeCountryCode(e.getKey());
                     String calling = normalizeCallingCode(e.getValue());
                     if (!calling.isBlank()) {
                        this.countryCallingCodes.put(cc, calling);
                     }
                  }
               }

               if (data.operators != null) {
                  for (MobileState.OperatorData o : data.operators) {
                     if (o != null && o.name != null && o.owner != null) {
                        MobileState.Operator op = new MobileState.Operator(o.name, UUID.fromString(o.owner));
                        op.displayName = blankToDefault(o.displayName, o.name);
                        op.countryCode = normalizeCountryCode(blankToDefault(o.countryCode, "XX"));
                        op.coreCompanyId = o.coreCompanyId;
                        op.jurisdictionId = o.jurisdictionId;
                        if (o.authorized != null) {
                           for (String id : o.authorized) {
                              try {
                                 op.authorized.add(UUID.fromString(id));
                              } catch (Exception var13) {
                              }
                           }
                        }

                        this.operators.put(op.name, op);
                     }
                  }
               }

               if (data.plans != null) {
                  for (MobileState.PlanData p : data.plans) {
                     if (p != null && p.operator != null && p.name != null) {
                        MobileState.Plan plan = new MobileState.Plan(
                           p.operator,
                           p.name,
                           new MobileState.Limit(p.dmUnlimited, p.dmAmount),
                           new MobileState.Limit(p.dataUnlimited, p.dataAmount),
                           p.maxNetwork,
                           p.internet
                        );
                        plan.roamingMode = blankToDefault(p.roamingMode, "disabled");
                        plan.roamingDailyFee = Math.max(0, p.roamingDailyFee);
                        plan.roamingDataFee = Math.max(0, p.roamingDataFee);
                        plan.roamingLikeHome = p.roamingLikeHome;
                        this.plans.put(plan.operator + ":" + plan.name, plan);
                     }
                  }
               }

               if (data.sims != null) {
                  for (MobileState.SimData s : data.sims) {
                     if (s != null && s.number != null && s.operator != null && s.owner != null) {
                        MobileState.Sim sim = new MobileState.Sim(s.number, s.operator, UUID.fromString(s.owner), s.plan);
                        sim.dmUsed = s.dmUsed;
                        sim.dataUsed = s.dataUsed;
                        sim.enabled = s.enabled;
                        sim.locked = s.locked;
                        sim.stolen = s.stolen;
                        sim.lastRoamingCountryCode = s.lastRoamingCountryCode;
                        sim.lastRoamingOperator = s.lastRoamingOperator;
                        sim.lastRoamingWelcomeMillis = Math.max(0L, s.lastRoamingWelcomeMillis);
                        if (s.contacts != null) {
                           sim.contacts.putAll(s.contacts);
                        }

                        if (s.pending != null) {
                           sim.pending.addAll(s.pending);
                        }

                        this.simsByNumber.put(sim.number, sim);
                     }
                  }
               }

               if (data.active != null) {
                  for (Entry<String, String> e : data.active.entrySet()) {
                     try {
                        this.activeSimNumber.put(UUID.fromString(e.getKey()), e.getValue());
                     } catch (Exception var12) {
                     }
                  }
               }

               if (data.antennas != null) {
                  for (MobileState.AntennaData a : data.antennas) {
                     if (a != null && a.operator != null && a.dimension != null) {
                        String country = normalizeCountryCode(blankToDefault(a.countryCode, this.countryForOperator(a.operator)));
                        String network = normalizeNetwork(blankToDefault(a.networkType, "4G"));
                        int upgrades = a.upgrades > 0 ? a.upgrades : a.diamonds;
                        this.antennas
                           .add(
                              new MobileState.Antenna(
                                 new class_2338(a.x, a.y, a.z),
                                 a.operator,
                                 network,
                                 a.dimension,
                                 this.calculatedRange(new class_2338(a.x, a.y, a.z), network, upgrades),
                                 a.online,
                                 upgrades,
                                 country
                              )
                           );
                     }
                  }
               }

               if (data.roamingAgreements != null) {
                  for (MobileState.RoamingAgreementData r : data.roamingAgreements) {
                     if (r != null && r.homeOperator != null && r.foreignOperator != null) {
                        MobileState.RoamingAgreement ag = new MobileState.RoamingAgreement(
                           r.homeOperator, r.foreignOperator, normalizeNetwork(blankToDefault(r.maxNetwork, "4G")), r.active
                        );
                        this.roamingAgreements.put(agreementKey(ag.homeOperator, ag.foreignOperator), ag);
                     }
                  }
               }

               System.out.println("[VICE Mobile] Loaded telecom state schema v" + Math.max(1, data.schemaVersion) + " from " + file);
               this.save();
            }
         } catch (Exception e) {
            System.err.println("[VICE Mobile] Failed to load state: " + e.getMessage());
         }
      }
   }

   private Path storageFile(MinecraftServer server) {
      return ViceWorldStorage.file(server, "vice-mobile", "state.json");
   }

   private Path backupFile(MinecraftServer server) {
      return ViceWorldStorage.file(server, "vice-mobile", "state.backup.json");
   }

   private MobileState.SaveData toSaveData() {
      MobileState.SaveData d = new MobileState.SaveData();
      d.schemaVersion = 4;
      d.nextNumber = this.nextNumber;
      d.addonData = this.addonData;
      d.countryCallingCodes = new HashMap<>(this.countryCallingCodes);

      for (MobileState.Operator op : this.operators.values()) {
         MobileState.OperatorData o = new MobileState.OperatorData();
         o.name = op.name;
         o.displayName = op.displayName;
         o.countryCode = op.countryCode;
         o.owner = op.owner.toString();
         o.coreCompanyId = op.coreCompanyId;
         o.jurisdictionId = op.jurisdictionId;
         o.authorized = op.authorized.stream().map(UUID::toString).toList();
         d.operators.add(o);
      }

      for (MobileState.Plan p : this.plans.values()) {
         MobileState.PlanData pd = new MobileState.PlanData();
         pd.operator = p.operator;
         pd.name = p.name;
         pd.dmUnlimited = p.dmLimit.unlimited;
         pd.dmAmount = p.dmLimit.amount;
         pd.dataUnlimited = p.dataLimit.unlimited;
         pd.dataAmount = p.dataLimit.amount;
         pd.maxNetwork = p.maxNetwork;
         pd.internet = p.internet;
         pd.roamingMode = p.roamingMode;
         pd.roamingDailyFee = p.roamingDailyFee;
         pd.roamingDataFee = p.roamingDataFee;
         pd.roamingLikeHome = p.roamingLikeHome;
         d.plans.add(pd);
      }

      for (MobileState.Sim s : this.simsByNumber.values()) {
         MobileState.SimData sd = new MobileState.SimData();
         sd.number = s.number;
         sd.operator = s.operator;
         sd.owner = s.owner.toString();
         sd.plan = s.plan;
         sd.dmUsed = s.dmUsed;
         sd.dataUsed = s.dataUsed;
         sd.enabled = s.enabled;
         sd.locked = s.locked;
         sd.stolen = s.stolen;
         sd.contacts = new HashMap<>(s.contacts);
         sd.pending = new ArrayList<>(s.pending);
         sd.lastRoamingCountryCode = s.lastRoamingCountryCode;
         sd.lastRoamingOperator = s.lastRoamingOperator;
         sd.lastRoamingWelcomeMillis = s.lastRoamingWelcomeMillis;
         d.sims.add(sd);
      }

      this.activeSimNumber.forEach((k, v) -> d.active.put(k.toString(), v));

      for (MobileState.Antenna a : this.antennas) {
         MobileState.AntennaData ad = new MobileState.AntennaData();
         ad.x = a.pos.method_10263();
         ad.y = a.pos.method_10264();
         ad.z = a.pos.method_10260();
         ad.operator = a.operator;
         ad.networkType = a.networkType;
         ad.dimension = a.dimension;
         ad.range = a.range;
         ad.online = a.online;
         ad.diamonds = a.diamonds;
         ad.upgrades = a.diamonds;
         ad.countryCode = a.countryCode;
         d.antennas.add(ad);
      }

      for (MobileState.RoamingAgreement r : this.roamingAgreements.values()) {
         MobileState.RoamingAgreementData rd = new MobileState.RoamingAgreementData();
         rd.homeOperator = r.homeOperator;
         rd.foreignOperator = r.foreignOperator;
         rd.maxNetwork = r.maxNetwork;
         rd.active = r.active;
         d.roamingAgreements.add(rd);
      }

      return d;
   }

   public boolean createOperator(String name, UUID owner) {
      return this.createOperator(name, owner, name, "XX");
   }

   public boolean createOperator(String name, UUID owner, String displayName, String countryCode) {
      if (ViceJurisdictionService.findStateByCode(countryCode) == null) {
         return false;
      }

      if (this.operators.containsKey(name)) {
         return false;
      }

      MobileState.Operator op = new MobileState.Operator(name, owner);
      op.displayName = blankToDefault(displayName, name);
      op.countryCode = normalizeCountryCode(blankToDefault(countryCode, "XX"));
      this.operators.put(name, op);
      op.coreCompanyId = ViceMobileBridge.ensureOperator(op).id;
      ViceCoreState.Institution jurisdiction = ViceJurisdictionService.findStateByCode(countryCode);
      op.jurisdictionId = jurisdiction == null ? null : jurisdiction.id;
      this.save();
      return true;
   }

   public boolean createOperatorInJurisdiction(String displayName, UUID owner, String jurisdictionCode) {
      ViceCoreState.Institution jurisdiction = ViceJurisdictionService.findStateByCode(jurisdictionCode);
      if (jurisdiction == null) {
         return false;
      }

      String id = ViceCoreState.normalizeToken(displayName);
      if (id.isBlank()) {
         return false;
      }

      if (this.operators.containsKey(id)) {
         return false;
      }

      ViceCoreState.Institution company = ViceCompanyService.findCompany(displayName);
      if (company == null) {
         company = ViceCompanyService.createCompany(displayName, jurisdictionCode, owner, "vice-mobile");
      }

      if (company == null) {
         return false;
      }

      MobileState.Operator op = new MobileState.Operator(id, owner);
      op.displayName = displayName;
      op.countryCode = ViceCoreState.normalizeJurisdictionCode(jurisdictionCode);
      op.coreCompanyId = company.id;
      op.jurisdictionId = jurisdiction.id;
      this.operators.put(id, op);
      ViceMobileBridge.ensureOperator(op);
      ViceRelationshipService.relate("OPERATOR_LICENSED_IN", company.id, jurisdiction.id, "vice-mobile", Map.of("code", op.countryCode, "operator", id));
      this.save();
      return true;
   }

   public boolean renameOperator(String operator, UUID issuer, String displayName) {
      MobileState.Operator op = this.operators.get(operator);
      if (op != null && op.owner.equals(issuer)) {
         op.displayName = blankToDefault(displayName, op.name);
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean setOperatorCountry(String operator, UUID issuer, String countryCode) {
      MobileState.Operator op = this.operators.get(operator);
      if (op != null && op.owner.equals(issuer)) {
         ViceCoreState.Institution jurisdiction = ViceJurisdictionService.findStateByCode(countryCode);
         if (jurisdiction == null) {
            return false;
         }

         op.countryCode = normalizeCountryCode(countryCode);
         op.jurisdictionId = jurisdiction.id;
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean setCountryCallingCode(String countryCode, String callingCode) {
      String cc = normalizeCountryCode(countryCode);
      String code = normalizeCallingCode(callingCode);
      if (!cc.equals("XX") && !code.isBlank() && ViceJurisdictionService.findStateByCode(cc) != null) {
         this.countryCallingCodes.put(cc, code);
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public String callingCodeForCountry(String countryCode) {
      return this.countryCallingCodes.getOrDefault(normalizeCountryCode(countryCode), "");
   }

   public String countryForCallingCode(String callingCode) {
      String code = normalizeCallingCode(callingCode);

      for (Entry<String, String> e : this.countryCallingCodes.entrySet()) {
         if (normalizeCallingCode(e.getValue()).equals(code)) {
            return e.getKey();
         }
      }

      return null;
   }

   public String displayName(String operator) {
      MobileState.Operator op = this.operatorProfile(operator);
      return op == null ? operator : op.displayName;
   }

   public String countryForOperator(String operator) {
      MobileState.Operator op = this.operatorProfile(operator);
      return op == null ? "XX" : normalizeCountryCode(op.countryCode);
   }

   public boolean authorized(String operator, UUID player) {
      MobileState.Operator op = this.operatorProfile(operator);
      if (op == null || player == null) {
         return false;
      } else if (!op.owner.equals(player) && !op.authorized.contains(player)) {
         return op.coreCompanyId != null && ViceOwnerRefService.canAct(player, "company:" + op.coreCompanyId, "MANAGE_TELECOM")
            ? true
            : op.coreCompanyId != null && ViceOwnerRefService.canAct(player, "institution:" + op.coreCompanyId, "MANAGE_TELECOM");
      } else {
         return true;
      }
   }

   public boolean authorize(String operator, UUID issuer, UUID target) {
      MobileState.Operator op = this.operatorProfile(operator);
      if (op != null && (op.owner.equals(issuer) || this.authorized(operator, issuer))) {
         op.authorized.add(target);
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public String resolveOperatorId(String operator) {
      MobileState.Operator op = this.operatorProfile(operator);
      return op == null ? operator : op.name;
   }

   private MobileState.Operator operatorProfile(String operator) {
      if (operator == null) {
         return null;
      }

      MobileState.Operator direct = this.operators.get(operator);
      if (direct != null) {
         return direct;
      }

      String token = ViceCoreState.normalizeToken(operator);
      direct = this.operators.get(token);
      if (direct != null) {
         return direct;
      }

      for (MobileState.Operator op : this.operators.values()) {
         if (op != null && (token.equals(ViceCoreState.normalizeToken(op.displayName)) || token.equals(ViceCoreState.normalizeToken(op.coreCompanyId)))) {
            return op;
         }
      }

      return null;
   }

   public boolean createPlan(String operator, UUID issuer, String plan, MobileState.Limit dm, MobileState.Limit data, String network, boolean internet) {
      if (!this.authorized(operator, issuer)) {
         return false;
      }

      this.plans.put(operator + ":" + plan, new MobileState.Plan(operator, plan, dm, data, network.toUpperCase(Locale.ROOT), internet));
      this.save();
      return true;
   }

   public boolean setPlanRoaming(String operator, UUID issuer, String planName, String mode, int dailyFee, int dataFee, boolean likeHome) {
      if (!this.authorized(operator, issuer)) {
         return false;
      }

      MobileState.Plan p = this.plans.get(operator + ":" + planName);
      if (p == null) {
         return false;
      }

      p.roamingMode = normalizeRoamingMode(mode);
      p.roamingDailyFee = Math.max(0, dailyFee);
      p.roamingDataFee = Math.max(0, dataFee);
      p.roamingLikeHome = likeHome;
      this.save();
      return true;
   }

   public MobileState.Sim issueSim(String operator, UUID issuer, UUID owner, String plan, String requestedNumber) {
      if (!this.authorized(operator, issuer)) {
         return null;
      }

      if (!this.plans.containsKey(operator + ":" + plan)) {
         return null;
      }

      String number = requestedNumber != null && !requestedNumber.isBlank() ? requestedNumber : this.nextNumber();
      if (this.simsByNumber.containsKey(number)) {
         return null;
      }

      MobileState.Sim sim = new MobileState.Sim(number, operator, owner, plan);
      this.simsByNumber.put(number, sim);
      ViceNumberRegistry.registerDomainNumber("mobile.phone_number", number, owner.toString(), number, "vice-mobile", Map.of("operator", operator));
      ViceNumberRegistry.registerDomainNumber(
         "mobile.sim_number", operator + "-" + number, owner.toString(), operator + "-" + number, "vice-mobile", Map.of("operator", operator)
      );
      this.save();
      return sim;
   }

   public MobileState.Sim reissueSim(String operator, UUID issuer, UUID owner, String number) {
      if (!this.authorized(operator, issuer)) {
         return null;
      }

      MobileState.Sim sim = this.simsByNumber.get(number);
      return sim != null && sim.operator.equals(operator) && sim.owner.equals(owner) ? sim : null;
   }

   public boolean transferSim(String number, UUID actor, UUID newOwner) {
      MobileState.Sim sim = this.simsByNumber.get(number);
      if (sim == null || actor == null || newOwner == null) {
         return false;
      }

      if (!sim.owner.equals(actor) && !this.authorized(sim.operator, actor)) {
         return false;
      }

      this.activeSimNumber.entrySet().removeIf(e -> number.equals(e.getValue()));
      sim.owner = newOwner;
      sim.locked = false;
      sim.stolen = false;
      sim.enabled = true;
      this.save();
      return true;
   }

   public boolean lockSim(String number, UUID actor, boolean locked) {
      MobileState.Sim sim = this.simsByNumber.get(number);
      if (sim == null || actor == null) {
         return false;
      }

      if (!sim.owner.equals(actor) && !this.authorized(sim.operator, actor)) {
         return false;
      }

      sim.locked = locked;
      sim.enabled = !locked && !sim.stolen;
      if (locked) {
         this.activeSimNumber.entrySet().removeIf(e -> number.equals(e.getValue()));
      }

      this.save();
      return true;
   }

   public boolean reportSimStolen(String number, UUID actor) {
      MobileState.Sim sim = this.simsByNumber.get(number);
      if (sim == null || actor == null) {
         return false;
      }

      if (!sim.owner.equals(actor) && !this.authorized(sim.operator, actor)) {
         return false;
      }

      sim.stolen = true;
      sim.locked = true;
      sim.enabled = false;
      this.activeSimNumber.entrySet().removeIf(e -> number.equals(e.getValue()));
      this.save();
      this.operatorNotice(number, sim.operator, "SIM " + number + " was reported stolen and locked.");
      return true;
   }

   public String nextNumber() {
      while (this.simsByNumber.containsKey(String.valueOf(this.nextNumber))) {
         this.nextNumber++;
      }

      return String.valueOf(this.nextNumber++);
   }

   public MobileState.Sim activeSim(class_3222 player) {
      return this.activeSim(player.method_5667());
   }

   public MobileState.Sim activeSim(UUID playerId) {
      if (playerId == null) {
         return null;
      }

      String number = this.activeSimNumber.get(playerId);
      MobileState.Sim sim = number == null ? null : this.simsByNumber.get(number);
      if (sim != null && sim.owner != null && sim.owner.equals(playerId)) {
         return sim;
      }

      if (number != null && sim == null) {
         this.activeSimNumber.remove(playerId);
      }

      return null;
   }

   public boolean repairActiveSimFromInventory(class_3222 player) {
      for (int i = 0; i < player.method_31548().method_5439(); i++) {
         class_1799 stack = player.method_31548().method_5438(i);
         String number = SimCardItem.numberFrom(stack);
         MobileState.Sim candidate = this.simsByNumber.get(number);
         if (candidate != null && candidate.owner.equals(player.method_5667())) {
            SimCardItem.migrateLegacyNameData(stack, candidate);
            stack.method_7934(1);
            this.activeSimNumber.put(player.method_5667(), candidate.number);
            this.save();
            this.deliverPending(player);
            MobileOperatorsMod.syncMobileStatus(player);
            return true;
         }
      }

      MobileOperatorsMod.syncMobileStatus(player);
      return false;
   }

   public boolean useSim(class_3222 player, String number) {
      MobileState.Sim sim = this.simsByNumber.get(number);
      if (sim != null && sim.owner.equals(player.method_5667()) && !sim.locked && !sim.stolen && sim.enabled) {
         this.activeSimNumber.put(player.method_5667(), number);
         this.save();
         this.deliverPending(player);
         MobileOperatorsMod.syncMobileStatus(player);
         return true;
      } else {
         return false;
      }
   }

   public boolean clearActiveSim(class_3222 player) {
      this.activeSimNumber.remove(player.method_5667());
      this.save();
      MobileOperatorsMod.syncMobileStatus(player);
      return true;
   }

   public boolean insertSimFromInventory(class_3222 player, String number) {
      MobileState.Sim sim = this.simsByNumber.get(number);
      if (sim != null && sim.owner.equals(player.method_5667()) && !sim.locked && !sim.stolen && sim.enabled) {
         if (number.equals(this.activeSimNumber.get(player.method_5667()))) {
            MobileOperatorsMod.syncMobileStatus(player);
            return true;
         }

         for (int i = 0; i < player.method_31548().method_5439(); i++) {
            class_1799 stack = player.method_31548().method_5438(i);
            if (!stack.method_7960() && stack.method_31574(ModItems.SIM_CARD) && number.equals(SimCardItem.numberFrom(stack))) {
               SimCardItem.migrateLegacyNameData(stack, sim);
               stack.method_7934(1);
               this.activeSimNumber.put(player.method_5667(), number);
               this.save();
               this.deliverPending(player);
               MobileOperatorsMod.syncMobileStatus(player);
               return true;
            }
         }

         MobileOperatorsMod.syncMobileStatus(player);
         return false;
      } else {
         MobileOperatorsMod.syncMobileStatus(player);
         return false;
      }
   }

   public boolean insertSimFromHand(class_3222 player, class_1799 stack, String number) {
      MobileState.Sim sim = this.simsByNumber.get(number);
      if (sim != null && sim.owner.equals(player.method_5667()) && !sim.locked && !sim.stolen && sim.enabled) {
         String old = this.activeSimNumber.get(player.method_5667());
         SimCardItem.migrateLegacyNameData(stack, sim);
         if (old != null && !old.equals(number)) {
            MobileState.Sim oldSim = this.simsByNumber.get(old);
            if (oldSim != null) {
               player.method_31548().method_7394(SimCardItem.create(oldSim.number, oldSim.operator, oldSim.plan, oldSim.owner, oldSim.enabled, null));
            }
         }

         stack.method_7934(1);
         this.activeSimNumber.put(player.method_5667(), number);
         this.save();
         this.deliverPending(player);
         MobileOperatorsMod.syncMobileStatus(player);
         return true;
      } else {
         MobileOperatorsMod.syncMobileStatus(player);
         return false;
      }
   }

   public boolean removeSimToInventory(class_3222 player) {
      String number = this.activeSimNumber.remove(player.method_5667());
      if (number == null) {
         MobileOperatorsMod.syncMobileStatus(player);
         return false;
      }

      MobileState.Sim sim = this.simsByNumber.get(number);
      if (sim != null) {
         player.method_31548().method_7394(SimCardItem.create(sim.number, sim.operator, sim.plan, sim.owner, sim.enabled, null));
      }

      this.save();
      MobileOperatorsMod.syncMobileStatus(player);
      return true;
   }

   public boolean removeAntennaAt(class_1937 world, class_2338 pos) {
      String dim = world.method_27983().method_29177().toString();
      boolean removed = this.antennas.removeIf(a -> a.pos.equals(pos) && a.dimension.equals(dim));
      if (removed) {
         this.save();
      }

      return removed;
   }

   public MobileState.Plan planFor(MobileState.Sim sim) {
      return sim == null ? null : this.plans.get(sim.operator + ":" + sim.plan);
   }

   public MobileState.ConnectionInfo connection(class_3222 player, class_3218 world) {
      MobileState.ConnectionInfo info = this.connection(
         player.method_5667(), player.method_24515(), world.method_27983().method_29177().toString(), CountryCurrencyBridge.countryCodeFor(player)
      );
      this.maybeSendRoamingWelcome(player, info);
      return info;
   }

   public MobileState.ConnectionInfo connection(UUID playerId, class_2338 pos, String dimension) {
      return this.connection(playerId, pos, dimension, null);
   }

   public MobileState.ConnectionInfo connection(UUID playerId, class_2338 pos, String dimension, String playerCountryCode) {
      MobileState.Sim sim = this.activeSim(playerId);
      if (sim == null) {
         return new MobileState.ConnectionInfo(null, "NONE", 0, false, false, "No active SIM");
      }

      if (sim.stolen) {
         return new MobileState.ConnectionInfo(sim.operator, "NONE", 0, false, false, "SIM reported stolen");
      }

      if (sim.locked) {
         return new MobileState.ConnectionInfo(sim.operator, "NONE", 0, false, false, "SIM locked");
      }

      if (!sim.enabled) {
         return new MobileState.ConnectionInfo(sim.operator, "NONE", 0, false, false, "SIM deactivated");
      }

      MobileState.Plan plan = this.planFor(sim);
      if (plan == null) {
         return new MobileState.ConnectionInfo(sim.operator, "NONE", 0, false, false, "No plan");
      }

      MobileState.Coverage cov = this.bestCoverage(pos, dimension, sim.operator);
      boolean roaming = false;
      String servingOperator = sim.operator;
      String roamingCountry = null;
      if (cov == null || cov.signal <= 0) {
         MobileState.RoamingCoverage rc = this.bestRoamingCoverage(pos, dimension, sim.operator, playerCountryCode);
         if (rc != null && plan.roamingAllowed()) {
            cov = rc.coverage;
            roaming = true;
            servingOperator = rc.operator;
            roamingCountry = rc.countryCode;
         }
      }

      if (cov != null && cov.signal > 0) {
         boolean dmOk = plan.dmLimit.unlimited || sim.dmUsed < plan.dmLimit.amount;
         boolean dataOk = plan.internet && (plan.dataLimit.unlimited || sim.dataUsed < plan.dataLimit.amount);
         if (roaming && !plan.roamingLikeHome && plan.roamingDataFee > 0) {
            dataOk = plan.internet;
         }

         return new MobileState.ConnectionInfo(
            sim.operator,
            cov.networkType,
            cov.signal,
            dataOk,
            dmOk,
            null,
            roaming,
            servingOperator,
            roamingCountry,
            CountryCurrencyBridge.currencyForCountry(roamingCountry),
            plan.roamingDailyFee,
            plan.roamingDataFee,
            plan.roamingLikeHome
         );
      } else {
         return new MobileState.ConnectionInfo(sim.operator, "NONE", 0, false, false, "No Service");
      }
   }

   public MobileState.Coverage bestCoverage(class_3218 world, class_2338 playerPos, String operator) {
      return this.bestCoverage(playerPos, world.method_27983().method_29177().toString(), operator);
   }

   public MobileState.Coverage bestCoverage(class_2338 playerPos, String dimension, String operator) {
      if (ViceExpansion072State.INSTANCE.isMobileOperatorOutageActive(operator)) {
         return null;
      }

      MobileState.Coverage best = null;

      for (MobileState.Antenna ant : this.antennas) {
         if (ant.online
            && ant.operator.equals(operator)
            && ant.dimension.equals(dimension)
            && !ViceExpansion072State.INSTANCE.isMobileOperatorOutageActive(ant.operator)) {
            double dist = Math.sqrt(ant.pos.method_10262(playerPos));
            if (!(dist > ant.range)) {
               int signal = (int)Math.max(1.0, 100.0 - dist / Math.max(1, ant.range) * 100.0);
               if (best == null || signal > best.signal) {
                  best = new MobileState.Coverage(ant.networkType, signal);
               }
            }
         }
      }

      return best;
   }

   public MobileState.RoamingCoverage bestRoamingCoverage(class_2338 playerPos, String dimension, String homeOperator, String playerCountryCode) {
      String homeCountry = this.countryForOperator(homeOperator);
      String identityCountry = normalizeCountryCode(blankToDefault(playerCountryCode, homeCountry));
      MobileState.RoamingCoverage best = null;

      for (MobileState.Antenna ant : this.antennas) {
         if (ant.online
            && !ant.operator.equals(homeOperator)
            && ant.dimension.equals(dimension)
            && !ViceExpansion072State.INSTANCE.isMobileOperatorOutageActive(ant.operator)) {
            MobileState.RoamingAgreement ag = this.roamingAgreement(homeOperator, ant.operator);
            if (ag != null && ag.active) {
               String antennaCountry = normalizeCountryCode(blankToDefault(ant.countryCode, this.countryForOperator(ant.operator)));
               if (!antennaCountry.equals(homeCountry) || !antennaCountry.equals(identityCountry)) {
                  double dist = Math.sqrt(ant.pos.method_10262(playerPos));
                  if (!(dist > ant.range)) {
                     int signal = (int)Math.max(1.0, 100.0 - dist / Math.max(1, ant.range) * 100.0);
                     String usableNetwork = lowerNetwork(ant.networkType, ag.maxNetwork);
                     if (best == null || signal > best.coverage.signal) {
                        best = new MobileState.RoamingCoverage(ant.operator, antennaCountry, new MobileState.Coverage(usableNetwork, signal));
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   public int calculatedRange(class_2338 pos, int upgrades) {
      return this.calculatedRange(pos, "5G", upgrades);
   }

   public int calculatedRange(class_2338 pos, String network, int upgrades) {
      int clamped = Math.max(0, Math.min(64, upgrades));
      int base = Math.min(this.maxRangeForNetwork(network), clamped * clamped);
      if (pos.method_10264() >= 200) {
         return base;
      }

      double eff = Math.max(0.1, pos.method_10264() / 200.0);
      return Math.max(1, (int)Math.floor(base * eff));
   }

   public int maxRangeForNetwork(String network) {
      return switch (normalizeNetwork(network)) {
         case "5G" -> 4096;
         case "4G" -> 2048;
         case "3G" -> 1024;
         case "2G" -> 512;
         default -> 1024;
      };
   }

   public String upgradeItemNameForNetwork(String network) {
      return switch (normalizeNetwork(network)) {
         case "5G" -> "diamond blocks";
         case "4G" -> "gold blocks";
         case "3G" -> "iron blocks";
         case "2G" -> "copper blocks";
         default -> "upgrade blocks";
      };
   }

   public boolean addAntenna(String operator, UUID issuer, class_3218 world, class_2338 pos, String network, int upgrades) {
      return this.addAntenna(operator, issuer, world, pos, network, upgrades, this.countryForOperator(operator));
   }

   public boolean addAntenna(String operator, UUID issuer, class_3218 world, class_2338 pos, String network, int upgrades, String countryCode) {
      MobileState.Operator op = this.operatorProfile(operator);
      if (op != null && this.authorized(op.name, issuer)) {
         String normalizedCountry = normalizeCountryCode(blankToDefault(countryCode, this.countryForOperator(operator)));
         if (ViceJurisdictionService.findStateByCode(normalizedCountry) == null) {
            return false;
         }

         String net = normalizeNetwork(network);
         int range = this.calculatedRange(pos, net, upgrades);
         String dim = world.method_27983().method_29177().toString();
         this.antennas.removeIf(a -> a.pos.equals(pos) && a.dimension.equals(dim));
         this.antennas.add(new MobileState.Antenna(pos, op.name, net, dim, range, true, Math.max(0, Math.min(64, upgrades)), normalizedCountry));
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public MobileState.Antenna antennaAt(class_1937 world, class_2338 pos) {
      String dim = world.method_27983().method_29177().toString();

      for (MobileState.Antenna a : this.antennas) {
         if (a.pos.equals(pos) && a.dimension.equals(dim)) {
            return a;
         }
      }

      return null;
   }

   public MobileState.Antenna addDiamonds(class_1937 world, class_2338 pos, int add) {
      return this.addAntennaUpgrades(world, pos, add);
   }

   public MobileState.Antenna addAntennaUpgrades(class_1937 world, class_2338 pos, int add) {
      String dim = world.method_27983().method_29177().toString();

      for (int i = 0; i < this.antennas.size(); i++) {
         MobileState.Antenna a = this.antennas.get(i);
         if (a.pos.equals(pos) && a.dimension.equals(dim)) {
            int upgrades = Math.max(0, Math.min(64, a.diamonds + add));
            MobileState.Antenna n = new MobileState.Antenna(
               a.pos, a.operator, a.networkType, a.dimension, this.calculatedRange(pos, a.networkType, upgrades), true, upgrades, a.countryCode
            );
            this.antennas.set(i, n);
            this.save();
            return n;
         }
      }

      return null;
   }

   public boolean setAntennaCountry(class_1937 world, class_2338 pos, UUID issuer, String countryCode) {
      String normalizedCountry = normalizeCountryCode(countryCode);
      if (ViceJurisdictionService.findStateByCode(normalizedCountry) == null) {
         return false;
      }

      String dim = world.method_27983().method_29177().toString();

      for (int i = 0; i < this.antennas.size(); i++) {
         MobileState.Antenna a = this.antennas.get(i);
         if (a.pos.equals(pos) && a.dimension.equals(dim) && this.authorized(a.operator, issuer)) {
            MobileState.Antenna n = new MobileState.Antenna(a.pos, a.operator, a.networkType, a.dimension, a.range, a.online, a.diamonds, normalizedCountry);
            this.antennas.set(i, n);
            this.save();
            return true;
         }
      }

      return false;
   }

   public boolean setRoamingAgreement(String homeOperator, UUID issuer, String foreignOperator, String maxNetwork) {
      return this.setRoamingAccessAllowed(foreignOperator, issuer, homeOperator, maxNetwork);
   }

   public boolean removeRoamingAgreement(String homeOperator, UUID issuer, String foreignOperator) {
      return this.removeRoamingAccessAllowed(foreignOperator, issuer, homeOperator);
   }

   public boolean setRoamingAccessAllowed(String servingOperator, UUID issuer, String guestOperator, String maxNetwork) {
      if (this.authorized(servingOperator, issuer) && this.operators.containsKey(guestOperator) && !servingOperator.equals(guestOperator)) {
         MobileState.RoamingAgreement ag = new MobileState.RoamingAgreement(guestOperator, servingOperator, normalizeNetwork(maxNetwork), true);
         this.roamingAgreements.put(agreementKey(guestOperator, servingOperator), ag);
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean removeRoamingAccessAllowed(String servingOperator, UUID issuer, String guestOperator) {
      if (!this.authorized(servingOperator, issuer)) {
         return false;
      }

      boolean removed = this.roamingAgreements.remove(agreementKey(guestOperator, servingOperator)) != null;
      if (removed) {
         this.save();
      }

      return removed;
   }

   public MobileState.RoamingAgreement roamingAgreement(String homeOperator, String foreignOperator) {
      return this.roamingAgreements.get(agreementKey(homeOperator, foreignOperator));
   }

   private static String agreementKey(String homeOperator, String foreignOperator) {
      return homeOperator + "->" + foreignOperator;
   }

   public String resolveDialedNumber(MobileState.Sim caller, String dialed) {
      if (dialed != null && !dialed.isBlank()) {
         String raw = dialed.trim().replace(" ", "").replace("-", "");
         if (!raw.startsWith("+") && !raw.startsWith("00")) {
            String callerCountry = caller == null ? null : this.countryForOperator(caller.operator);
            if (raw.startsWith("0")) {
               MobileState.Sim exact = this.simsByNumber.get(raw);
               if (exact == null || callerCountry != null && !this.countryForOperator(exact.operator).equals(callerCountry)) {
                  String legacy = raw.substring(1);
                  MobileState.Sim old = this.simsByNumber.get(legacy);
                  return old == null || callerCountry != null && !this.countryForOperator(old.operator).equals(callerCountry) ? null : old.number;
               } else {
                  return exact.number;
               }
            } else {
               MobileState.Sim exact = this.simsByNumber.get(raw);
               if (exact == null || callerCountry != null && !this.countryForOperator(exact.operator).equals(callerCountry)) {
                  String local = "0" + raw;
                  MobileState.Sim modern = this.simsByNumber.get(local);
                  return modern == null || callerCountry != null && !this.countryForOperator(modern.operator).equals(callerCountry) ? null : modern.number;
               } else {
                  return exact.number;
               }
            }
         } else {
            String rest = raw.startsWith("+") ? raw.substring(1) : raw.substring(2);
            String bestCode = "";
            String bestCountry = null;

            for (Entry<String, String> e : this.countryCallingCodes.entrySet()) {
               String code = normalizeCallingCode(e.getValue());
               if (!code.isBlank() && rest.startsWith(code) && code.length() > bestCode.length()) {
                  bestCode = code;
                  bestCountry = e.getKey();
               }
            }

            if (bestCountry == null) {
               return null;
            }

            String nationalRemainder = rest.substring(bestCode.length());
            String local = nationalRemainder.startsWith("0") ? nationalRemainder : "0" + nationalRemainder;
            MobileState.Sim exact = this.simsByNumber.get(local);
            if (exact != null && this.countryForOperator(exact.operator).equals(bestCountry)) {
               return exact.number;
            }

            MobileState.Sim legacy = this.simsByNumber.get(nationalRemainder);
            if (legacy != null && this.countryForOperator(legacy.operator).equals(bestCountry)) {
               return legacy.number;
            }

            for (MobileState.Sim sim : this.simsByNumber.values()) {
               if (this.countryForOperator(sim.operator).equals(bestCountry) && (sim.number.equals(local) || sim.number.equals(nationalRemainder))) {
                  return sim.number;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public boolean resetSimLimits(String operator, UUID issuer, String number) {
      if (!this.authorized(operator, issuer)) {
         return false;
      } else {
         MobileState.Sim sim = this.simsByNumber.get(number);
         if (sim != null && sim.operator.equals(operator)) {
            sim.dmUsed = 0;
            sim.dataUsed = 0;
            this.save();
            this.operatorNotice(number, operator, "Your plan limits have been reset.");
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean setSimEnabled(String operator, UUID issuer, String number, boolean enabled) {
      if (!this.authorized(operator, issuer)) {
         return false;
      } else {
         MobileState.Sim sim = this.simsByNumber.get(number);
         if (sim != null && sim.operator.equals(operator)) {
            sim.enabled = enabled;
            this.save();
            this.operatorNotice(
               number, operator, enabled ? "Your SIM has been activated again." : "Your SIM has been temporarily deactivated by your operator."
            );
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean consumeData(MobileState.Sim sim, int mb) {
      MobileState.Plan p = this.planFor(sim);
      if (p != null && sim.enabled && p.internet) {
         int amount = Math.max(0, mb);
         if (!p.dataLimit.unlimited && sim.dataUsed + amount > p.dataLimit.amount) {
            return false;
         }

         if (!p.dataLimit.unlimited) {
            sim.dataUsed += amount;
            this.save();
         }

         return true;
      } else {
         return false;
      }
   }

   public MobileState.InternetProfile internetProfile(class_3222 player, class_3218 world) {
      return this.internetProfile(
         player.method_5667(), player.method_24515(), world.method_27983().method_29177().toString(), CountryCurrencyBridge.countryCodeFor(player)
      );
   }

   public MobileState.InternetProfile internetProfile(UUID playerId, class_2338 pos, String dimension, String countryCode) {
      MobileState.ConnectionInfo info = this.connection(playerId, pos, dimension, countryCode);
      MobileState.Sim sim = this.activeSim(playerId);
      MobileState.Plan plan = sim == null ? null : this.planFor(sim);
      int used = sim == null ? 0 : Math.max(0, sim.dataUsed);
      int allowance = plan != null && !plan.dataLimit.unlimited ? Math.max(0, plan.dataLimit.amount) : -1;
      int remaining = allowance < 0 ? -1 : Math.max(0, allowance - used);
      MobileState.NetworkProfile net = networkProfile(info.networkType(), info.signal());
      String reason = null;
      if (sim == null) {
         reason = "No active SIM.";
      } else if (!sim.enabled) {
         reason = "SIM is disabled.";
      } else if (plan == null) {
         reason = "SIM has no valid plan.";
      } else if (!plan.internet) {
         reason = "Plan has no internet service.";
      } else if (info.reason() != null) {
         reason = info.reason();
      } else if (!info.internet()) {
         reason = remaining == 0 ? "Data allowance exhausted." : "Internet is not available on this connection.";
      }

      return new MobileState.InternetProfile(info, sim == null ? null : sim.number, plan == null ? null : plan.name, used, allowance, remaining, net, reason);
   }

   public MobileState.InternetUseResult useInternet(class_3222 player, class_3218 world, String service, int mb, int minSignal, String minNetwork) {
      MobileState.InternetProfile profile = this.internetProfile(player, world);
      int required = Math.max(0, mb);
      if (profile.reason() != null) {
         MobileOperatorsMod.syncMobileStatus(player);
         return new MobileState.InternetUseResult(false, profile.reason(), 0, profile);
      } else if (profile.connection().signal() < Math.max(0, minSignal)) {
         return new MobileState.InternetUseResult(
            false, "Signal too weak for " + service + ": " + profile.connection().signal() + "% < required " + minSignal + "%.", 0, profile
         );
      } else if (networkRank(profile.connection().networkType()) < networkRank(minNetwork)) {
         return new MobileState.InternetUseResult(
            false,
            service + " requires " + normalizeNetwork(minNetwork) + " or better, current network is " + profile.connection().networkType() + ".",
            0,
            profile
         );
      } else if (profile.remainingMb() >= 0 && profile.remainingMb() < required) {
         return new MobileState.InternetUseResult(
            false, "Not enough data for " + service + ": needs " + required + " MB, remaining " + profile.remainingMb() + " MB.", 0, profile
         );
      } else {
         MobileState.Sim sim = this.activeSim(player.method_5667());
         if (sim != null && this.consumeData(sim, required)) {
            MobileState.InternetProfile after = this.internetProfile(player, world);
            MobileOperatorsMod.syncMobileStatus(player);
            return new MobileState.InternetUseResult(true, "OK", required, after);
         } else {
            MobileOperatorsMod.syncMobileStatus(player);
            return new MobileState.InternetUseResult(false, "Could not consume mobile data for " + service + ".", 0, profile);
         }
      }
   }

   public static MobileState.NetworkProfile networkProfile(String network, int signal) {
      String n = normalizeNetwork(network);
      int sig = Math.max(0, Math.min(100, signal));

      double baseDown = switch (n) {
         case "5G" -> 300.0;
         case "4G" -> 50.0;
         case "3G" -> 3.0;
         case "2G" -> 0.12;
         default -> 0.0;
      };

      double baseUp = switch (n) {
         case "5G" -> 80.0;
         case "4G" -> 15.0;
         case "3G" -> 0.75;
         case "2G" -> 0.04;
         default -> 0.0;
      };

      int baseLatency = switch (n) {
         case "5G" -> 25;
         case "4G" -> 55;
         case "3G" -> 160;
         case "2G" -> 650;
         default -> 999;
      };
      double m = sig <= 0 ? 0.0 : 0.1 + sig / 100.0 * 0.9;
      double down = baseDown * m;
      double up = baseUp * m;
      int latency = sig <= 0
         ? 999
         : (int)Math.round(baseLatency + (100 - sig) * ("2G".equals(n) ? 10.0 : ("3G".equals(n) ? 4.0 : ("4G".equals(n) ? 1.4 : 0.8))));
      double var10002 = sig;

      int reliability = Math.max(0, Math.min(100, (int)Math.round(var10002 * switch (n) {
         case "5G" -> 1.0;
         case "4G" -> 0.95;
         case "3G" -> 0.8;
         case "2G" -> 0.55;
         default -> 0.0;
      })));
      String quality = sig <= 0 ? "offline" : (sig < 20 ? "very weak" : (sig < 40 ? "weak" : (sig < 65 ? "usable" : (sig < 85 ? "good" : "excellent"))));
      return new MobileState.NetworkProfile(n, sig, down, up, latency, reliability, quality);
   }

   public static String dataAmount(int mb) {
      if (mb < 0) {
         return "unlimited";
      } else {
         return mb >= 1024 ? String.format(Locale.ROOT, "%.2f GB", mb / 1024.0) : mb + " MB";
      }
   }

   public String formatNumberForViewer(MobileState.Sim viewerSim, String number) {
      MobileState.Sim target = this.simsByNumber.get(number);
      if (target == null) {
         return number;
      } else {
         String targetCountry = this.countryForOperator(target.operator);
         String viewerCountry = viewerSim == null ? targetCountry : this.countryForOperator(viewerSim.operator);
         String local = target.number == null ? number : target.number;
         if (targetCountry.equals(viewerCountry)) {
            return local.startsWith("0") ? local : "0" + local;
         } else {
            String calling = this.countryCallingCodes.get(targetCountry);
            if (calling != null && !calling.isBlank()) {
               String national = local.startsWith("0") ? local.substring(1) : local;
               return "+" + normalizeCallingCode(calling) + national;
            } else {
               return local;
            }
         }
      }
   }

   public String contactLabelFor(MobileState.Sim viewerSim, String number) {
      if (viewerSim != null) {
         for (Entry<String, String> e : viewerSim.contacts.entrySet()) {
            String resolved = this.resolveDialedNumber(viewerSim, e.getValue());
            if (number.equals(e.getValue()) || number.equals(resolved)) {
               return e.getKey();
            }
         }
      }

      return this.formatNumberForViewer(viewerSim, number);
   }

   public String contactNameFor(MobileState.Sim viewerSim, String number) {
      return this.contactLabelFor(viewerSim, number);
   }

   public class_3222 onlineHolder(MinecraftServer server, String number) {
      MobileState.Sim target = this.simsByNumber.get(number);
      if (target == null) {
         return null;
      }

      for (class_3222 p : server.method_3760().method_14571()) {
         if (number.equals(this.activeSimNumber.get(p.method_5667()))) {
            return p;
         }
      }

      return null;
   }

   public boolean consumeDm(MobileState.Sim sim) {
      MobileState.Plan p = this.planFor(sim);
      if (p == null || !sim.enabled) {
         return false;
      }

      if (!p.dmLimit.unlimited && sim.dmUsed >= p.dmLimit.amount) {
         return false;
      }

      if (!p.dmLimit.unlimited) {
         sim.dmUsed++;
         this.save();
      }

      return true;
   }

   public boolean dmLimitJustReached(MobileState.Sim sim) {
      MobileState.Plan p = this.planFor(sim);
      return p != null && !p.dmLimit.unlimited && sim.dmUsed == p.dmLimit.amount;
   }

   public boolean sendOperatorDm(String operator, UUID issuer, String number, String message) {
      if (!this.authorized(operator, issuer)) {
         return false;
      } else {
         String resolved = this.resolveDialedNumber(null, number);
         MobileState.Sim sim = resolved == null ? null : this.simsByNumber.get(resolved);
         if (sim != null && sim.operator.equals(operator)) {
            this.operatorNotice(resolved, operator, message);
            return true;
         } else {
            return false;
         }
      }
   }

   public void rememberReplyTarget(String recipientSim, String senderSim) {
      if (recipientSim != null && !recipientSim.isBlank() && senderSim != null && !senderSim.isBlank()) {
         this.lastReplyBySim.put(recipientSim, senderSim);
      }
   }

   public String lastReplyTargetFor(class_3222 player) {
      MobileState.Sim sim = this.activeSim(player);
      return sim == null ? null : this.lastReplyBySim.get(sim.number);
   }

   public void operatorNotice(String number, String operator, String message) {
      this.sendOrQueue(number, "§d[DM from " + this.displayName(operator) + "] §f" + message);
   }

   public void queueUserDm(String number, String formatted) {
      this.sendOrQueue(number, formatted);
   }

   private void sendOrQueue(String number, String formatted) {
      MobileState.Sim sim = this.simsByNumber.get(number);
      if (sim != null) {
         class_3222 holder = this.server == null ? null : this.onlineHolder(this.server, number);
         if (holder != null) {
            holder.method_7353(class_2561.method_43470(formatted), false);
         } else {
            sim.pending.add(formatted);
         }

         this.save();
      }
   }

   public void deliverPending(class_3222 player) {
      MobileState.Sim sim = this.activeSim(player);
      if (sim != null && !sim.pending.isEmpty()) {
         for (String msg : new ArrayList<>(sim.pending)) {
            player.method_7353(class_2561.method_43470(msg), false);
         }

         sim.pending.clear();
         this.save();
      }
   }

   private void maybeSendRoamingWelcome(class_3222 player, MobileState.ConnectionInfo info) {
      MobileState.Sim sim = this.activeSim(player);
      if (sim != null) {
         if (info != null && info.roaming()) {
            String country = normalizeCountryCode(info.roamingCountryCode());
            String serving = info.servingOperator();
            if (!country.equals(sim.lastRoamingCountryCode) || !Objects.equals(serving, sim.lastRoamingOperator) || sim.lastRoamingWelcomeMillis <= 0L) {
               sim.lastRoamingCountryCode = country;
               sim.lastRoamingOperator = serving;
               sim.lastRoamingWelcomeMillis = System.currentTimeMillis();
               this.save();
               String fullCountryName = CountryCurrencyBridge.countryName(country, this.server);
               String servingDisplayName = this.displayName(serving);
               String network = normalizeNetwork(info.networkType());
               String roamingText;
               if (info.likeHome()) {
                  roamingText = "You can use your plan just like at home.";
               } else {
                  String currency = blankToDefault(info.currency(), CountryCurrencyBridge.currencyForCountry(country));
                  roamingText = "Roaming fees: " + info.roamingDailyFee() + " " + currency + "/day, " + info.roamingDataFee() + " " + currency + "/MB.";
               }

               String message = "Welcome to "
                  + fullCountryName
                  + "!\nYou are connected to the "
                  + network
                  + " network of "
                  + servingDisplayName
                  + ".\n"
                  + roamingText;
               this.operatorNotice(sim.number, sim.operator, message);
            }
         } else {
            if (sim.lastRoamingCountryCode != null || sim.lastRoamingOperator != null) {
               sim.lastRoamingCountryCode = null;
               sim.lastRoamingOperator = null;
               this.save();
            }
         }
      }
   }

   public static String normalizeCountryCode(String c) {
      return c != null && !c.isBlank() ? c.trim().toUpperCase(Locale.ROOT) : "XX";
   }

   public static String normalizeCallingCode(String c) {
      return c == null ? "" : c.trim().replace("+", "").replaceFirst("^00", "").replaceAll("[^0-9]", "");
   }

   public static String normalizeNetwork(String n) {
      String v = n == null ? "4G" : n.trim().toUpperCase(Locale.ROOT);

      return switch (v) {
         case "2G", "3G", "4G", "5G" -> v;
         default -> "4G";
      };
   }

   public static int networkRank(String n) {
      return switch (normalizeNetwork(n)) {
         case "5G" -> 5;
         case "4G" -> 4;
         case "3G" -> 3;
         case "2G" -> 2;
         default -> 0;
      };
   }

   public static String lowerNetwork(String a, String b) {
      return networkRank(a) <= networkRank(b) ? normalizeNetwork(a) : normalizeNetwork(b);
   }

   private static String blankToDefault(String s, String def) {
      return s != null && !s.isBlank() ? s : def;
   }

   private static String normalizeRoamingMode(String mode) {
      if (mode == null) {
         return "disabled";
      }

      String m = mode.toLowerCase(Locale.ROOT);
      return !m.equals("enabled") && !m.equals("on") && !m.equals("roam") && !m.equals("likehome") && !m.equals("like_at_home") ? "disabled" : m;
   }

   public record Antenna(class_2338 pos, String operator, String networkType, String dimension, int range, boolean online, int diamonds, String countryCode) {
      public Antenna(class_2338 pos, String operator, String networkType, String dimension, int range, boolean online, int diamonds) {
         this(pos, operator, networkType, dimension, range, online, diamonds, "XX");
      }
   }

   private static class AntennaData {
      int x;
      int y;
      int z;
      int range;
      int diamonds;
      int upgrades;
      String operator;
      String networkType;
      String dimension;
      String countryCode;
      boolean online;
   }

   public record ConnectionInfo(
      String operator,
      String networkType,
      int signal,
      boolean internet,
      boolean dm,
      String reason,
      boolean roaming,
      String servingOperator,
      String roamingCountryCode,
      String currency,
      int roamingDailyFee,
      int roamingDataFee,
      boolean likeHome
   ) {
      public ConnectionInfo(String operator, String networkType, int signal, boolean internet, boolean dm, String reason) {
         this(operator, networkType, signal, internet, dm, reason, false, operator, null, null, 0, 0, false);
      }
   }

   public record Coverage(String networkType, int signal) {
   }

   public record InternetProfile(
      MobileState.ConnectionInfo connection,
      String simNumber,
      String planName,
      int usedMb,
      int allowanceMb,
      int remainingMb,
      MobileState.NetworkProfile network,
      String reason
   ) {
   }

   public record InternetUseResult(boolean success, String message, int consumedMb, MobileState.InternetProfile profile) {
   }

   public record Limit(boolean unlimited, int amount) {
      public static MobileState.Limit parse(String s) {
         if (s.equalsIgnoreCase("unlimited") || s.equalsIgnoreCase("∞")) {
            return new MobileState.Limit(true, -1);
         } else {
            return s.equalsIgnoreCase("none")
               ? new MobileState.Limit(false, 0)
               : new MobileState.Limit(false, Math.max(0, Integer.parseInt(s.replaceAll("[^0-9]", ""))));
         }
      }

      public String display() {
         return this.unlimited ? "unlimited" : String.valueOf(this.amount);
      }
   }

   public record NetworkProfile(String networkType, int signal, double downMbps, double upMbps, int latencyMs, int reliability, String quality) {
   }

   public static class Operator {
      public final String name;
      public UUID owner;
      public final Set<UUID> authorized = new HashSet<>();
      public String displayName;
      public String countryCode = "XX";
      public String coreCompanyId;
      public String jurisdictionId;

      public Operator(String name, UUID owner) {
         this.name = name;
         this.owner = owner;
         this.displayName = name;
      }
   }

   private static class OperatorData {
      String name;
      String displayName;
      String countryCode;
      String coreCompanyId;
      String jurisdictionId;
      String owner;
      List<String> authorized = new ArrayList<>();
   }

   public static class Plan {
      public final String operator;
      public final String name;
      public final String maxNetwork;
      public final MobileState.Limit dmLimit;
      public final MobileState.Limit dataLimit;
      public final boolean internet;
      public String roamingMode = "disabled";
      public int roamingDailyFee = 0;
      public int roamingDataFee = 0;
      public boolean roamingLikeHome = false;

      public Plan(String operator, String name, MobileState.Limit dmLimit, MobileState.Limit dataLimit, String maxNetwork, boolean internet) {
         this.operator = operator;
         this.name = name;
         this.dmLimit = dmLimit;
         this.dataLimit = dataLimit;
         this.maxNetwork = maxNetwork;
         this.internet = internet;
      }

      public boolean roamingAllowed() {
         return !"disabled".equalsIgnoreCase(this.roamingMode);
      }
   }

   private static class PlanData {
      String operator;
      String name;
      String maxNetwork;
      String roamingMode;
      boolean dmUnlimited;
      boolean dataUnlimited;
      boolean internet;
      boolean roamingLikeHome;
      int dmAmount;
      int dataAmount;
      int roamingDailyFee;
      int roamingDataFee;
   }

   public static class RoamingAgreement {
      public final String homeOperator;
      public final String foreignOperator;
      public final String maxNetwork;
      public boolean active;

      public RoamingAgreement(String homeOperator, String foreignOperator, String maxNetwork, boolean active) {
         this.homeOperator = homeOperator;
         this.foreignOperator = foreignOperator;
         this.maxNetwork = MobileState.normalizeNetwork(maxNetwork);
         this.active = active;
      }
   }

   private static class RoamingAgreementData {
      String homeOperator;
      String foreignOperator;
      String maxNetwork;
      boolean active = true;
   }

   public record RoamingCoverage(String operator, String countryCode, MobileState.Coverage coverage) {
   }

   private static class SaveData {
      int schemaVersion = 1;
      int nextNumber = 5550000;
      List<MobileState.OperatorData> operators = new ArrayList<>();
      List<MobileState.PlanData> plans = new ArrayList<>();
      List<MobileState.SimData> sims = new ArrayList<>();
      Map<String, String> active = new HashMap<>();
      List<MobileState.AntennaData> antennas = new ArrayList<>();
      List<MobileState.RoamingAgreementData> roamingAgreements = new ArrayList<>();
      Map<String, String> countryCallingCodes = new HashMap<>();
      Map<String, Map<String, Object>> addonData = new HashMap<>();
   }

   public static class Sim {
      public final String number;
      public final String operator;
      public final String plan;
      public UUID owner;
      public final Map<String, String> contacts = new HashMap<>();
      public final List<String> pending = new ArrayList<>();
      public int dmUsed = 0;
      public int dataUsed = 0;
      public boolean enabled = true;
      public boolean locked = false;
      public boolean stolen = false;
      public String lastRoamingCountryCode = null;
      public String lastRoamingOperator = null;
      public long lastRoamingWelcomeMillis = 0L;

      public Sim(String number, String operator, UUID owner, String plan) {
         this.number = number;
         this.operator = operator;
         this.owner = owner;
         this.plan = plan;
      }
   }

   private static class SimData {
      String number;
      String operator;
      String owner;
      String plan;
      String lastRoamingCountryCode;
      String lastRoamingOperator;
      long lastRoamingWelcomeMillis;
      int dmUsed;
      int dataUsed;
      boolean enabled = true;
      boolean locked = false;
      boolean stolen = false;
      Map<String, String> contacts = new HashMap<>();
      List<String> pending = new ArrayList<>();
   }
}
