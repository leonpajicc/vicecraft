package com.leon.viceproperty;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.CoreAuthorityService;
import com.leon.vicecore.api.ViceDisplayApi;
import com.leon.vicecore.api.ViceLocationApi;
import com.leon.vicecore.api.ViceOpOverrideService;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.api.ViceSuggestionApi;
import com.leon.vicecore.command.ViceCommandRoot;
import com.leon.viceeconomy.api.ViceEconomyApi;
import com.leon.viceeconomy.data.MoneyState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class PropertyAddon implements ModInitializer {
   public static final String MOD_ID = "vice-property";
   public static final String MOD_VERSION = "0.7.2-beta";
   private int ticks;

   public void onInitialize() {
      System.out.println("[VICE Property] Registered property/land registry/address provider v0.7.2-beta");
      ViceCoreState.INSTANCE.integrationRegistry.register("property", "vice-property", "0.7.2-beta");
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> {
         PropertyState.INSTANCE.attachServer(server);
         AddressState.INSTANCE.attachServer(server);
      });
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> {
         PropertyState.INSTANCE.save();
         AddressState.INSTANCE.save();
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (++this.ticks >= 200) {
            this.ticks = 0;
            PropertyState.INSTANCE.save();
            AddressState.INSTANCE.save();
         }
      });
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(d, r, e) -> register(d));
   }

   private static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register(propertyRoot("property"));
      d.register(propertyRoot("prop"));
      d.register(addressRoot());
      d.register(companyPropertyRoot());
      ViceCommandRoot.aliases(d, "property", "property", "address", "address");
   }

   private static LiteralArgumentBuilder<CommandSourceStack> propertyRoot(String name) {
      LiteralArgumentBuilder<CommandSourceStack> property = Commands.literal(name);
      property.then(
         Commands.literal("register")
            .then(
               Commands.argument("territoryId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestTerritories)
                  .then(
                     Commands.argument("type", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestPropertyTypes)
                        .then(
                           Commands.argument("owner", StringArgumentType.string())
                              .suggests(PropertyAddon::suggestOwnerRefs)
                              .executes(c -> registerProperty(c, StringArgumentType.getString(c, "owner")))
                        )
                  )
            )
      );
      property.then(
         Commands.literal("register-player")
            .then(
               Commands.argument("territoryId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestTerritories)
                  .then(
                     Commands.argument("type", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestPropertyTypes)
                        .then(
                           Commands.argument("player", StringArgumentType.word())
                              .executes(c -> registerProperty(c, "player:" + StringArgumentType.getString(c, "player")))
                        )
                  )
            )
      );
      property.then(
         Commands.literal("register-institution")
            .then(
               Commands.argument("territoryId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestTerritories)
                  .then(
                     Commands.argument("type", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestPropertyTypes)
                        .then(
                           Commands.argument("institution", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestInstitutionIds)
                              .executes(c -> registerProperty(c, "institution:" + StringArgumentType.getString(c, "institution")))
                        )
                  )
            )
      );
      property.then(
         Commands.literal("register-company")
            .then(
               Commands.argument("territoryId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestTerritories)
                  .then(
                     Commands.argument("type", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestPropertyTypes)
                        .then(
                           Commands.argument("company", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestInstitutionIds)
                              .executes(c -> registerProperty(c, "company:" + StringArgumentType.getString(c, "company")))
                        )
                  )
            )
      );
      property.then(
         Commands.literal("register-authority")
            .then(
               Commands.argument("territoryId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestTerritories)
                  .then(
                     Commands.argument("type", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestPropertyTypes)
                        .then(
                           Commands.argument("authority", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestInstitutionIds)
                              .executes(c -> registerProperty(c, "authority:" + StringArgumentType.getString(c, "authority")))
                        )
                  )
            )
      );
      property.then(
         ((LiteralArgumentBuilder)Commands.literal("info").executes(PropertyAddon::infoHere))
            .then(Commands.argument("propertyId", StringArgumentType.word()).suggests(PropertyAddon::suggestProperties).executes(c -> {
               PropertyState.PropertyRecord p = getProperty(c, "propertyId");
               if (p == null) {
                  msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
                  return 0;
               } else {
                  UUID actor = actorUuid((CommandSourceStack)c.getSource());
                  if (actor != null && !PropertyPermissionService.canViewProperty(actor, p) && !admin((CommandSourceStack)c.getSource())) {
                     msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.VIEW));
                     return 0;
                  } else {
                     msg((CommandSourceStack)c.getSource(), detail(p));
                     return 1;
                  }
               }
            }))
      );
      property.then(
         Commands.literal("owner")
            .then(Commands.argument("propertyId", StringArgumentType.word()).suggests(PropertyAddon::suggestProperties).executes(c -> {
               PropertyState.PropertyRecord p = getProperty(c, "propertyId");
               msg((CommandSourceStack)c.getSource(), p == null ? "§cUnknown property." : ownerLine(p));
               return p == null ? 0 : 1;
            }))
      );
      property.then(
         Commands.literal("currency")
            .then(
               Commands.literal("diagnose")
                  .then(
                     Commands.argument("propertyId", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestProperties)
                        .executes(PropertyAddon::diagnoseCurrency)
                  )
            )
      );
      LiteralArgumentBuilder<CommandSourceStack> list = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("list").executes(c -> {
         PropertyState.INSTANCE.properties.values().forEach(p -> msg((CommandSourceStack)c.getSource(), line(p)));
         return 1;
      });
      list.then(
         Commands.literal("owner")
            .then(Commands.argument("owner", StringArgumentType.string()).suggests(PropertyAddon::suggestOwnerRefs).executes(c -> {
               String o = StringArgumentType.getString(c, "owner");
               PropertyState.INSTANCE.properties.values().stream().filter(p -> ownerMatches(p, o)).forEach(p -> msg((CommandSourceStack)c.getSource(), line(p)));
               return 1;
            }))
      );
      property.then(list);
      property.then(
         Commands.literal("value")
            .then(
               ((LiteralArgumentBuilder)Commands.literal("set").requires(PropertyAddon::admin))
                  .then(
                     Commands.argument("propertyId", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestProperties)
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("amount", LongArgumentType.longArg(0L)).executes(c -> setValue(c, null)))
                              .then(
                                 Commands.argument("currency", StringArgumentType.word())
                                    .suggests(PropertyAddon::suggestCurrencies)
                                    .executes(c -> setValue(c, StringArgumentType.getString(c, "currency")))
                              )
                        )
                  )
            )
      );
      LiteralArgumentBuilder<CommandSourceStack> sale = Commands.literal("sale");
      sale.then(
         Commands.literal("list")
            .then(
               Commands.argument("propertyId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestProperties)
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("price", LongArgumentType.longArg(0L)).executes(c -> listForSale(c, null)))
                        .then(
                           Commands.argument("currency", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestCurrencies)
                              .executes(c -> listForSale(c, StringArgumentType.getString(c, "currency")))
                        )
                  )
            )
      );
      sale.then(
         Commands.literal("buy")
            .then(
               Commands.argument("propertyId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestProperties)
                  .then(Commands.argument("buyerAccount", StringArgumentType.word()).executes(PropertyAddon::buy))
            )
      );
      sale.then(
         ((LiteralArgumentBuilder)Commands.literal("buy-for").requires(PropertyAddon::admin))
            .then(
               Commands.argument("propertyId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestProperties)
                  .then(
                     Commands.argument("buyer", StringArgumentType.word())
                        .then(Commands.argument("buyerAccount", StringArgumentType.word()).executes(PropertyAddon::buyFor))
                  )
            )
      );
      property.then(sale);
      property.then(
         Commands.literal("lease")
            .then(
               Commands.literal("create")
                  .then(
                     Commands.argument("propertyId", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestProperties)
                        .then(
                           Commands.argument("tenantPlayer", StringArgumentType.word())
                              .then(
                                 Commands.argument("days", LongArgumentType.longArg(1L))
                                    .then(
                                       ((RequiredArgumentBuilder)Commands.argument("rent", LongArgumentType.longArg(0L)).executes(c -> lease(c, null)))
                                          .then(
                                             Commands.argument("currency", StringArgumentType.word())
                                                .suggests(PropertyAddon::suggestCurrencies)
                                                .executes(c -> lease(c, StringArgumentType.getString(c, "currency")))
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      LiteralArgumentBuilder<CommandSourceStack> unit = Commands.literal("unit");
      unit.then(
         Commands.literal("create")
            .then(
               Commands.argument("propertyId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestProperties)
                  .then(Commands.argument("unitName", StringArgumentType.greedyString()).executes(PropertyAddon::createUnit))
            )
      );
      unit.then(
         Commands.literal("set-rent")
            .then(
               Commands.argument("unitId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestUnits)
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("amount", LongArgumentType.longArg(0L)).executes(c -> setUnitRent(c, null)))
                        .then(
                           Commands.argument("currency", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestCurrencies)
                              .executes(c -> setUnitRent(c, StringArgumentType.getString(c, "currency")))
                        )
                  )
            )
      );
      property.then(unit);
      LiteralArgumentBuilder<CommandSourceStack> leaseRoot = Commands.literal("lease");
      leaseRoot.then(
         Commands.literal("create")
            .then(
               Commands.argument("unitId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestUnits)
                  .then(
                     Commands.argument("tenant", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestOwnerRefs)
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("rent", LongArgumentType.longArg(0L)).executes(c -> leaseUnit(c, null)))
                              .then(
                                 Commands.argument("currency", StringArgumentType.word())
                                    .suggests(PropertyAddon::suggestCurrencies)
                                    .executes(c -> leaseUnit(c, StringArgumentType.getString(c, "currency")))
                              )
                        )
                  )
            )
      );
      leaseRoot.then(
         Commands.literal("terminate")
            .then(Commands.argument("leaseId", StringArgumentType.word()).suggests(PropertyAddon::suggestLeases).executes(PropertyAddon::terminateLease))
      );
      property.then(leaseRoot);
      LiteralArgumentBuilder<CommandSourceStack> rights = Commands.literal("rights");
      rights.then(
         Commands.literal("grant")
            .then(
               Commands.argument("propertyId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestProperties)
                  .then(
                     Commands.argument("target", StringArgumentType.string())
                        .suggests(PropertyAddon::suggestOwnerRefs)
                        .then(Commands.argument("right", StringArgumentType.word()).suggests(PropertyAddon::suggestRights).executes(c -> rights(c, true)))
                  )
            )
      );
      rights.then(
         Commands.literal("revoke")
            .then(
               Commands.argument("propertyId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestProperties)
                  .then(
                     Commands.argument("target", StringArgumentType.string())
                        .suggests(PropertyAddon::suggestOwnerRefs)
                        .then(Commands.argument("right", StringArgumentType.word()).suggests(PropertyAddon::suggestRights).executes(c -> rights(c, false)))
                  )
            )
      );
      property.then(rights);
      LiteralArgumentBuilder<CommandSourceStack> access = Commands.literal("access");
      access.then(
         Commands.literal("grant")
            .then(
               Commands.argument("propertyId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestProperties)
                  .then(
                     Commands.argument("playerOrOwnerRef", StringArgumentType.string())
                        .suggests(PropertyAddon::suggestOwnerRefs)
                        .then(
                           Commands.argument("right", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestAccessRights)
                              .executes(c -> propertyAccess(c, true))
                        )
                  )
            )
      );
      access.then(
         Commands.literal("revoke")
            .then(
               Commands.argument("propertyId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestProperties)
                  .then(
                     Commands.argument("playerOrOwnerRef", StringArgumentType.string())
                        .suggests(PropertyAddon::suggestOwnerRefs)
                        .then(
                           Commands.argument("right", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestAccessRights)
                              .executes(c -> propertyAccess(c, false))
                        )
                  )
            )
      );
      access.then(
         Commands.literal("list")
            .then(
               Commands.argument("propertyId", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestProperties)
                  .executes(PropertyAddon::propertyAccessList)
            )
      );
      property.then(access);
      property.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("address")
                  .then(
                     Commands.literal("set-home")
                        .then(
                           Commands.argument("propertyId", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestProperties)
                              .executes(PropertyAddon::setHomeAddress)
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("set-company").requires(PropertyAddon::admin))
                     .then(
                        Commands.argument("propertyId", StringArgumentType.word())
                           .suggests(PropertyAddon::suggestProperties)
                           .then(
                              Commands.argument("institution", StringArgumentType.word())
                                 .suggests(PropertyAddon::suggestInstitutionIds)
                                 .executes(c -> setInstitutionAddress(c, "COMPANY"))
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("set-institution").requires(PropertyAddon::admin))
                  .then(
                     Commands.argument("propertyId", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestProperties)
                        .then(
                           Commands.argument("institution", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestInstitutionIds)
                              .executes(c -> setInstitutionAddress(c, "INSTITUTION"))
                        )
                  )
            )
      );
      return property;
   }

   private static LiteralArgumentBuilder<CommandSourceStack> addressRoot() {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("address");
      root.then(Commands.literal("me").executes(c -> {
         ServerPlayer p;
         try {
            p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         } catch (Exception ex) {
            msg((CommandSourceStack)c.getSource(), "§cRun this as a player.");
            return 0;
         }

         AddressState.AddressRecord r = AddressState.INSTANCE.current.get(AddressState.key("PLAYER", p.getStringUUID()));
         if (r == null) {
            r = AddressState.INSTANCE.current.get(AddressState.key("PLAYER", p.getName().getString()));
         }

         msg((CommandSourceStack)c.getSource(), r == null ? "§eYou have no registered residential address." : formatAddressRecord(r, true));
         return r == null ? 0 : 1;
      }));
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("player").requires(PropertyAddon::admin))
            .then(
               Commands.argument("player", StringArgumentType.word()).executes(c -> showAddress(c, "PLAYER", StringArgumentType.getString(c, "player")))
            )
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("institution").requires(PropertyAddon::admin))
            .then(
               Commands.argument("institution", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestInstitutionIds)
                  .executes(c -> showAddress(c, "INSTITUTION", StringArgumentType.getString(c, "institution")))
            )
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("company").requires(PropertyAddon::admin))
            .then(
               Commands.argument("institution", StringArgumentType.word())
                  .suggests(PropertyAddon::suggestInstitutionIds)
                  .executes(c -> showAddress(c, "COMPANY", StringArgumentType.getString(c, "institution")))
            )
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("history").requires(PropertyAddon::admin))
                  .then(
                     Commands.literal("player")
                        .then(
                           Commands.argument("player", StringArgumentType.word())
                              .executes(c -> showAddressHistory(c, "PLAYER", StringArgumentType.getString(c, "player")))
                        )
                  ))
               .then(
                  Commands.literal("institution")
                     .then(
                        Commands.argument("institution", StringArgumentType.word())
                           .suggests(PropertyAddon::suggestInstitutionIds)
                           .executes(c -> showAddressHistory(c, "INSTITUTION", StringArgumentType.getString(c, "institution")))
                     )
               ))
            .then(
               Commands.literal("company")
                  .then(
                     Commands.argument("institution", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestInstitutionIds)
                        .executes(c -> showAddressHistory(c, "COMPANY", StringArgumentType.getString(c, "institution")))
                  )
            )
      );
      return root;
   }

   private static LiteralArgumentBuilder<CommandSourceStack> companyPropertyRoot() {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("company");
      root.then(
         Commands.literal("address")
            .then(
               Commands.literal("set-from-property")
                  .then(
                     Commands.argument("company", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::companies)
                        .then(
                           Commands.argument("propertyId", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestProperties)
                              .executes(PropertyAddon::companyAddressFromProperty)
                        )
                  )
            )
      );
      LiteralArgumentBuilder<CommandSourceStack> premises = Commands.literal("premises");
      premises.then(
         Commands.literal("add")
            .then(
               Commands.argument("company", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::companies)
                  .then(
                     Commands.argument("propertyId", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestProperties)
                        .then(
                           Commands.argument("type", StringArgumentType.word())
                              .suggests(PropertyAddon::suggestPremisesTypes)
                              .executes(c -> companyPremises(c, true))
                        )
                  )
            )
      );
      premises.then(
         Commands.literal("remove")
            .then(
               Commands.argument("company", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::companies)
                  .then(
                     Commands.argument("propertyId", StringArgumentType.word())
                        .suggests(PropertyAddon::suggestProperties)
                        .executes(c -> companyPremises(c, false))
                  )
            )
      );
      premises.then(
         Commands.literal("list")
            .then(
               Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).executes(PropertyAddon::companyPremisesList)
            )
      );
      root.then(premises);
      return root;
   }

   private static PropertyState.PropertyRecord getProperty(CommandContext<CommandSourceStack> c, String arg) {
      return PropertyState.INSTANCE.properties.get(StringArgumentType.getString(c, arg));
   }

   private static int infoHere(CommandContext<CommandSourceStack> c) {
      ServerPlayer p;
      try {
         p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      } catch (Exception ex) {
         msg((CommandSourceStack)c.getSource(), "§cConsole must use /property info <propertyId>.");
         return 0;
      }

      ViceLocationApi.ViceLocationInfo loc = ViceLocationApi.getLocationAt(((CommandSourceStack)c.getSource()).getLevel(), p.blockPosition());
      PropertyState.PropertyRecord pr = propertyForTerritories(loc.unit(), loc.building(), loc.propertyPlot());
      if (pr == null) {
         msg((CommandSourceStack)c.getSource(), "§eNo registered property at your current position.");
         return 0;
      } else {
         msg((CommandSourceStack)c.getSource(), detail(pr));
         return 1;
      }
   }

   private static PropertyState.PropertyRecord propertyForTerritories(ViceCoreState.Territory... territories) {
      for (ViceCoreState.Territory t : territories) {
         if (t != null && t.metadata != null) {
            String id = t.metadata.get("propertyId");
            if (id != null && PropertyState.INSTANCE.properties.containsKey(id)) {
               return PropertyState.INSTANCE.properties.get(id);
            }
         }
      }

      return null;
   }

   private static int registerProperty(CommandContext<CommandSourceStack> c, String ownerInput) {
      String tid = StringArgumentType.getString(c, "territoryId");
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(tid);
      if (t == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown territory.");
         return 0;
      }

      if (!CoreAuthorityService.canRegisterProperty((CommandSourceStack)c.getSource(), tid)) {
         msg(
            (CommandSourceStack)c.getSource(),
            "§cAccess denied: You are not authorized to register property in this municipality.\n§7"
               + CoreAuthorityService.explainPropertyRegistration((CommandSourceStack)c.getSource(), tid)
         );
         return 0;
      }

      PropertyState.PropertyRecord p = new PropertyState.PropertyRecord();
      p.id = ViceCoreState.stableId("property", tid, PropertyState.INSTANCE.properties.keySet());
      p.propertyNumber = "PROP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
      p.territoryId = tid;
      p.jurisdictionId = t.jurisdictionId;

      try {
         p.type = PropertyState.PropertyType.valueOf(StringArgumentType.getString(c, "type").toUpperCase(Locale.ROOT));
      } catch (Exception ex) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property type.");
         return 0;
      }

      p.currency = "";
      if (!applyOwner(c, p, t, ownerInput)) {
         return 0;
      }

      p.createdTimestamp = p.updatedTimestamp = ViceCoreState.now();
      PropertyState.INSTANCE.properties.put(p.id, p);
      t.metadata.put("propertyId", p.id);
      grantDefaults(t, p);
      ViceCoreState.DocumentRecord deed = ViceCoreState.INSTANCE
         .createDocument(
            ViceCoreState.DocumentType.CONTRACT,
            null,
            p.id,
            (PropertyPermissionService.ownerRef(p).startsWith("company:") ? "Company Property Deed " : "Property Registry Record ") + p.propertyNumber,
            null,
            "",
            "vice-property"
         );
      p.metadata.put("deedDocumentId", deed.id);
      PropertyPermissionService.audit(
         actor((CommandSourceStack)c.getSource()),
         PropertyPermissionService.ownerRef(p).startsWith("company:") ? "company.property.registered" : "property.registered",
         p,
         Map.of("deed", deed.id, "territory", tid, "type", p.type.name())
      );
      ViceCoreState.INSTANCE.markTerritoriesDirty();
      PropertyState.INSTANCE.save();
      msg(
         (CommandSourceStack)c.getSource(),
         "§aProperty registered: §f" + displayProperty(p) + "\n" + ownerLine(p) + "\n" + currencyLine(p) + "\n§8Command ref: " + p.id
      );
      return 1;
   }

   private static boolean applyOwner(CommandContext<CommandSourceStack> c, PropertyState.PropertyRecord p, ViceCoreState.Territory t, String ownerInput) {
      PropertyAddon.OwnerRef owner = parseOwner(ownerInput);
      if (owner.kind.equals("player")) {
         ServerPlayer online = ((CommandSourceStack)c.getSource()).getServer().getPlayerList().getPlayerByName(owner.idOrName);
         p.legalOwnerPlayerUuid = online == null ? owner.idOrName : online.getStringUUID();
         p.legalOwnerInstitutionId = null;
         p.metadata.put("legalOwnerPlayerName", online == null ? owner.idOrName : online.getName().getString());
         p.metadata.put("legalOwnerType", "PLAYER");
         p.metadata.put("legalOwnerDisplay", online == null ? owner.idOrName : online.getName().getString());
         p.metadata.put("ownerRef", "player:" + p.legalOwnerPlayerUuid);
         t.legalOwnerPlayerUuid = p.legalOwnerPlayerUuid;
         t.legalOwnerInstitutionId = null;
         return true;
      } else {
         String instId = owner.idOrName;
         ViceCoreState.Institution inst = ViceCoreState.INSTANCE.institutions.get(instId);
         if (inst == null) {
            msg((CommandSourceStack)c.getSource(), "§cUnknown institution/company/authority. Use autocomplete and create the Core institution first.");
            return false;
         } else {
            p.legalOwnerPlayerUuid = null;
            p.legalOwnerInstitutionId = instId;
            p.metadata.put("legalOwnerType", owner.kind.toUpperCase(Locale.ROOT));
            p.metadata.put("legalOwnerDisplay", displayInstitution(instId));
            p.metadata.put("ownerRef", (owner.kind.equals("company") ? "company:" : "institution:") + instId);
            t.legalOwnerPlayerUuid = null;
            t.legalOwnerInstitutionId = instId;
            return true;
         }
      }
   }

   private static PropertyAddon.OwnerRef parseOwner(String input) {
      if (input != null && !input.isBlank()) {
         String raw = input.trim();
         int idx = raw.indexOf(58);
         if (idx > 0) {
            String kind = raw.substring(0, idx).toLowerCase(Locale.ROOT);
            String id = raw.substring(idx + 1);
            if (kind.equals("institution") || kind.equals("company") || kind.equals("authority")) {
               return new PropertyAddon.OwnerRef(kind, id);
            }

            if (kind.equals("player")) {
               return new PropertyAddon.OwnerRef("player", id);
            }
         }

         return new PropertyAddon.OwnerRef("player", raw);
      } else {
         return new PropertyAddon.OwnerRef("player", "?");
      }
   }

   private static void grantDefaults(ViceCoreState.Territory t, PropertyState.PropertyRecord p) {
      String target = PropertyPermissionService.ownerRef(p);

      for (ViceCoreState.TerritoryRight r : List.of(
         ViceCoreState.TerritoryRight.BUILD,
         ViceCoreState.TerritoryRight.DESTROY,
         ViceCoreState.TerritoryRight.INTERACT,
         ViceCoreState.TerritoryRight.CONTAINER_ACCESS,
         ViceCoreState.TerritoryRight.DOOR_ACCESS,
         ViceCoreState.TerritoryRight.MANAGE_MEMBERS,
         ViceCoreState.TerritoryRight.SELL,
         ViceCoreState.TerritoryRight.LEASE,
         ViceCoreState.TerritoryRight.TRANSFER
      )) {
         ViceCoreState.INSTANCE.grantTerritoryRight(t.id, target, r, "vice-property");
      }
   }

   private static int setValue(CommandContext<CommandSourceStack> c, String requestedCurrency) {
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      }

      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canEditProperty(actor, p)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.EDIT));
         return 0;
      }

      String currency = currencyForOperation((CommandSourceStack)c.getSource(), p, requestedCurrency);
      if (currency == null) {
         return 0;
      }

      p.assessedValue = LongArgumentType.getLong(c, "amount");
      p.currency = "";
      p.updatedTimestamp = ViceCoreState.now();
      PropertyState.INSTANCE.save();
      PropertyPermissionService.audit(
         actor((CommandSourceStack)c.getSource()), "property.value.set", p, Map.of("amount", String.valueOf(p.assessedValue), "currency", currency)
      );
      msg((CommandSourceStack)c.getSource(), "§aProperty value updated: §f" + MoneyState.formatAmount(p.assessedValue, currency));
      return 1;
   }

   private static int listForSale(CommandContext<CommandSourceStack> c, String requestedCurrency) {
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      }

      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      StringBuilder denial = new StringBuilder();
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canSellWithReason(actor, p, denial)) {
         msg((CommandSourceStack)c.getSource(), "§c" + denial);
         return 0;
      }

      String currency = currencyForOperation((CommandSourceStack)c.getSource(), p, requestedCurrency);
      if (currency == null) {
         return 0;
      }

      p.currency = "";
      p.metadata.put("saleCurrencyOverride", requestedCurrency == null ? "" : currency);
      p.forSale = true;
      p.salePrice = LongArgumentType.getLong(c, "price");
      p.status = PropertyState.PropertyStatus.FOR_SALE;
      p.updatedTimestamp = ViceCoreState.now();
      PropertyState.INSTANCE.save();
      PropertyPermissionService.audit(
         actor((CommandSourceStack)c.getSource()), "company.property.sale.listed", p, Map.of("price", String.valueOf(p.salePrice), "currency", currency)
      );
      msg((CommandSourceStack)c.getSource(), "§aProperty listed for sale: §f" + MoneyState.formatAmount(p.salePrice, currency));
      return 1;
   }

   private static int buy(CommandContext<CommandSourceStack> c) {
      ServerPlayer buyer;
      try {
         buyer = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      } catch (Exception ex) {
         msg((CommandSourceStack)c.getSource(), "§cRun as a player, or use /property sale buy-for <propertyId> <buyer> <buyerAccount>.");
         return 0;
      }

      return transferToPlayer(
         c,
         StringArgumentType.getString(c, "propertyId"),
         buyer.getStringUUID(),
         buyer.getName().getString(),
         StringArgumentType.getString(c, "buyerAccount"),
         buyer.getUUID()
      );
   }

   private static int buyFor(CommandContext<CommandSourceStack> c) {
      String buyerName = StringArgumentType.getString(c, "buyer");
      ServerPlayer online = ((CommandSourceStack)c.getSource()).getServer().getPlayerList().getPlayerByName(buyerName);
      return transferToPlayer(
         c,
         StringArgumentType.getString(c, "propertyId"),
         online == null ? buyerName : online.getStringUUID(),
         online == null ? buyerName : online.getName().getString(),
         StringArgumentType.getString(c, "buyerAccount"),
         online == null ? null : online.getUUID()
      );
   }

   private static int transferToPlayer(CommandContext<CommandSourceStack> c, String propertyId, String buyerId, String buyerName, String account, UUID transactionActor) {
      PropertyState.PropertyRecord p = PropertyState.INSTANCE.properties.get(propertyId);
      if (p != null && p.forSale) {
         String currency = currencyForOperation((CommandSourceStack)c.getSource(), p, p.metadata.get("saleCurrencyOverride"));
         if (currency == null) {
            return 0;
         }

         String sellerOwnerRef = PropertyPermissionService.ownerRef(p);
         String seller = p.metadata.getOrDefault("sellerAccount", "");
         if (!seller.isBlank() && transactionActor != null) {
            ViceEconomyApi.createTransaction(transactionActor, account, seller, p.salePrice, "Property purchase " + p.propertyNumber, p.propertyNumber);
         }

         if (!seller.isBlank() && transactionActor == null) {
            p.metadata.put("pendingOfflineBuyerAccount", account);
         }

         p.legalOwnerPlayerUuid = buyerId;
         p.legalOwnerInstitutionId = null;
         p.metadata.put("legalOwnerPlayerName", buyerName);
         p.metadata.put("legalOwnerType", "PLAYER");
         p.metadata.put("legalOwnerDisplay", buyerName);
         p.forSale = false;
         p.status = PropertyState.PropertyStatus.SOLD;
         p.currency = "";
         ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(p.territoryId);
         if (t != null) {
            t.legalOwnerPlayerUuid = buyerId;
            t.legalOwnerInstitutionId = null;
            grantDefaults(t, p);
            ViceCoreState.INSTANCE.markTerritoriesDirty();
         }

         ViceCoreState.DocumentRecord doc = ViceCoreState.INSTANCE
            .createDocument(
               ViceCoreState.DocumentType.CONTRACT, null, p.id, "Property Sale Contract " + p.propertyNumber, p.salePrice, currency, "vice-property"
            );
         p.metadata.put("lastSaleDocument", doc.id);
         PropertyPermissionService.audit(
            actor((CommandSourceStack)c.getSource()),
            sellerOwnerRef.startsWith("company:") ? "company.property.sold" : "property.sold",
            p,
            Map.of("sellerOwnerRef", sellerOwnerRef, "buyer", buyerId, "price", String.valueOf(p.salePrice), "currency", currency, "document", doc.id)
         );
         PropertyState.INSTANCE.save();
         msg(
            (CommandSourceStack)c.getSource(),
            "§aProperty transferred to §f" + buyerName + (transactionActor == null ? " §8(offline/admin fallback; payment not auto-executed)" : "")
         );
         return 1;
      } else {
         msg((CommandSourceStack)c.getSource(), "§cProperty is not for sale.");
         return 0;
      }
   }

   private static int lease(CommandContext<CommandSourceStack> c, String requestedCurrency) {
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      }

      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canLeaseProperty(actor, p)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.LEASE));
         return 0;
      }

      String currency = currencyForOperation((CommandSourceStack)c.getSource(), p, requestedCurrency);
      if (currency == null) {
         return 0;
      }

      String tenantName = StringArgumentType.getString(c, "tenantPlayer");
      ServerPlayer tenant = ((CommandSourceStack)c.getSource()).getServer().getPlayerList().getPlayerByName(tenantName);
      PropertyState.LeaseRecord l = new PropertyState.LeaseRecord();
      l.id = "lease-" + UUID.randomUUID();
      l.leaseNumber = "LEASE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
      l.propertyId = p.id;
      l.territoryId = p.territoryId;
      l.tenantPlayerUuid = tenant == null ? tenantName : tenant.getStringUUID();
      l.metadata.put("tenantPlayerName", tenant == null ? tenantName : tenant.getName().getString());
      l.rentAmount = LongArgumentType.getLong(c, "rent");
      l.currency = currency;
      l.status = PropertyState.LeaseStatus.ACTIVE.name();
      l.startTimestamp = ViceCoreState.now();
      l.paymentAccountNumber = PropertyPermissionService.rentAccountFor(p);
      l.rightsGranted.addAll(List.of("INTERACT", "CONTAINER_ACCESS", "DOOR_ACCESS"));
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(p.territoryId);
      if (t != null) {
         t.leaseHolderPlayerUuid = l.tenantPlayerUuid;

         for (String r : l.rightsGranted) {
            ViceCoreState.INSTANCE.grantTerritoryRight(t.id, "player:" + l.tenantPlayerUuid, ViceCoreState.TerritoryRight.valueOf(r), "vice-property");
         }

         ViceCoreState.INSTANCE.markTerritoriesDirty();
      }

      ViceCoreState.DocumentRecord doc = ViceCoreState.INSTANCE
         .createDocument(ViceCoreState.DocumentType.LEASE, null, l.tenantPlayerUuid, "Lease " + l.leaseNumber, l.rentAmount, l.currency, "vice-property");
      l.linkedDocumentId = doc.id;
      PropertyState.INSTANCE.leases.put(l.id, l);
      p.leaseIds.add(l.id);
      p.status = PropertyState.PropertyStatus.LEASED;
      p.monthlyRent = l.rentAmount;
      p.currency = "";
      PropertyState.INSTANCE.save();
      PropertyPermissionService.audit(
         actor((CommandSourceStack)c.getSource()),
         "company.property.lease.created",
         p,
         Map.of("leaseId", l.id, "tenant", l.tenantPlayerUuid, "rentAccount", l.paymentAccountNumber == null ? "" : l.paymentAccountNumber)
      );
      msg(
         (CommandSourceStack)c.getSource(),
         "§aLease active: §f" + l.leaseNumber + " §7rent=" + MoneyState.formatAmount(l.rentAmount, l.currency) + " §8Command ref: " + l.id
      );
      return 1;
   }

   private static int rights(CommandContext<CommandSourceStack> c, boolean add) {
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      }

      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canManagePropertyAccess(actor, p)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.ACCESS_MANAGE));
         return 0;
      }

      ViceCoreState.TerritoryRight r;
      try {
         r = ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase(Locale.ROOT));
      } catch (Exception ex) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown right.");
         return 0;
      }

      String target = canonicalRightsTarget(c, StringArgumentType.getString(c, "target"));
      boolean ok = add
         ? ViceCoreState.INSTANCE.grantTerritoryRight(p.territoryId, target, r, "vice-property")
         : ViceCoreState.INSTANCE.revokeTerritoryRight(p.territoryId, target, r, "vice-property");
      msg((CommandSourceStack)c.getSource(), ok ? "§aProperty rights updated for §f" + displayRightsTarget(target) + "§a." : "§cCould not update rights.");
      if (ok) {
         PropertyPermissionService.audit(
            actor((CommandSourceStack)c.getSource()), add ? "property.access.granted" : "property.access.revoked", p, Map.of("target", target, "right", r.name())
         );
      }

      PropertyState.INSTANCE.save();
      return ok ? 1 : 0;
   }

   private static String canonicalRightsTarget(CommandContext<CommandSourceStack> c, String input) {
      PropertyAddon.OwnerRef o = parseOwner(input);
      if (o.kind.equals("player")) {
         ServerPlayer online = ((CommandSourceStack)c.getSource()).getServer().getPlayerList().getPlayerByName(o.idOrName);
         return "player:" + (online == null ? o.idOrName : online.getStringUUID());
      } else {
         return o.kind.equals("company") ? "company:" + o.idOrName : "institution:" + o.idOrName;
      }
   }

   private static int setHomeAddress(CommandContext<CommandSourceStack> c) {
      ServerPlayer player;
      try {
         player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      } catch (Exception ex) {
         msg((CommandSourceStack)c.getSource(), "§cRun as a player.");
         return 0;
      }

      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      } else if (!canUseAsOwnAddress(player, p)) {
         msg((CommandSourceStack)c.getSource(), "§cYou must own or lease this plot/unit to register it as your address.");
         return 0;
      } else {
         AddressState.AddressRecord rec = AddressState.INSTANCE
            .set("PLAYER", player.getStringUUID(), player.getName().getString(), p.id, p.territoryId, formattedAddress(p), player.getStringUUID());
         msg((CommandSourceStack)c.getSource(), "§aResidential address registered:\n§f" + rec.formattedAddress);
         return 1;
      }
   }

   private static int setInstitutionAddress(CommandContext<CommandSourceStack> c, String kind) {
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      }

      String instId = StringArgumentType.getString(c, "institution");
      ViceCoreState.Institution inst = ViceCoreState.INSTANCE.institutions.get(instId);
      if (inst == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown institution.");
         return 0;
      }

      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if ("COMPANY".equals(kind) && actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canSetCompanyAddress(actor, p, instId)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.SET_ADDRESS));
         return 0;
      }

      AddressState.AddressRecord rec = AddressState.INSTANCE
         .set(kind, instId, displayInstitution(instId), p.id, p.territoryId, formattedAddress(p), actor((CommandSourceStack)c.getSource()));
      if ("COMPANY".equals(kind)) {
         PropertyPermissionService.audit(
            actor((CommandSourceStack)c.getSource()),
            "company.property.address.changed",
            p,
            Map.of(
               "company",
               PropertyPermissionService.canonicalCompanyRef(instId) == null ? instId : PropertyPermissionService.canonicalCompanyRef(instId),
               "addressId",
               rec.id
            )
         );
      }

      msg((CommandSourceStack)c.getSource(), "§a" + title(kind) + " address registered for §f" + displayInstitution(instId) + "§a:\n§f" + rec.formattedAddress);
      return 1;
   }

   private static int createUnit(CommandContext<CommandSourceStack> c) {
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      } else {
         UUID actor = actorUuid((CommandSourceStack)c.getSource());
         if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canLeaseProperty(actor, p)) {
            msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.LEASE));
            return 0;
         } else {
            PropertyState.RentalUnitRecord u = new PropertyState.RentalUnitRecord();
            u.id = ViceCoreState.stableId("unit", p.id, PropertyState.INSTANCE.rentalUnits.keySet());
            u.propertyId = p.id;
            u.unitName = StringArgumentType.getString(c, "unitName");
            u.rentAccountNumber = PropertyPermissionService.rentAccountFor(p);
            u.createdTimestamp = u.updatedTimestamp = ViceCoreState.now();
            PropertyState.INSTANCE.rentalUnits.put(u.id, u);
            p.metadata.put("hasRentalUnits", "true");
            PropertyState.INSTANCE.save();
            ViceCoreState.INSTANCE
               .createDocument(ViceCoreState.DocumentType.CONTRACT, null, u.id, "Rental Unit Registration " + u.unitName, null, "", "vice-property");
            PropertyPermissionService.audit(
               actor((CommandSourceStack)c.getSource()),
               "company.property.unit.created",
               p,
               Map.of("unitId", u.id, "unitName", u.unitName, "rentAccount", u.rentAccountNumber == null ? "" : u.rentAccountNumber)
            );
            msg((CommandSourceStack)c.getSource(), "§aRental unit registered: §f" + u.unitName + " §8Command ref: " + u.id);
            return 1;
         }
      }
   }

   private static int setUnitRent(CommandContext<CommandSourceStack> c, String requestedCurrency) {
      PropertyState.RentalUnitRecord u = PropertyState.INSTANCE.rentalUnits.get(StringArgumentType.getString(c, "unitId"));
      if (u == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown rental unit.");
         return 0;
      }

      PropertyState.PropertyRecord p = PropertyState.INSTANCE.properties.get(u.propertyId);
      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canLeaseProperty(actor, p)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.LEASE));
         return 0;
      }

      String currency = currencyForOperation((CommandSourceStack)c.getSource(), p, requestedCurrency);
      if (currency == null) {
         return 0;
      }

      u.rentAmount = LongArgumentType.getLong(c, "amount");
      u.currency = currency;
      if (u.rentAccountNumber == null || u.rentAccountNumber.isBlank()) {
         u.rentAccountNumber = PropertyPermissionService.rentAccountFor(p);
      }

      u.updatedTimestamp = ViceCoreState.now();
      PropertyState.INSTANCE.save();
      PropertyPermissionService.audit(
         actor((CommandSourceStack)c.getSource()),
         "company.property.unit.rent.changed",
         p,
         Map.of("unitId", u.id, "amount", String.valueOf(u.rentAmount), "currency", currency)
      );
      msg((CommandSourceStack)c.getSource(), "§aUnit rent set: §f" + MoneyState.formatAmount(u.rentAmount, currency));
      return 1;
   }

   private static int leaseUnit(CommandContext<CommandSourceStack> c, String requestedCurrency) {
      PropertyState.RentalUnitRecord u = PropertyState.INSTANCE.rentalUnits.get(StringArgumentType.getString(c, "unitId"));
      if (u == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown rental unit.");
         return 0;
      }

      PropertyState.PropertyRecord p = PropertyState.INSTANCE.properties.get(u.propertyId);
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cRental unit has no valid parent property.");
         return 0;
      }

      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canLeaseProperty(actor, p)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.LEASE));
         return 0;
      }

      String currency = currencyForOperation((CommandSourceStack)c.getSource(), p, requestedCurrency);
      if (currency == null) {
         return 0;
      }

      String tenant = canonicalOwnerInput(c, StringArgumentType.getString(c, "tenant"));
      PropertyState.LeaseRecord l = new PropertyState.LeaseRecord();
      l.id = "lease-" + UUID.randomUUID();
      l.leaseNumber = "LEASE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
      l.propertyId = p.id;
      l.territoryId = p.territoryId;
      l.tenantInstitutionId = tenant;
      l.paymentAccountNumber = u.rentAccountNumber != null && !u.rentAccountNumber.isBlank()
         ? u.rentAccountNumber
         : PropertyPermissionService.rentAccountFor(p);
      l.rentAmount = LongArgumentType.getLong(c, "rent");
      l.currency = currency;
      l.status = PropertyState.LeaseStatus.ACTIVE.name();
      l.startTimestamp = ViceCoreState.now();
      l.metadata.put("unitId", u.id);
      l.metadata.put("tenantOwnerRef", tenant);
      ViceCoreState.DocumentRecord doc = ViceCoreState.INSTANCE
         .createDocument(ViceCoreState.DocumentType.LEASE, null, tenant, "Property Lease " + l.leaseNumber, l.rentAmount, l.currency, "vice-property");
      l.linkedDocumentId = doc.id;
      PropertyState.INSTANCE.leases.put(l.id, l);
      p.leaseIds.add(l.id);
      u.leaseId = l.id;
      u.tenantOwnerRef = tenant;
      u.status = "LEASED";
      u.rentAmount = l.rentAmount;
      u.currency = currency;
      u.updatedTimestamp = ViceCoreState.now();
      PropertyState.INSTANCE.save();
      PropertyPermissionService.audit(
         actor((CommandSourceStack)c.getSource()),
         "company.property.lease.created",
         p,
         Map.of(
            "unitId", u.id, "leaseId", l.id, "tenant", tenant, "rentAccount", l.paymentAccountNumber == null ? "" : l.paymentAccountNumber, "document", doc.id
         )
      );
      msg(
         (CommandSourceStack)c.getSource(),
         "§aLease active for unit §f"
            + u.unitName
            + "§a. Rent goes to §f"
            + (l.paymentAccountNumber != null && !l.paymentAccountNumber.isBlank() ? l.paymentAccountNumber : "unconfigured company/property rent account")
      );
      return 1;
   }

   private static int terminateLease(CommandContext<CommandSourceStack> c) {
      PropertyState.LeaseRecord l = PropertyState.INSTANCE.leases.get(StringArgumentType.getString(c, "leaseId"));
      if (l == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown lease.");
         return 0;
      }

      PropertyState.PropertyRecord p = PropertyState.INSTANCE.properties.get(l.propertyId);
      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canLeaseProperty(actor, p)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.LEASE));
         return 0;
      }

      l.status = PropertyState.LeaseStatus.TERMINATED.name();
      l.endTimestamp = ViceCoreState.now();
      String unitId = l.metadata == null ? "" : l.metadata.getOrDefault("unitId", "");
      PropertyState.RentalUnitRecord u = PropertyState.INSTANCE.rentalUnits.get(unitId);
      if (u != null) {
         u.status = "VACANT";
         u.leaseId = "";
         u.tenantOwnerRef = "";
         u.updatedTimestamp = ViceCoreState.now();
      }

      PropertyState.INSTANCE.save();
      PropertyPermissionService.audit(actor((CommandSourceStack)c.getSource()), "company.property.lease.terminated", p, Map.of("leaseId", l.id, "unitId", unitId));
      msg((CommandSourceStack)c.getSource(), "§eLease terminated: §f" + l.leaseNumber);
      return 1;
   }

   private static int propertyAccess(CommandContext<CommandSourceStack> c, boolean add) {
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      }

      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canManagePropertyAccess(actor, p)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.ACCESS_MANAGE));
         return 0;
      }

      PropertyState.PropertyAccessRight right;
      try {
         right = PropertyState.PropertyAccessRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase(Locale.ROOT));
      } catch (Exception e) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property access right.");
         return 0;
      }

      String target = canonicalOwnerInput(c, StringArgumentType.getString(c, "playerOrOwnerRef"));
      if (add) {
         PropertyState.PropertyAccessGrant g = new PropertyState.PropertyAccessGrant();
         g.id = "paccess-" + UUID.randomUUID();
         g.propertyId = p.id;
         g.targetOwnerRef = target;
         g.right = right.name();
         g.grantedBy = actor((CommandSourceStack)c.getSource());
         g.createdTimestamp = ViceCoreState.now();
         PropertyState.INSTANCE.accessGrants.put(g.id, g);
      } else {
         for (PropertyState.PropertyAccessGrant g : PropertyState.INSTANCE.accessGrants.values()) {
            if (g != null
               && p.id.equals(g.propertyId)
               && right.name().equalsIgnoreCase(g.right)
               && target.equals(ViceOwnerRefService.normalize(g.targetOwnerRef))) {
               g.active = false;
            }
         }
      }

      for (ViceCoreState.TerritoryRight territoryRight : territoryRightsFor(right)) {
         if (add) {
            ViceCoreState.INSTANCE.grantTerritoryRight(p.territoryId, target, territoryRight, actor((CommandSourceStack)c.getSource()));
         } else {
            ViceCoreState.INSTANCE.revokeTerritoryRight(p.territoryId, target, territoryRight, actor((CommandSourceStack)c.getSource()));
         }
      }

      PropertyState.INSTANCE.save();
      PropertyPermissionService.audit(
         actor((CommandSourceStack)c.getSource()), add ? "property.access.granted" : "property.access.revoked", p, Map.of("target", target, "right", right.name())
      );
      msg((CommandSourceStack)c.getSource(), add ? "§aProperty access granted." : "§eProperty access revoked.");
      return 1;
   }

   private static List<ViceCoreState.TerritoryRight> territoryRightsFor(PropertyState.PropertyAccessRight right) {
      return switch (right) {
         case VIEW -> List.of(ViceCoreState.TerritoryRight.INTERACT);
         case ENTER -> List.of(ViceCoreState.TerritoryRight.INTERACT, ViceCoreState.TerritoryRight.DOOR_ACCESS);
         case BUILD -> List.of(ViceCoreState.TerritoryRight.BUILD);
         case BREAK -> List.of(ViceCoreState.TerritoryRight.DESTROY);
         case CONTAINER -> List.of(ViceCoreState.TerritoryRight.CONTAINER_ACCESS);
         case LEASE_MANAGE -> List.of(ViceCoreState.TerritoryRight.LEASE, ViceCoreState.TerritoryRight.INTERACT, ViceCoreState.TerritoryRight.DOOR_ACCESS);
         case ADMIN -> List.of(
            ViceCoreState.TerritoryRight.BUILD,
            ViceCoreState.TerritoryRight.DESTROY,
            ViceCoreState.TerritoryRight.INTERACT,
            ViceCoreState.TerritoryRight.CONTAINER_ACCESS,
            ViceCoreState.TerritoryRight.DOOR_ACCESS,
            ViceCoreState.TerritoryRight.MANAGE_MEMBERS,
            ViceCoreState.TerritoryRight.LEASE,
            ViceCoreState.TerritoryRight.SELL,
            ViceCoreState.TerritoryRight.TRANSFER
         );
      };
   }

   private static int propertyAccessList(CommandContext<CommandSourceStack> c) {
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      }

      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canViewProperty(actor, p)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.VIEW));
         return 0;
      }

      StringBuilder out = new StringBuilder("§bProperty access for §f").append(displayProperty(p));

      for (PropertyState.PropertyAccessGrant g : PropertyState.INSTANCE.accessGrants.values()) {
         if (g != null && g.active && p.id.equals(g.propertyId)) {
            out.append("\n§8- §f").append(g.targetOwnerRef).append(" §7").append(g.right);
         }
      }

      msg((CommandSourceStack)c.getSource(), out.toString());
      return 1;
   }

   private static int companyAddressFromProperty(CommandContext<CommandSourceStack> c) {
      String company = StringArgumentType.getString(c, "company");
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      } else {
         String companyRef = PropertyPermissionService.canonicalCompanyRef(company);
         if (companyRef == null) {
            msg((CommandSourceStack)c.getSource(), "§cUnknown company.");
            return 0;
         } else {
            UUID actor = actorUuid((CommandSourceStack)c.getSource());
            if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canSetCompanyAddress(actor, p, company)) {
               msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.SET_ADDRESS));
               return 0;
            } else {
               String id = companyRef.substring("company:".length());
               AddressState.AddressRecord rec = AddressState.INSTANCE
                  .set("COMPANY", id, ViceDisplayApi.label("owner", companyRef), p.id, p.territoryId, formattedAddress(p), actor((CommandSourceStack)c.getSource()));
               PropertyPermissionService.audit(
                  actor((CommandSourceStack)c.getSource()), "company.property.used_as_registered_address", p, Map.of("company", companyRef, "addressId", rec.id)
               );
               msg((CommandSourceStack)c.getSource(), "§aCompany registered address set from property:\n§f" + rec.formattedAddress);
               return 1;
            }
         }
      }
   }

   private static int companyPremises(CommandContext<CommandSourceStack> c, boolean add) {
      String company = StringArgumentType.getString(c, "company");
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      }

      String companyRef = PropertyPermissionService.canonicalCompanyRef(company);
      if (companyRef == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown company.");
         return 0;
      }

      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canUsePropertyAsCompanyPremises(actor, p, company)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(p, PropertyPermissionService.PropertyAction.USE_AS_PREMISES));
         return 0;
      }

      if (add) {
         PropertyState.CompanyPremisesRecord r = new PropertyState.CompanyPremisesRecord();
         r.id = "premises-" + UUID.randomUUID();
         r.companyRef = companyRef;
         r.propertyId = p.id;
         r.type = StringArgumentType.getString(c, "type").toUpperCase(Locale.ROOT);
         r.createdBy = actor((CommandSourceStack)c.getSource());
         r.createdTimestamp = ViceCoreState.now();
         PropertyState.INSTANCE.companyPremises.put(r.id, r);
         ViceCoreState.INSTANCE
            .createDocument(ViceCoreState.DocumentType.CONTRACT, null, r.id, "Company Premises Registration " + displayProperty(p), null, "", "vice-property");
         PropertyPermissionService.audit(
            actor((CommandSourceStack)c.getSource()), "company.property.premises.added", p, Map.of("company", companyRef, "type", r.type, "premisesId", r.id)
         );
         msg((CommandSourceStack)c.getSource(), "§aCompany premises added: §f" + r.type + " §8" + r.id);
      } else {
         for (PropertyState.CompanyPremisesRecord r : PropertyState.INSTANCE.companyPremises.values()) {
            if (r != null && companyRef.equals(r.companyRef) && p.id.equals(r.propertyId)) {
               r.status = "REMOVED";
            }
         }

         PropertyPermissionService.audit(actor((CommandSourceStack)c.getSource()), "company.property.premises.removed", p, Map.of("company", companyRef));
         msg((CommandSourceStack)c.getSource(), "§eCompany premises removed for property.");
      }

      PropertyState.INSTANCE.save();
      return 1;
   }

   private static int companyPremisesList(CommandContext<CommandSourceStack> c) {
      String companyRef = PropertyPermissionService.canonicalCompanyRef(StringArgumentType.getString(c, "company"));
      if (companyRef == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown company.");
         return 0;
      }

      StringBuilder out = new StringBuilder("§bCompany premises for §f").append(ViceDisplayApi.label("owner", companyRef));

      for (PropertyState.CompanyPremisesRecord r : PropertyState.INSTANCE.companyPremises.values()) {
         if (r != null && companyRef.equals(r.companyRef) && !"REMOVED".equalsIgnoreCase(r.status)) {
            PropertyState.PropertyRecord p = PropertyState.INSTANCE.properties.get(r.propertyId);
            out.append("\n§8- §f").append(r.type).append(" §7").append(p == null ? r.propertyId : displayProperty(p)).append(" §8").append(r.id);
         }
      }

      msg((CommandSourceStack)c.getSource(), out.toString());
      return 1;
   }

   private static boolean canUseAsOwnAddress(ServerPlayer player, PropertyState.PropertyRecord p) {
      String uuid = player.getStringUUID();
      String name = player.getName().getString();
      if (!uuid.equalsIgnoreCase(n(p.legalOwnerPlayerUuid))
         && !name.equalsIgnoreCase(n(p.legalOwnerPlayerUuid))
         && !name.equalsIgnoreCase(p.metadata.getOrDefault("legalOwnerPlayerName", ""))) {
         ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(p.territoryId);
         return t != null && (uuid.equalsIgnoreCase(n(t.leaseHolderPlayerUuid)) || name.equalsIgnoreCase(n(t.leaseHolderPlayerUuid)));
      } else {
         return true;
      }
   }

   private static int showAddress(CommandContext<CommandSourceStack> c, String type, String id) {
      AddressState.AddressRecord r = AddressState.INSTANCE.current.get(AddressState.key(type, id));
      if (r == null && type.equals("PLAYER")) {
         for (Entry<String, AddressState.AddressRecord> e : AddressState.INSTANCE.current.entrySet()) {
            if (e.getKey().startsWith("PLAYER:") && id.equalsIgnoreCase(e.getValue().subjectDisplayName)) {
               r = e.getValue();
               break;
            }
         }
      }

      msg((CommandSourceStack)c.getSource(), r == null ? "§eNo registered address." : formatAddressRecord(r, true));
      return r == null ? 0 : 1;
   }

   private static int showAddressHistory(CommandContext<CommandSourceStack> c, String type, String id) {
      List<AddressState.AddressRecord> list = AddressState.INSTANCE.history.getOrDefault(AddressState.key(type, id), List.of());
      if (list.isEmpty() && type.equals("PLAYER")) {
         for (Entry<String, List<AddressState.AddressRecord>> e : AddressState.INSTANCE.history.entrySet()) {
            if (e.getKey().startsWith("PLAYER:") && e.getValue().stream().anyMatch(rx -> id.equalsIgnoreCase(n(rx.subjectDisplayName)))) {
               list = e.getValue();
               break;
            }
         }
      }

      if (list.isEmpty()) {
         msg((CommandSourceStack)c.getSource(), "§eNo address history.");
         return 0;
      }

      for (AddressState.AddressRecord r : list) {
         msg((CommandSourceStack)c.getSource(), formatAddressRecord(r, true) + "\n§7From: §f" + r.validFrom + " §7To: §f" + (r.validTo == null ? "current" : r.validTo));
      }

      return 1;
   }

   private static String formatAddressRecord(AddressState.AddressRecord r, boolean includeName) {
      String body = r.formattedAddress == null ? "No registered address" : r.formattedAddress;
      return (includeName && r.subjectDisplayName != null && !r.subjectDisplayName.isBlank() ? "§b" + r.subjectDisplayName + "\n§f" : "§f")
         + body
         + "\n§8Property ref: "
         + r.propertyId;
   }

   private static String formattedAddress(PropertyState.PropertyRecord p) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(p.territoryId);
      String line1 = t != null && t.name != null && !t.name.isBlank() ? t.name : displayProperty(p);
      PropertyAddon.LocationParts parts = locationParts(p.jurisdictionId);
      String line2 = parts.subMunicipalityLine();
      String line3 = parts.country();
      StringBuilder out = new StringBuilder(line1);
      if (!line2.isBlank()) {
         out.append("\n").append(line2);
      }

      if (!line3.isBlank()) {
         out.append("\n").append(line3);
      }

      return out.toString();
   }

   private static PropertyAddon.LocationParts locationParts(String jurisdictionId) {
      String country = "";
      String subdivision = "";
      String municipality = "";
      String j = jurisdictionId;

      while (j != null && !j.isBlank()) {
         ViceCoreState.Jurisdiction jur = ViceCoreState.INSTANCE.jurisdictions.get(j);
         if (jur == null) {
            break;
         }

         String type = jur.type == null ? "" : jur.type.toUpperCase(Locale.ROOT);
         if (type.contains("MUNICIPAL")) {
            municipality = jur.name == null ? "" : jur.name;
         } else if (!type.contains("STATE") && jur.parentJurisdictionId != null) {
            if (subdivision.isBlank()) {
               subdivision = jur.name == null ? "" : jur.name;
            }
         } else {
            country = jur.name == null ? "" : jur.name;
         }

         j = jur.parentJurisdictionId;
      }

      return new PropertyAddon.LocationParts(country, subdivision, municipality);
   }

   private static int diagnoseCurrency(CommandContext<CommandSourceStack> c) {
      PropertyState.PropertyRecord p = getProperty(c, "propertyId");
      if (p == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      }

      String resolved = resolveLocalCurrency(p.jurisdictionId);
      StringBuilder sb = new StringBuilder("§bProperty currency diagnosis");
      sb.append("\n§7Property: §f").append(displayProperty(p)).append(" §8").append(p.id);
      sb.append("\n§7Jurisdiction: §f").append(displayJurisdiction(p.jurisdictionId));
      sb.append("\n§7Property stores: §fmonetary value only §8(v0.5.2); local currency is fetched from Economy when displayed/used.");
      if (p.currency != null && !p.currency.isBlank()) {
         sb.append("\n§7Legacy stored currency: §c").append(p.currency).append(" §8(ignored for property display)");
      }

      sb.append("\n§7Resolved local currency: §f").append(resolved.isBlank() ? "none" : resolved).append(validCurrency(resolved) ? " §a(valid)" : "");
      sb.append("\n§7Existing Economy currencies: §f")
         .append(MoneyState.INSTANCE.currencies.keySet().isEmpty() ? "none" : MoneyState.INSTANCE.currencies.keySet());
      sb.append("\n§7Banks used for jurisdiction lookup:");
      boolean any = false;

      for (MoneyState.Bank b : MoneyState.INSTANCE.banks.values()) {
         if (b != null && (matchesJurisdictionCandidate(p.jurisdictionId, b.jurisdictionId) || matchesJurisdictionCandidate(p.jurisdictionId, b.countryCode))) {
            any = true;
            sb.append("\n§8- §f")
               .append(b.name == null ? b.bankCode : b.name)
               .append(" §7currency=")
               .append(b.currency)
               .append(" country=")
               .append(b.countryCode)
               .append(" jurisdiction=")
               .append(displayJurisdiction(b.jurisdictionId));
         }
      }

      if (!any) {
         sb.append(" §8none");
      }

      if (resolved.isBlank()) {
         sb.append("\n§eNo country currency can be inferred yet. Create a real Economy currency and a bank tied to this jurisdiction/country.");
      }

      msg((CommandSourceStack)c.getSource(), sb.toString());
      return 1;
   }

   private static String resolveLocalCurrency(String jurisdictionId) {
      for (String candidate : jurisdictionCandidates(jurisdictionId)) {
         for (MoneyState.Bank b : MoneyState.INSTANCE.banks.values()) {
            if (b != null && b.currency != null) {
               String cur = b.currency.toUpperCase(Locale.ROOT);
               if (validCurrency(cur)
                  && (
                     b.jurisdictionId != null && b.jurisdictionId.equalsIgnoreCase(candidate)
                        || b.countryCode != null && b.countryCode.equalsIgnoreCase(candidate)
                  )) {
                  return cur;
               }
            }
         }
      }

      return MoneyState.INSTANCE.currencies.size() == 1 ? MoneyState.INSTANCE.currencies.keySet().iterator().next().toUpperCase(Locale.ROOT) : "";
   }

   private static Set<String> jurisdictionCandidates(String jurisdictionId) {
      Set<String> c = new LinkedHashSet<>();
      String j = jurisdictionId;

      while (j != null && !j.isBlank()) {
         c.add(j);
         ViceCoreState.Jurisdiction jur = ViceCoreState.INSTANCE.jurisdictions.get(j);
         if (jur == null) {
            break;
         }

         if (jur.code != null && !jur.code.isBlank()) {
            c.add(jur.code);
         }

         j = jur.parentJurisdictionId;
      }

      return c;
   }

   private static boolean matchesJurisdictionCandidate(String propertyJurisdiction, String bankValue) {
      if (propertyJurisdiction != null && bankValue != null) {
         for (String c : jurisdictionCandidates(propertyJurisdiction)) {
            if (bankValue.equalsIgnoreCase(c)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static String currencyForOperation(CommandSourceStack src, PropertyState.PropertyRecord p, String requestedCurrency) {
      String currency = requestedCurrency != null && !requestedCurrency.isBlank()
         ? requestedCurrency.toUpperCase(Locale.ROOT)
         : resolveLocalCurrency(p.jurisdictionId);
      if (currency == null || currency.isBlank()) {
         msg(src, "§cNo local currency could be resolved from this property's jurisdiction. Use §f/property currency diagnose <propertyId>§c.");
         return null;
      } else if (!validCurrency(currency)) {
         msg(src, "§cUnknown currency §f" + currency + "§c. Currency must exist in VICE Economy.");
         return null;
      } else {
         return currency;
      }
   }

   private static boolean validCurrency(String currency) {
      return currency != null && MoneyState.INSTANCE.currencies.containsKey(currency.toUpperCase(Locale.ROOT));
   }

   private static boolean ownerMatches(PropertyState.PropertyRecord p, String o) {
      if (p != null && o != null) {
         String owner = PropertyPermissionService.ownerRef(p);
         String requested = ViceOwnerRefService.normalize(o);
         if (owner.equals(requested)) {
            return true;
         }

         PropertyAddon.OwnerRef ref = parseOwner(o);
         return ref.kind.equals("player")
            ? ref.idOrName.equalsIgnoreCase(n(p.legalOwnerPlayerUuid))
               || ref.idOrName.equalsIgnoreCase(p.metadata.getOrDefault("legalOwnerPlayerName", ""))
               || ref.idOrName.equalsIgnoreCase(p.metadata.getOrDefault("legalOwnerDisplay", ""))
            : ref.idOrName.equalsIgnoreCase(n(p.legalOwnerInstitutionId)) || ref.idOrName.equalsIgnoreCase(p.metadata.getOrDefault("legalOwnerDisplay", ""));
      } else {
         return false;
      }
   }

   private static String ownerLine(PropertyState.PropertyRecord p) {
      String owner = PropertyPermissionService.ownerRef(p);
      if (owner.startsWith("company:")) {
         return "§bOwner: §fCompany " + ViceDisplayApi.label("owner", owner) + " §8(" + owner + ")";
      }

      if (p.legalOwnerInstitutionId != null && !p.legalOwnerInstitutionId.isBlank()) {
         return "§bOwner: §f" + title(p.metadata.getOrDefault("legalOwnerType", "INSTITUTION")) + " " + displayInstitution(p.legalOwnerInstitutionId);
      }

      String name = p.metadata.getOrDefault("legalOwnerPlayerName", p.metadata.getOrDefault("legalOwnerDisplay", n(p.legalOwnerPlayerUuid)));
      return "§bOwner: §fPlayer " + name;
   }

   private static String displayInstitution(String id) {
      ViceCoreState.Institution i = ViceCoreState.INSTANCE.institutions.get(id);
      return i == null ? "Unknown institution" : (i.displayName != null && !i.displayName.isBlank() ? i.displayName : id);
   }

   private static String displayJurisdiction(String id) {
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.jurisdictions.get(id);
      return j == null ? (id != null && !id.isBlank() ? id : "Unassigned") : (j.name == null ? j.id : j.name);
   }

   private static String displayTerritory(String id) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(id);
      return t == null ? "Unknown territory" : (t.name != null && !t.name.isBlank() ? t.name : t.id);
   }

   private static String displayRightsTarget(String target) {
      if (target == null) {
         return "?";
      } else if (target.startsWith("player:")) {
         return "Player " + target.substring(7);
      } else {
         return target.startsWith("institution:") ? displayInstitution(target.substring(12)) : target;
      }
   }

   private static String currencyLine(PropertyState.PropertyRecord p) {
      String resolved = resolveLocalCurrency(p.jurisdictionId);
      return !resolved.isBlank()
         ? "§7Local currency: §f" + resolved + " §8(resolved from Economy)"
         : "§7Local currency: §eNot configured §8(no Economy bank/currency found for this jurisdiction)";
   }

   private static String valueLine(PropertyState.PropertyRecord p) {
      String cur = resolveLocalCurrency(p.jurisdictionId);
      return MoneyState.format(p.assessedValue) + (cur.isBlank() ? " §e[no local currency]" : " " + cur);
   }

   private static String displayProperty(PropertyState.PropertyRecord p) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(p.territoryId);
      String name = t != null && t.name != null && !t.name.isBlank() ? t.name : p.propertyNumber;
      return name + " §7(" + p.propertyNumber + ")";
   }

   private static String detail(PropertyState.PropertyRecord p) {
      StringBuilder sb = new StringBuilder(line(p));
      sb.append("\n").append(ownerLine(p));
      sb.append("\n").append(currencyLine(p));
      sb.append("\n§7Address format:\n§f").append(formattedAddress(p));
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(p.territoryId);
      if (t != null) {
         sb.append("\n§7Territory: §f").append(displayTerritory(t.id)).append(" §8Command ref: ").append(t.id);
         sb.append("\n§7Jurisdiction: §f")
            .append(displayJurisdiction(t.jurisdictionId))
            .append(" §7Mode: §f")
            .append(t.mode)
            .append(" §7Purpose: §f")
            .append(t.purpose);
         sb.append("\n§7Rights:");
         if (t.rights != null && !t.rights.isEmpty()) {
            for (Entry<String, Set<ViceCoreState.TerritoryRight>> e : t.rights.entrySet()) {
               sb.append("\n§8- §f").append(displayRightsTarget(e.getKey())).append(" §7").append(e.getValue());
            }
         } else {
            sb.append(" §8none");
         }
      }

      sb.append("\n§8Property command ref: ").append(p.id);
      return sb.toString();
   }

   private static String line(PropertyState.PropertyRecord p) {
      return "§e" + displayProperty(p) + " §7type=" + p.type + " status=" + p.status + " value=" + valueLine(p) + " §8Command ref: " + p.id;
   }

   private static CompletableFuture<Suggestions> suggestProperties(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      UUID actor = actorUuid((CommandSourceStack)ctx.getSource());

      for (PropertyState.PropertyRecord p : PropertyState.INSTANCE.properties.values()) {
         if (p != null && (admin((CommandSourceStack)ctx.getSource()) || actor == null || PropertyPermissionService.canViewProperty(actor, p))) {
            b.suggest(p.id);
         }
      }

      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestTerritories(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceCoreState.INSTANCE.territories.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestInstitutionIds(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceCoreState.INSTANCE.institutions.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestCurrencies(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      MoneyState.INSTANCE.currencies.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestPropertyTypes(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      for (PropertyState.PropertyType t : PropertyState.PropertyType.values()) {
         b.suggest(t.name());
      }

      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestRights(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      for (ViceCoreState.TerritoryRight r : ViceCoreState.TerritoryRight.values()) {
         b.suggest(r.name());
      }

      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestAccessRights(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      for (PropertyState.PropertyAccessRight r : PropertyState.PropertyAccessRight.values()) {
         b.suggest(r.name());
      }

      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestUnits(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      PropertyState.INSTANCE.rentalUnits.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestLeases(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      PropertyState.INSTANCE.leases.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestPremisesTypes(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      for (String s : List.of(
         "registered_address", "branch", "shop", "warehouse", "office", "rental_building", "production_site", "disclosure_address", "tax_registration"
      )) {
         b.suggest(s);
      }

      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestOwnerRefs(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      b.suggest("player:");
      ViceCoreState.INSTANCE.institutions.keySet().forEach(id -> {
         b.suggest("institution:" + id);
         b.suggest("company:" + id);
         b.suggest("authority:" + id);
      });
      MoneyState.INSTANCE.companies.values().forEach(c -> {
         String id = MoneyState.INSTANCE.companyCommandId(c);
         if (id != null) {
            b.suggest("company:" + id);
         }
      });
      return b.buildFuture();
   }

   private static String canonicalOwnerInput(CommandContext<CommandSourceStack> c, String input) {
      PropertyAddon.OwnerRef o = parseOwner(input);
      if (o.kind.equals("player")) {
         ServerPlayer online = ((CommandSourceStack)c.getSource()).getServer().getPlayerList().getPlayerByName(o.idOrName);
         return "player:" + (online == null ? o.idOrName : online.getStringUUID());
      } else if (o.kind.equals("company")) {
         String ref = PropertyPermissionService.canonicalCompanyRef(o.idOrName);
         return ref == null ? "company:" + o.idOrName : ref;
      } else {
         return ViceOwnerRefService.normalize(o.kind + ":" + o.idOrName);
      }
   }

   private static String actor(CommandSourceStack s) {
      try {
         return s.getPlayerOrException().getStringUUID();
      } catch (Exception e) {
         return "server";
      }
   }

   private static UUID actorUuid(CommandSourceStack s) {
      try {
         return s.getPlayerOrException().getUUID();
      } catch (Exception e) {
         return null;
      }
   }

   private static String title(String s) {
      if (s == null) {
         return "";
      }

      String low = s.toLowerCase(Locale.ROOT).replace('_', ' ');
      return low.isBlank() ? low : low.substring(0, 1).toUpperCase(Locale.ROOT) + low.substring(1);
   }

   private static String n(String s) {
      return s == null ? "" : s;
   }

   private static boolean admin(CommandSourceStack s) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(s) || ViceOpOverrideService.hasGameplayOverride(s);
   }

   private static void msg(CommandSourceStack s, String m) {
      s.sendSuccess(() -> Component.literal(m), false);
   }

   private record LocationParts(String country, String subdivision, String municipality) {
      String subMunicipalityLine() {
         if (!this.subdivision.isBlank() && !this.municipality.isBlank()) {
            return this.subdivision + " - " + this.municipality;
         } else if (!this.municipality.isBlank()) {
            return this.municipality;
         } else {
            return this.subdivision == null ? "" : this.subdivision;
         }
      }
   }

   private record OwnerRef(String kind, String idOrName) {
   }
}
