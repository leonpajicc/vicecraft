package com.leon.vicecore.beta;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceDisplayApi;
import com.leon.vicecore.api.ViceGameplayAuthorityService;
import com.leon.vicecore.api.ViceNotificationService;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.api.ViceSuggestionApi;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.vicemobile.data.MobileState;
import com.leon.viceproperty.PropertyPermissionService;
import com.leon.viceproperty.PropertyState;
import com.leon.vicestock.StockState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent.SuggestCommand;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.MutableComponent;

public final class ViceExpansion072Commands {
   private ViceExpansion072Commands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> d) {
      company(d);
      player(d);
      stock(d);
      justice(d);
      property(d);
      protection(d);
      setup(d);
      mobile(d);
      economy(d);
      tax(d);
      shop(d);
      identity(d);
      documents(d);
   }

   private static void company(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("company");
      LiteralArgumentBuilder<CommandSourceStack> bankruptcy = Commands.literal("bankruptcy");
      bankruptcy.then(record("file", ViceExpansion072State.INSTANCE.bankruptcyCases, "cbk-file", "COMPANY_BANKRUPTCY_FILE", "company.bankruptcy.file"));
      bankruptcy.then(record("status", ViceExpansion072State.INSTANCE.bankruptcyCases, "cbk-status", "COMPANY_BANKRUPTCY_STATUS", "company.bankruptcy.status"));
      bankruptcy.then(
         Commands.literal("creditors")
            .then(
               Commands.argument("caseId", StringArgumentType.word())
                  .suggests(ViceExpansion072Commands::suggestBankruptcyCases)
                  .executes(c -> bankruptcyCreditors((CommandSourceStack)c.getSource(), str(c, "caseId")))
            )
      );
      LiteralArgumentBuilder<CommandSourceStack> claim = Commands.literal("claim");
      claim.then(
         Commands.literal("file")
            .then(
               Commands.argument("caseId", StringArgumentType.word())
                  .suggests(ViceExpansion072Commands::suggestBankruptcyCases)
                  .then(
                     Commands.argument("creditorOwnerRef", StringArgumentType.string())
                        .then(
                           Commands.argument("amount", LongArgumentType.longArg(1L))
                              .then(
                                 Commands.argument("currency", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::currencies)
                                    .then(
                                       Commands.argument("priority", StringArgumentType.word())
                                          .suggests(ViceExpansion072Commands::suggestClaimPriorities)
                                          .then(
                                             Commands.argument("reason", StringArgumentType.greedyString())
                                                .executes(ViceExpansion072Commands::bankruptcyClaimFile)
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      claim.then(
         ((LiteralArgumentBuilder)Commands.literal("approve").requires(ViceExpansion072Commands::admin))
            .then(
               Commands.argument("claimId", StringArgumentType.word())
                  .suggests(ViceExpansion072Commands::suggestBankruptcyClaims)
                  .executes(
                     c -> recordStatus(
                        (CommandSourceStack)c.getSource(),
                        ViceExpansion072State.INSTANCE.bankruptcyClaims,
                        str(c, "claimId"),
                        "APPROVED",
                        "company.bankruptcy.claim.approve"
                     )
                  )
            )
      );
      claim.then(
         ((LiteralArgumentBuilder)Commands.literal("reject").requires(ViceExpansion072Commands::admin))
            .then(
               Commands.argument("claimId", StringArgumentType.word())
                  .suggests(ViceExpansion072Commands::suggestBankruptcyClaims)
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(c -> bankruptcyClaimReject((CommandSourceStack)c.getSource(), str(c, "claimId"), str(c, "reason")))
                  )
            )
      );
      bankruptcy.then(claim);
      bankruptcy.then(
         record("trustee", ViceExpansion072State.INSTANCE.bankruptcyCases, "cbk-trustee", "COMPANY_BANKRUPTCY_TRUSTEE", "company.bankruptcy.trustee")
      );
      bankruptcy.then(record("plan", ViceExpansion072State.INSTANCE.bankruptcyCases, "cbk-plan", "COMPANY_BANKRUPTCY_PLAN", "company.bankruptcy.plan"));
      bankruptcy.then(
         ((LiteralArgumentBuilder)Commands.literal("liquidate").requires(ViceExpansion072Commands::admin))
            .then(
               Commands.argument("caseId", StringArgumentType.word())
                  .suggests(ViceExpansion072Commands::suggestBankruptcyCases)
                  .then(
                     Commands.argument("sourceAccount", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .executes(ViceExpansion072Commands::bankruptcyLiquidate)
                  )
            )
      );
      bankruptcy.then(adminRecord("close", ViceExpansion072State.INSTANCE.bankruptcyCases, "cbk-close", "COMPANY_BANKRUPTCY_CLOSE", "company.bankruptcy.close"));
      root.then(bankruptcy);
      LiteralArgumentBuilder<CommandSourceStack> stake = Commands.literal("stake");
      stake.then(
         Commands.literal("list")
            .then(
               Commands.argument("company", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::companies)
                  .executes(c -> capTableList((CommandSourceStack)c.getSource(), str(c, "company")))
            )
      );
      stake.then(
         Commands.literal("transfer")
            .then(
               Commands.argument("company", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::companies)
                  .then(
                     Commands.argument("fromOwnerRef", StringArgumentType.string())
                        .suggests(ViceExpansion072Commands::suggestCapTableOwners)
                        .then(
                           Commands.argument("toOwnerRef", StringArgumentType.string())
                              .then(
                                 Commands.argument("percent", DoubleArgumentType.doubleArg(1.0E-4, 100.0))
                                    .executes(ViceExpansion072Commands::capTableTransfer)
                              )
                        )
                  )
            )
      );
      stake.then(record("offer", ViceExpansion072State.INSTANCE.stakeOffers, "stake-offer", "STAKE_OFFER", "company.stake.offer"));
      stake.then(record("accept", ViceExpansion072State.INSTANCE.stakeOffers, "stake-accept", "STAKE_ACCEPT", "company.stake.accept"));
      stake.then(record("reject", ViceExpansion072State.INSTANCE.stakeOffers, "stake-reject", "STAKE_REJECT", "company.stake.reject"));
      stake.then(record("cancel", ViceExpansion072State.INSTANCE.stakeOffers, "stake-cancel", "STAKE_CANCEL", "company.stake.cancel"));
      root.then(stake);
      root.then(
         Commands.literal("acquire")
            .then(
               Commands.argument("targetCompany", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::companies)
                  .then(
                     Commands.argument("buyerCompany", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::companies)
                        .then(
                           Commands.argument("fromOwnerRef", StringArgumentType.string())
                              .suggests(ViceExpansion072Commands::suggestCapTableOwners)
                              .then(
                                 Commands.argument("percent", DoubleArgumentType.doubleArg(1.0E-4, 100.0))
                                    .executes(ViceExpansion072Commands::companyAcquire)
                              )
                        )
                  )
            )
      );
      root.then(Commands.literal("acquisition").then(Commands.literal("help").executes(ViceExpansion072Commands::companyAcquisitionHelp)));
      root.then(record("control", ViceExpansion072State.INSTANCE.capTables, "control", "COMPANY_CONTROL", "company.control"));
      root.then(
         Commands.literal("subsidiary")
            .then(record("create", ViceExpansion072State.INSTANCE.capTables, "subsidiary", "SUBSIDIARY", "company.subsidiary.create"))
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("merge")
               .then(record("propose", ViceExpansion072State.INSTANCE.mergers, "merge", "MERGER", "company.merge.propose")))
            .then(adminRecord("approve", ViceExpansion072State.INSTANCE.mergers, "merge-approval", "MERGER_APPROVAL", "company.merge.approve"))
      );
      root.then(record("restructure", ViceExpansion072State.INSTANCE.capTables, "restructure", "RESTRUCTURING", "company.restructure"));
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("phone")
               .then(record("set-support", ViceExpansion072State.INSTANCE.mobileGroups, "support", "COMPANY_SUPPORT_NUMBER", "company.phone.support.set")))
            .then(record("support", ViceExpansion072State.INSTANCE.mobileGroups, "support-query", "COMPANY_SUPPORT_QUERY", "company.phone.support"))
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("payroll")
                  .then(record("add", ViceExpansion072State.INSTANCE.payrolls, "payroll", "PAYROLL", "company.payroll.add")))
               .then(record("remove", ViceExpansion072State.INSTANCE.payrolls, "payroll-remove", "PAYROLL_REMOVE", "company.payroll.remove")))
            .then(record("run", ViceExpansion072State.INSTANCE.payrolls, "payroll-run", "PAYROLL_RUN", "company.payroll.run"))
      );
      d.register(root);
   }

   private static void player(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("player")
            .then(
               group(
                  "bankruptcy",
                  ViceExpansion072State.INSTANCE.bankruptcyCases,
                  "pbk",
                  "PLAYER_BANKRUPTCY",
                  "file",
                  "status",
                  "debts",
                  "assets",
                  "plan",
                  "discharge",
                  "dismiss"
               )
            )
      );
   }

   private static void stock(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("stock");
      root.then(
         record("shareholders", ViceExpansion072State.INSTANCE.shareholderRegistries, "shareholders", "SHAREHOLDER_REGISTRY_QUERY", "stock.shareholders")
      );
      root.then(record("control", ViceExpansion072State.INSTANCE.shareholderRegistries, "control", "STOCK_CONTROL_QUERY", "stock.control"));
      root.then(record("ownership", ViceExpansion072State.INSTANCE.shareholderRegistries, "ownership", "STOCK_OWNERSHIP_QUERY", "stock.ownership"));
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("vote")
                     .then(
                        Commands.literal("create")
                           .then(
                              Commands.argument("ticker", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::stockTickers)
                                 .then(
                                    Commands.argument("title", StringArgumentType.string())
                                       .then(
                                          Commands.argument("description", StringArgumentType.greedyString())
                                             .executes(ViceExpansion072Commands::stockVoteCreate)
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("cast")
                        .then(
                           Commands.argument("voteId", StringArgumentType.word())
                              .suggests(ViceExpansion072Commands::suggestStockVotes)
                              .then(
                                 Commands.argument("choice", StringArgumentType.word())
                                    .suggests(ViceExpansion072Commands::suggestVoteChoices)
                                    .executes(ViceExpansion072Commands::stockVoteCast)
                              )
                        )
                  ))
               .then(
                  Commands.literal("status")
                     .then(
                        Commands.argument("voteId", StringArgumentType.word())
                           .suggests(ViceExpansion072Commands::suggestStockVotes)
                           .executes(c -> stockVoteStatus((CommandSourceStack)c.getSource(), str(c, "voteId"), false))
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("close").requires(ViceExpansion072Commands::admin))
                  .then(
                     Commands.argument("voteId", StringArgumentType.word())
                        .suggests(ViceExpansion072Commands::suggestStockVotes)
                        .executes(c -> stockVoteStatus((CommandSourceStack)c.getSource(), str(c, "voteId"), true))
                  )
            )
      );
      root.then(record("disclosure", ViceExpansion072State.INSTANCE.shareholderRegistries, "disclosure", "STOCK_DISCLOSURE", "stock.disclosure"));
      root.then(record("eligible", ViceExpansion072State.INSTANCE.shareholderRegistries, "eligible", "LISTING_ELIGIBILITY", "stock.eligible"));
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("report")
               .then(
                  Commands.literal("annual")
                     .then(record("create", ViceExpansion072State.INSTANCE.shareholderRegistries, "annual", "ANNUAL_REPORT", "stock.report.annual"))
               ))
            .then(
               Commands.literal("quarterly")
                  .then(record("create", ViceExpansion072State.INSTANCE.shareholderRegistries, "quarterly", "QUARTERLY_REPORT", "stock.report.quarterly"))
            )
      );
      root.then(adminRecord("halt", ViceExpansion072State.INSTANCE.shareholderRegistries, "halt", "TRADING_HALT", "stock.trading.halt"));
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("takeover")
                  .then(
                     Commands.literal("offer")
                        .then(
                           Commands.argument("ticker", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::stockTickers)
                              .then(
                                 Commands.argument("buyerOwnerRef", StringArgumentType.string())
                                    .then(
                                       Commands.argument("pricePerShare", DoubleArgumentType.doubleArg(0.01))
                                          .then(
                                             Commands.argument("currency", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::currencies)
                                                .then(
                                                   Commands.argument("minimumPercent", DoubleArgumentType.doubleArg(0.01, 100.0))
                                                      .executes(ViceExpansion072Commands::takeoverOffer)
                                                )
                                          )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("accept")
                     .then(
                        Commands.argument("offerId", StringArgumentType.word())
                           .suggests(ViceExpansion072Commands::suggestTakeovers)
                           .then(Commands.argument("shares", LongArgumentType.longArg(1L)).executes(ViceExpansion072Commands::takeoverAccept))
                     )
               ))
            .then(
               Commands.literal("status")
                  .then(
                     Commands.argument("offerId", StringArgumentType.word())
                        .suggests(ViceExpansion072Commands::suggestTakeovers)
                        .executes(c -> takeoverStatus((CommandSourceStack)c.getSource(), str(c, "offerId")))
                  )
            )
      );
      d.register(root);
   }

   private static void justice(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("justice");
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "report"
                                    )
                                    .then(
                                       record("against", ViceExpansion072State.INSTANCE.justiceReports, "report", "CITIZEN_REPORT", "justice.report.against")
                                    ))
                                 .then(record("list", ViceExpansion072State.INSTANCE.justiceReports, "report-list", "REPORT_LIST", "justice.report.list")))
                              .then(record("view", ViceExpansion072State.INSTANCE.justiceReports, "report-view", "REPORT_VIEW", "justice.report.view")))
                           .then(
                              Commands.literal("evidence")
                                 .then(record("add", ViceExpansion072State.INSTANCE.justiceReports, "evidence", "REPORT_EVIDENCE", "justice.report.evidence"))
                           ))
                        .then(adminRecord("accept", ViceExpansion072State.INSTANCE.justiceReports, "report-accept", "REPORT_ACCEPT", "justice.report.accept")))
                     .then(adminRecord("reject", ViceExpansion072State.INSTANCE.justiceReports, "report-reject", "REPORT_REJECT", "justice.report.reject")))
                  .then(
                     adminRecord("convert-case", ViceExpansion072State.INSTANCE.justiceReports, "report-convert", "REPORT_CONVERT", "justice.report.convert")
                  ))
               .then(adminRecord("false", ViceExpansion072State.INSTANCE.justiceReports, "false-report", "FALSE_REPORT", "justice.report.false")))
            .then(
               Commands.argument("details", StringArgumentType.greedyString())
                  .executes(
                     c -> create(
                        (CommandSourceStack)c.getSource(),
                        ViceExpansion072State.INSTANCE.justiceReports,
                        "report",
                        "CITIZEN_REPORT",
                        "justice.report.submit",
                        str(c, "details")
                     )
                  )
            )
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "case"
                                    )
                                    .then(record("create", ViceExpansion072State.INSTANCE.rulings, "case", "JUSTICE_CASE", "justice.case.create")))
                                 .then(record("view", ViceExpansion072State.INSTANCE.rulings, "case-view", "CASE_VIEW", "justice.case.view")))
                              .then(
                                 adminRecord(
                                    "assign-prosecutor", ViceExpansion072State.INSTANCE.rulings, "prosecutor", "CASE_PROSECUTOR", "justice.case.prosecutor"
                                 )
                              ))
                           .then(adminRecord("assign-court", ViceExpansion072State.INSTANCE.rulings, "court", "CASE_COURT", "justice.case.court")))
                        .then(adminRecord("charge", ViceExpansion072State.INSTANCE.rulings, "charge", "CASE_CHARGE", "justice.case.charge")))
                     .then(record("evidence", ViceExpansion072State.INSTANCE.rulings, "case-evidence", "CASE_EVIDENCE", "justice.case.evidence")))
                  .then(adminRecord("status", ViceExpansion072State.INSTANCE.rulings, "case-status", "CASE_STATUS", "justice.case.status")))
               .then(adminRecord("dismiss", ViceExpansion072State.INSTANCE.rulings, "case-dismiss", "CASE_DISMISS", "justice.case.dismiss")))
            .then(record("appeal", ViceExpansion072State.INSTANCE.rulings, "case-appeal", "CASE_APPEAL", "justice.case.appeal"))
      );
      LiteralArgumentBuilder<CommandSourceStack> ruling = Commands.literal("ruling");
      ruling.then(adminRecord("create", ViceExpansion072State.INSTANCE.rulings, "ruling", "COURT_RULING", "justice.ruling.create"));
      ruling.then(
         ((LiteralArgumentBuilder)Commands.literal("fine").requires(ViceExpansion072Commands::admin))
            .then(
               Commands.argument("targetOwnerRef", StringArgumentType.string())
                  .then(
                     Commands.argument("amount", LongArgumentType.longArg(1L))
                        .then(
                           Commands.argument("currency", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::currencies)
                              .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(ViceExpansion072Commands::rulingFine))
                        )
                  )
            )
      );
      ruling.then(adminRecord("jail", ViceExpansion072State.INSTANCE.rulings, "jail", "RULING_JAIL", "justice.ruling.jail"));
      ruling.then(
         ((LiteralArgumentBuilder)Commands.literal("account-freeze").requires(ViceExpansion072Commands::admin))
            .then(
               Commands.argument("account", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::accounts)
                  .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(ViceExpansion072Commands::rulingAccountFreeze))
            )
      );
      ruling.then(
         ((LiteralArgumentBuilder)Commands.literal("property-seize").requires(ViceExpansion072Commands::admin))
            .then(
               Commands.argument("property", StringArgumentType.word())
                  .suggests(ViceExpansion072Commands::suggestProperties)
                  .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(ViceExpansion072Commands::rulingPropertySeize))
            )
      );
      ruling.then(
         ((LiteralArgumentBuilder)Commands.literal("company-freeze").requires(ViceExpansion072Commands::admin))
            .then(
               Commands.argument("company", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::companies)
                  .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(ViceExpansion072Commands::rulingCompanyFreeze))
            )
      );
      ruling.then(
         ((LiteralArgumentBuilder)Commands.literal("bankruptcy").requires(ViceExpansion072Commands::admin))
            .then(
               Commands.argument("ownerRef", StringArgumentType.string())
                  .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(ViceExpansion072Commands::rulingBankruptcy))
            )
      );
      ruling.then(
         ((LiteralArgumentBuilder)Commands.literal("enforce").requires(ViceExpansion072Commands::admin))
            .then(
               Commands.argument("rulingId", StringArgumentType.word())
                  .suggests(ViceExpansion072Commands::suggestRulings)
                  .executes(ViceExpansion072Commands::rulingEnforce)
            )
      );
      root.then(ruling);
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("warrant")
                  .then(adminRecord("create", ViceExpansion072State.INSTANCE.borderAlerts, "warrant", "WARRANT", "justice.warrant.create")))
               .then(adminRecord("revoke", ViceExpansion072State.INSTANCE.borderAlerts, "warrant-revoke", "WARRANT_REVOKE", "justice.warrant.revoke")))
            .then(record("list", ViceExpansion072State.INSTANCE.borderAlerts, "warrant-list", "WARRANT_LIST", "justice.warrant.list"))
      );
      root.then(record("wanted", ViceExpansion072State.INSTANCE.borderAlerts, "wanted", "WANTED_QUERY", "justice.wanted"));
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("border-alert")
               .then(adminRecord("add", ViceExpansion072State.INSTANCE.borderAlerts, "alert", "BORDER_ALERT", "justice.border_alert.add")))
            .then(adminRecord("remove", ViceExpansion072State.INSTANCE.borderAlerts, "alert-remove", "BORDER_ALERT_REMOVE", "justice.border_alert.remove"))
      );
      d.register(root);
   }

   private static void property(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("property");
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mortgage")
                        .then(
                           Commands.literal("create")
                              .then(
                                 Commands.argument("property", StringArgumentType.word())
                                    .suggests(ViceExpansion072Commands::suggestProperties)
                                    .then(
                                       Commands.argument("bank", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::banks)
                                          .then(
                                             Commands.argument("amount", LongArgumentType.longArg(1L))
                                                .then(
                                                   Commands.argument("currency", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::currencies)
                                                      .then(
                                                         Commands.argument("interestRate", DoubleArgumentType.doubleArg(0.0))
                                                            .executes(ViceExpansion072Commands::mortgageCreate)
                                                      )
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("list")
                           .then(
                              Commands.argument("property", StringArgumentType.word())
                                 .suggests(ViceExpansion072Commands::suggestProperties)
                                 .executes(c -> propertyClaimList((CommandSourceStack)c.getSource(), str(c, "property"), true))
                           )
                     ))
                  .then(
                     Commands.literal("pay")
                        .then(
                           Commands.argument("mortgageId", StringArgumentType.word())
                              .suggests(ViceExpansion072Commands::suggestMortgages)
                              .then(Commands.argument("amount", LongArgumentType.longArg(1L)).executes(ViceExpansion072Commands::mortgagePay))
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("default").requires(ViceExpansion072Commands::admin))
                     .then(
                        Commands.argument("mortgageId", StringArgumentType.word())
                           .suggests(ViceExpansion072Commands::suggestMortgages)
                           .executes(
                              c -> recordStatus(
                                 (CommandSourceStack)c.getSource(),
                                 ViceExpansion072State.INSTANCE.mortgages,
                                 str(c, "mortgageId"),
                                 "DEFAULT",
                                 "property.mortgage.default"
                              )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("foreclose").requires(ViceExpansion072Commands::admin))
                  .then(
                     Commands.argument("mortgageId", StringArgumentType.word())
                        .suggests(ViceExpansion072Commands::suggestMortgages)
                        .executes(ViceExpansion072Commands::mortgageForeclose)
                  )
            )
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("lien")
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("add").requires(ViceExpansion072Commands::admin))
                           .then(
                              Commands.argument("property", StringArgumentType.word())
                                 .suggests(ViceExpansion072Commands::suggestProperties)
                                 .then(
                                    Commands.argument("claimantRef", StringArgumentType.string())
                                       .then(
                                          Commands.argument("amount", LongArgumentType.longArg(1L))
                                             .then(
                                                Commands.argument("currency", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::currencies)
                                                   .then(
                                                      Commands.argument("reason", StringArgumentType.greedyString())
                                                         .executes(ViceExpansion072Commands::lienAdd)
                                                   )
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("list")
                        .then(
                           Commands.argument("property", StringArgumentType.word())
                              .suggests(ViceExpansion072Commands::suggestProperties)
                              .executes(c -> propertyClaimList((CommandSourceStack)c.getSource(), str(c, "property"), false))
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("release").requires(ViceExpansion072Commands::admin))
                     .then(
                        Commands.argument("lienId", StringArgumentType.word())
                           .suggests(ViceExpansion072Commands::suggestLiens)
                           .executes(
                              c -> recordStatus(
                                 (CommandSourceStack)c.getSource(), ViceExpansion072State.INSTANCE.liens, str(c, "lienId"), "RELEASED", "property.lien.release"
                              )
                           )
                     )
               ))
            .then(
               Commands.literal("pay")
                  .then(
                     Commands.argument("lienId", StringArgumentType.word())
                        .suggests(ViceExpansion072Commands::suggestLiens)
                        .executes(
                           c -> recordStatus((CommandSourceStack)c.getSource(), ViceExpansion072State.INSTANCE.liens, str(c, "lienId"), "PAID", "property.lien.pay")
                        )
                  )
            )
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("eviction")
                        .then(
                           Commands.literal("notice")
                              .then(
                                 Commands.argument("leaseId", StringArgumentType.word())
                                    .suggests(ViceExpansion072Commands::suggestLeases)
                                    .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(c -> eviction(c, "NOTICE")))
                              )
                        ))
                     .then(
                        Commands.literal("file")
                           .then(
                              Commands.argument("leaseId", StringArgumentType.word())
                                 .suggests(ViceExpansion072Commands::suggestLeases)
                                 .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(c -> eviction(c, "FILED")))
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("approve").requires(ViceExpansion072Commands::admin))
                        .then(
                           Commands.argument("evictionId", StringArgumentType.word())
                              .suggests(ViceExpansion072Commands::suggestEvictions)
                              .executes(c -> evictionStatus((CommandSourceStack)c.getSource(), str(c, "evictionId"), "APPROVED"))
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("reject").requires(ViceExpansion072Commands::admin))
                     .then(
                        Commands.argument("evictionId", StringArgumentType.word())
                           .suggests(ViceExpansion072Commands::suggestEvictions)
                           .then(
                              Commands.argument("reason", StringArgumentType.greedyString())
                                 .executes(c -> evictionReject((CommandSourceStack)c.getSource(), str(c, "evictionId"), str(c, "reason")))
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("enforce").requires(ViceExpansion072Commands::admin))
                  .then(
                     Commands.argument("evictionId", StringArgumentType.word())
                        .suggests(ViceExpansion072Commands::suggestEvictions)
                        .executes(ViceExpansion072Commands::evictionEnforce)
                  )
            )
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("zoning")
               .then(adminRecord("set", ViceExpansion072State.INSTANCE.zoning, "zone", "ZONING", "property.zoning.set")))
            .then(record("view", ViceExpansion072State.INSTANCE.zoning, "zone-view", "ZONING_VIEW", "property.zoning.view"))
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("permit")
                  .then(record("request", ViceExpansion072State.INSTANCE.permits, "permit", "BUILD_PERMIT", "property.permit.request")))
               .then(adminRecord("approve", ViceExpansion072State.INSTANCE.permits, "permit-approve", "PERMIT_APPROVE", "property.permit.approve")))
            .then(adminRecord("reject", ViceExpansion072State.INSTANCE.permits, "permit-reject", "PERMIT_REJECT", "property.permit.reject"))
      );
      d.register(root);
   }

   private static void protection(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("protection");
      root.then(
         Commands.literal("info")
            .executes(
               c -> {
                  msg(
                     (CommandSourceStack)c.getSource(),
                     "§bVICE Protection Engine\n§7Rights: PROPERTY_ENTER, PROPERTY_BUILD, PROPERTY_BREAK, PROPERTY_STORAGE_ACCESS, PROPERTY_DOOR_ACCESS, PROPERTY_TERMINAL_ACCESS, PROPERTY_MANAGE, COMPANY_PROPERTY_ACCESS, GOVERNMENT_INSPECTION, JUSTICE_SEARCH_WITH_WARRANT, TAX_INSPECTION, CUSTOMS_INSPECTION, ADMIN_OVERRIDE."
                  );
                  return 1;
               }
            )
      );
      root.then(adminRecord("grant", ViceExpansion072State.INSTANCE.permits, "access", "PROTECTION_GRANT", "protection.grant"));
      root.then(adminRecord("revoke", ViceExpansion072State.INSTANCE.permits, "access-revoke", "PROTECTION_REVOKE", "protection.revoke"));
      root.then(record("list", ViceExpansion072State.INSTANCE.permits, "access-list", "PROTECTION_LIST", "protection.list"));
      d.register(root);
   }

   private static void setup(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("vice")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("setup")
                           .then(Commands.literal("wizard").executes(c -> setupWizard((CommandSourceStack)c.getSource(), false))))
                        .then(
                           Commands.literal("status")
                              .executes(c -> list((CommandSourceStack)c.getSource(), ViceExpansion072State.INSTANCE.setupWizards, "Setup wizard progress"))
                        ))
                     .then(Commands.literal("cancel").executes(c -> {
                        ViceExpansion072State.INSTANCE.setupWizards.clear();
                        ViceExpansion072State.INSTANCE.save();
                        msg((CommandSourceStack)c.getSource(), "§aSetup wizard cancelled.");
                        return 1;
                     })))
                  .then(Commands.literal("continue").executes(c -> setupWizard((CommandSourceStack)c.getSource(), true)))
            )
      );
   }

   private static void mobile(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("dm")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("group")
                           .then(record("create", ViceExpansion072State.INSTANCE.mobileGroups, "dmgrp", "DM_GROUP", "mobile.group.create")))
                        .then(record("add", ViceExpansion072State.INSTANCE.mobileGroups, "dmgrp-add", "DM_GROUP_ADD", "mobile.group.add")))
                     .then(record("remove", ViceExpansion072State.INSTANCE.mobileGroups, "dmgrp-remove", "DM_GROUP_REMOVE", "mobile.group.remove")))
                  .then(record("send", ViceExpansion072State.INSTANCE.mobileGroups, "dmmsg", "DM_GROUP_MESSAGE", "mobile.group.send"))
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("sos")
            .then(
               Commands.argument("details", StringArgumentType.greedyString())
                  .executes(
                     c -> create(
                        (CommandSourceStack)c.getSource(), ViceExpansion072State.INSTANCE.emergencyCalls, "sos", "EMERGENCY_CALL", "mobile.sos", str(c, "details")
                     )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("police")
            .then(adminRecord("broadcast", ViceExpansion072State.INSTANCE.emergencyCalls, "broadcast", "POLICE_BROADCAST", "police.broadcast"))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mobile")
               .then(
                  Commands.literal("network")
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("outage")
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("create").requires(ViceExpansion072Commands::admin))
                                    .then(
                                       Commands.argument("operator", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::mobileOperators)
                                          .then(
                                             Commands.argument("details", StringArgumentType.greedyString())
                                                .executes(ViceExpansion072Commands::outageCreate)
                                          )
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("resolve").requires(ViceExpansion072Commands::admin))
                                 .then(
                                    Commands.argument("outageId", StringArgumentType.word())
                                       .suggests(ViceExpansion072Commands::suggestOutages)
                                       .executes(ViceExpansion072Commands::outageResolve)
                                 )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("coverage")
                     .then(record("map", ViceExpansion072State.INSTANCE.mobileOutages, "coverage-map", "COVERAGE_MAP", "mobile.coverage.map")))
                  .then(record("check", ViceExpansion072State.INSTANCE.mobileOutages, "coverage-check", "COVERAGE_CHECK", "mobile.coverage.check"))
            )
      );
   }

   private static void economy(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("economy")
            .then(
               ((LiteralArgumentBuilder)Commands.literal("credit")
                     .then(
                        Commands.literal("score")
                           .then(
                              Commands.argument("ownerRef", StringArgumentType.string())
                                 .executes(c -> credit((CommandSourceStack)c.getSource(), str(c, "ownerRef"), false))
                           )
                     ))
                  .then(
                     Commands.literal("report")
                        .then(
                           Commands.argument("ownerRef", StringArgumentType.string())
                              .executes(c -> credit((CommandSourceStack)c.getSource(), str(c, "ownerRef"), true))
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("bank")
            .then(
               Commands.literal("account")
                  .then(
                     Commands.literal("overdraft")
                        .then(adminRecord("set", ViceExpansion072State.INSTANCE.creditProfiles, "overdraft", "OVERDRAFT", "bank.account.overdraft"))
                  )
            )
      );
   }

   private static void tax(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("tax");
      root.then(
         Commands.literal("notice")
            .then(
               Commands.literal("appeal")
                  .then(
                     Commands.argument("noticeId", StringArgumentType.word())
                        .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(ViceExpansion072Commands::taxNoticeAppeal))
                  )
            )
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("income")
               .then(adminRecord("configure", ViceExpansion072State.INSTANCE.taxCases, "income-tax", "INCOME_TAX_CONFIG", "tax.income.configure")))
            .then(adminRecord("assess", ViceExpansion072State.INSTANCE.taxCases, "income-assess", "INCOME_TAX_ASSESSMENT", "tax.income.assess"))
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("corporate")
               .then(adminRecord("configure", ViceExpansion072State.INSTANCE.taxCases, "corp-tax", "CORPORATE_TAX_CONFIG", "tax.corporate.configure")))
            .then(adminRecord("assess", ViceExpansion072State.INSTANCE.taxCases, "corp-assess", "CORPORATE_TAX_ASSESSMENT", "tax.corporate.assess"))
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("property")
               .then(adminRecord("configure", ViceExpansion072State.INSTANCE.taxCases, "property-tax", "PROPERTY_TAX_CONFIG", "tax.property.configure")))
            .then(adminRecord("assess", ViceExpansion072State.INSTANCE.taxCases, "property-assess", "PROPERTY_TAX_ASSESSMENT", "tax.property.assess"))
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("customs")
                  .then(record("appeal", ViceExpansion072State.INSTANCE.taxCases, "customs-appeal", "CUSTOMS_APPEAL", "tax.customs.appeal")))
               .then(adminRecord("approve", ViceExpansion072State.INSTANCE.taxCases, "customs-approve", "CUSTOMS_APPEAL_APPROVE", "tax.customs.appeal.approve")))
            .then(adminRecord("reject", ViceExpansion072State.INSTANCE.taxCases, "customs-reject", "CUSTOMS_APPEAL_REJECT", "tax.customs.appeal.reject"))
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("audit")
                  .then(adminRecord("open", ViceExpansion072State.INSTANCE.taxCases, "audit", "TAX_AUDIT", "tax.audit.open")))
               .then(adminRecord("close", ViceExpansion072State.INSTANCE.taxCases, "audit-close", "TAX_AUDIT_CLOSE", "tax.audit.close")))
            .then(adminRecord("assess", ViceExpansion072State.INSTANCE.taxCases, "audit-assess", "TAX_AUDIT_ASSESS", "tax.audit.assess"))
      );
      root.then(
         Commands.literal("debt")
            .then(
               ((LiteralArgumentBuilder)Commands.literal("plan")
                     .then(record("create", ViceExpansion072State.INSTANCE.taxCases, "tax-plan", "TAX_DEBT_PLAN", "tax.debt.plan.create")))
                  .then(record("pay", ViceExpansion072State.INSTANCE.taxCases, "tax-plan-pay", "TAX_DEBT_PLAN_PAY", "tax.debt.plan.pay"))
            )
      );
      d.register(root);
   }

   private static void documents(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "documents"
                        )
                        .then(Commands.literal("inbox").executes(c -> documentsInbox((CommandSourceStack)c.getSource()))))
                     .then(
                        Commands.literal("view")
                           .then(
                              Commands.argument("id", StringArgumentType.word())
                                 .suggests(ViceExpansion072Commands::suggestDocuments)
                                 .executes(c -> documentView((CommandSourceStack)c.getSource(), str(c, "id")))
                           )
                     ))
                  .then(
                     Commands.literal("sign")
                        .then(
                           Commands.argument("id", StringArgumentType.word())
                              .suggests(ViceExpansion072Commands::suggestDocuments)
                              .executes(c -> documentStatus((CommandSourceStack)c.getSource(), str(c, "id"), "SIGNED"))
                        )
                  ))
               .then(
                  Commands.literal("appeal")
                     .then(
                        Commands.argument("id", StringArgumentType.word())
                           .suggests(ViceExpansion072Commands::suggestDocuments)
                           .then(
                              Commands.argument("reason", StringArgumentType.greedyString())
                                 .executes(c -> documentAppeal((CommandSourceStack)c.getSource(), str(c, "id"), str(c, "reason")))
                           )
                     )
               ))
            .then(
               Commands.literal("archive")
                  .then(
                     Commands.argument("id", StringArgumentType.word())
                        .suggests(ViceExpansion072Commands::suggestDocuments)
                        .executes(c -> documentStatus((CommandSourceStack)c.getSource(), str(c, "id"), "ARCHIVED"))
                  )
            )
      );
   }

   private static void shop(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("shop");
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("employee")
               .then(record("add", ViceExpansion072State.INSTANCE.shopRecords, "shop-emp", "SHOP_EMPLOYEE", "shop.employee.add")))
            .then(record("remove", ViceExpansion072State.INSTANCE.shopRecords, "shop-emp-remove", "SHOP_EMPLOYEE_REMOVE", "shop.employee.remove"))
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("license")
                     .then(record("request", ViceExpansion072State.INSTANCE.shopRecords, "license", "SHOP_LICENSE", "shop.license.request")))
                  .then(adminRecord("approve", ViceExpansion072State.INSTANCE.shopRecords, "license-approve", "SHOP_LICENSE_APPROVE", "shop.license.approve")))
               .then(adminRecord("revoke", ViceExpansion072State.INSTANCE.shopRecords, "license-revoke", "SHOP_LICENSE_REVOKE", "shop.license.revoke")))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("require").requires(ViceExpansion072Commands::admin))
                  .then(
                     Commands.argument("jurisdiction", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::jurisdictions)
                        .then(Commands.argument("enabled", BoolArgumentType.bool()).executes(ViceExpansion072Commands::shopLicenseRequire))
                  )
            )
      );
      root.then(record("refund", ViceExpansion072State.INSTANCE.shopRecords, "refund", "SHOP_REFUND", "shop.refund"));
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("coupon")
               .then(record("create", ViceExpansion072State.INSTANCE.shopRecords, "coupon", "SHOP_COUPON", "shop.coupon.create")))
            .then(record("redeem", ViceExpansion072State.INSTANCE.shopRecords, "coupon-use", "SHOP_COUPON_REDEEM", "shop.coupon.redeem"))
      );
      root.then(
         Commands.literal("supplier")
            .then(
               Commands.literal("contract")
                  .then(record("create", ViceExpansion072State.INSTANCE.shopRecords, "supplier", "SHOP_SUPPLIER_CONTRACT", "shop.supplier.contract"))
            )
      );
      d.register(root);
   }

   private static void identity(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("identity");
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("license")
               .then(adminRecord("issue", ViceExpansion072State.INSTANCE.licenses, "license", "LICENSE", "identity.license.issue")))
            .then(adminRecord("revoke", ViceExpansion072State.INSTANCE.licenses, "license-revoke", "LICENSE_REVOKE", "identity.license.revoke"))
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("permit")
               .then(adminRecord("issue", ViceExpansion072State.INSTANCE.licenses, "permit", "PERMIT", "identity.permit.issue")))
            .then(adminRecord("revoke", ViceExpansion072State.INSTANCE.licenses, "permit-revoke", "PERMIT_REVOKE", "identity.permit.revoke"))
      );
      root.then(
         Commands.literal("document")
            .then(record("verify", ViceExpansion072State.INSTANCE.licenses, "verify", "DOCUMENT_VERIFY", "identity.document.verify"))
      );
      d.register(root);
   }

   private static int mortgageCreate(CommandContext<CommandSourceStack> c) {
      String propertyId = str(c, "property");
      PropertyState.PropertyRecord property = PropertyState.INSTANCE.properties.get(propertyId);
      if (property == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      } else {
         UUID actor = actorUuid((CommandSourceStack)c.getSource());
         if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canTransferProperty(actor, property)) {
            msg(
               (CommandSourceStack)c.getSource(),
               PropertyPermissionService.denial(property, PropertyPermissionService.PropertyAction.TRANSFER)
                  + "\n§7A mortgage pledges property, so transfer/pledge authority is required."
            );
            return 0;
         } else {
            String bank = str(c, "bank");
            if (!MoneyState.INSTANCE.banks.containsKey(bank) && ViceCoreState.INSTANCE.institutions.get(bank) == null) {
               msg((CommandSourceStack)c.getSource(), "§cUnknown bank or banking institution.");
               return 0;
            } else {
               long amount = LongArgumentType.getLong(c, "amount");
               String currency = str(c, "currency").toUpperCase(Locale.ROOT);
               double rate = DoubleArgumentType.getDouble(c, "interestRate");
               ViceExpansion072State.Record mortgage = ViceExpansion072State.INSTANCE
                  .create(ViceExpansion072State.INSTANCE.mortgages, "mortgage", "MORTGAGE", actor((CommandSourceStack)c.getSource()));
               mortgage.ownerRef = PropertyPermissionService.ownerRef(property);
               mortgage.targetRef = property.id;
               mortgage.jurisdictionId = property.jurisdictionId;
               mortgage.title = "Mortgage on " + property.propertyNumber;
               mortgage.description = MoneyState.formatAmount(amount, currency) + " at " + rate + "%";
               mortgage.fields.put("propertyId", property.id);
               mortgage.fields.put("borrowerOwnerRef", mortgage.ownerRef);
               mortgage.fields.put("bank", bank);
               mortgage.fields.put("amount", Long.toString(amount));
               mortgage.fields.put("outstanding", Long.toString(amount));
               mortgage.fields.put("currency", currency);
               mortgage.fields.put("interestRate", Double.toString(rate));
               ViceExpansion072State.Record lien = ViceExpansion072State.INSTANCE
                  .create(ViceExpansion072State.INSTANCE.liens, "lien", "MORTGAGE_LIEN", actor((CommandSourceStack)c.getSource()));
               lien.ownerRef = mortgage.ownerRef;
               lien.targetRef = property.id;
               lien.jurisdictionId = property.jurisdictionId;
               lien.title = "Mortgage lien " + mortgage.id;
               lien.description = "Bank " + bank + " lien for " + MoneyState.formatAmount(amount, currency);
               lien.fields.put("propertyId", property.id);
               lien.fields.put("mortgageId", mortgage.id);
               lien.fields.put("claimantRef", "bank:" + bank);
               lien.fields.put("amount", Long.toString(amount));
               lien.fields.put("currency", currency);
               lien.fields.put("priority", "SECURED_BANK_LOAN");
               property.metadata.put("hasMortgage", "true");
               property.metadata.put("lastMortgageId", mortgage.id);
               PropertyState.INSTANCE.save();
               ViceExpansion072State.INSTANCE.save();
               audit("property.mortgage.create", mortgage.id, mortgage.ownerRef, mortgage.description);
               audit("property.lien.add", lien.id, mortgage.ownerRef, lien.description);
               msg(
                  (CommandSourceStack)c.getSource(),
                  "§aMortgage created: §f"
                     + mortgage.id
                     + "§a and secured lien §f"
                     + lien.id
                     + "§a. Property cannot be sold cleanly until the mortgage/lien is released."
               );
               return 1;
            }
         }
      }
   }

   private static int mortgagePay(CommandContext<CommandSourceStack> c) {
      String id = str(c, "mortgageId");
      ViceExpansion072State.Record mortgage = ViceExpansion072State.INSTANCE.mortgages.get(id);
      if (mortgage == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown mortgage.");
         return 0;
      }

      long amount = LongArgumentType.getLong(c, "amount");
      long outstanding = parseLong(mortgage.fields.get("outstanding"), parseLong(mortgage.fields.get("amount"), 0L));
      outstanding = Math.max(0L, outstanding - amount);
      mortgage.fields.put("outstanding", Long.toString(outstanding));
      mortgage.status = outstanding == 0L ? "PAID" : "ACTIVE";
      mortgage.updatedAt = ViceCoreState.now();
      if (outstanding == 0L) {
         for (ViceExpansion072State.Record lien : ViceExpansion072State.INSTANCE.liens.values()) {
            if (lien != null && id.equals(lien.fields.get("mortgageId"))) {
               lien.status = "RELEASED";
               lien.updatedAt = ViceCoreState.now();
            }
         }
      }

      ViceExpansion072State.INSTANCE.save();
      audit("property.mortgage.pay", id, mortgage.ownerRef, Long.toString(amount));
      msg(
         (CommandSourceStack)c.getSource(),
         outstanding == 0L
            ? "§aMortgage paid and linked lien released."
            : "§aMortgage payment recorded. Outstanding: §f" + MoneyState.formatAmount(outstanding, mortgage.fields.getOrDefault("currency", ""))
      );
      return 1;
   }

   private static int mortgageForeclose(CommandContext<CommandSourceStack> c) {
      String id = str(c, "mortgageId");
      ViceExpansion072State.Record mortgage = ViceExpansion072State.INSTANCE.mortgages.get(id);
      if (mortgage == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown mortgage.");
         return 0;
      }

      mortgage.status = "FORECLOSURE";
      mortgage.updatedAt = ViceCoreState.now();
      String propertyId = mortgage.fields.get("propertyId");
      PropertyState.PropertyRecord property = PropertyState.INSTANCE.properties.get(propertyId);
      if (property != null) {
         property.status = PropertyState.PropertyStatus.FROZEN;
         property.metadata.put("courtFrozen", "true");
         property.metadata.put("foreclosureMortgageId", id);
         PropertyState.INSTANCE.save();
      }

      ViceExpansion072State.INSTANCE.save();
      audit("property.mortgage.foreclose", id, mortgage.ownerRef, propertyId);
      msg((CommandSourceStack)c.getSource(), "§eForeclosure started. Property is frozen pending court/registry action.");
      return 1;
   }

   private static int lienAdd(CommandContext<CommandSourceStack> c) {
      String propertyId = str(c, "property");
      PropertyState.PropertyRecord property = PropertyState.INSTANCE.properties.get(propertyId);
      if (property == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      } else {
         String claimant = ViceOwnerRefService.normalize(str(c, "claimantRef"));
         long amount = LongArgumentType.getLong(c, "amount");
         String currency = str(c, "currency").toUpperCase(Locale.ROOT);
         String reason = str(c, "reason");
         ViceExpansion072State.Record lien = ViceExpansion072State.INSTANCE
            .create(ViceExpansion072State.INSTANCE.liens, "lien", "PROPERTY_LIEN", actor((CommandSourceStack)c.getSource()));
         lien.ownerRef = PropertyPermissionService.ownerRef(property);
         lien.targetRef = property.id;
         lien.jurisdictionId = property.jurisdictionId;
         lien.title = "Lien on " + property.propertyNumber;
         lien.description = reason;
         lien.fields.put("propertyId", property.id);
         lien.fields.put("claimantRef", claimant);
         lien.fields.put("amount", Long.toString(amount));
         lien.fields.put("currency", currency);
         lien.fields.put("reason", reason);
         property.metadata.put("hasLien", "true");
         PropertyState.INSTANCE.save();
         ViceExpansion072State.INSTANCE.save();
         audit("property.lien.add", lien.id, lien.ownerRef, reason);
         msg(
            (CommandSourceStack)c.getSource(),
            "§aLien added: §f" + lien.id + " §7" + MoneyState.formatAmount(amount, currency) + ". Property sale is blocked until release/payment."
         );
         return 1;
      }
   }

   private static int propertyClaimList(CommandSourceStack s, String propertyId, boolean mortgages) {
      PropertyState.PropertyRecord property = PropertyState.INSTANCE.properties.get(propertyId);
      if (property == null) {
         msg(s, "§cUnknown property.");
         return 0;
      }

      StringBuilder out = new StringBuilder(mortgages ? "§bMortgages for §f" : "§bLiens for §f").append(property.propertyNumber);
      int count = 0;
      Map<String, ViceExpansion072State.Record> map = mortgages ? ViceExpansion072State.INSTANCE.mortgages : ViceExpansion072State.INSTANCE.liens;

      for (ViceExpansion072State.Record r : map.values()) {
         if (r != null && r.fields != null && propertyId.equals(r.fields.get("propertyId"))) {
            count++;
            out.append("\n§8- §f")
               .append(r.id)
               .append(" §7")
               .append(r.status)
               .append(" §7")
               .append(
                  MoneyState.formatAmount(
                     parseLong(r.fields.getOrDefault("outstanding", r.fields.getOrDefault("amount", "0")), 0L), r.fields.getOrDefault("currency", "")
                  )
               )
               .append(" §8")
               .append(r.description == null ? "" : r.description);
         }
      }

      if (count == 0) {
         out.append("\n§7None.");
      }

      msg(s, out.toString());
      return count == 0 ? 0 : 1;
   }

   private static int recordStatus(CommandSourceStack s, Map<String, ViceExpansion072State.Record> map, String id, String status, String audit) {
      ViceExpansion072State.Record r = map.get(id);
      if (r == null) {
         msg(s, "§cUnknown record.");
         return 0;
      } else {
         r.status = status;
         r.updatedAt = ViceCoreState.now();
         ViceExpansion072State.INSTANCE.save();
         audit(audit, id, r.ownerRef, status);
         msg(s, "§aUpdated §f" + id + "§a to §f" + status + "§a.");
         return 1;
      }
   }

   private static int rulingAccountFreeze(CommandContext<CommandSourceStack> c) {
      String accountId = str(c, "account");
      MoneyState.Account account = MoneyState.INSTANCE.accounts.get(accountId);
      if (account == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown account.");
         return 0;
      } else {
         account.frozen = true;
         MoneyState.INSTANCE.save();
         ViceExpansion072State.Record ruling = ViceExpansion072State.INSTANCE
            .create(ViceExpansion072State.INSTANCE.rulings, "freeze", "RULING_ACCOUNT_FREEZE", actor((CommandSourceStack)c.getSource()));
         ruling.ownerRef = MoneyState.INSTANCE.accountOwnerRef(accountId);
         ruling.targetRef = accountId;
         ruling.title = "Account freeze order";
         ruling.description = str(c, "reason");
         ruling.fields.put("account", accountId);
         ruling.fields.put("reason", ruling.description);
         ViceExpansion072State.OfficialDocument doc = legalDoc(
            "BANK_ACCOUNT_FREEZE_NOTICE",
            "",
            "",
            ruling.ownerRef,
            "Court freeze on " + ViceDisplayApi.label("account", accountId) + ": " + ruling.description,
            actor((CommandSourceStack)c.getSource()),
            Map.of("rulingId", ruling.id, "account", accountId)
         );
         ruling.fields.put("documentRef", doc.documentId);
         ViceExpansion072State.INSTANCE.save();
         audit("justice.ruling.account_freeze", ruling.id, ruling.ownerRef, accountId + " " + ruling.description);
         msg(
            (CommandSourceStack)c.getSource(),
            "§aCourt freeze enforced on §f"
               + ViceDisplayApi.label("account", accountId)
               + " §8(ID: "
               + accountId
               + ")§a. Transfers from or to this account are now blocked."
         );
         return 1;
      }
   }

   private static int rulingFine(CommandContext<CommandSourceStack> c) {
      String ownerRef = ViceOwnerRefService.normalize(str(c, "targetOwnerRef"));
      long amount = LongArgumentType.getLong(c, "amount");
      String currency = str(c, "currency").toUpperCase(Locale.ROOT);
      String reason = str(c, "reason");
      ViceExpansion072State.CourtRuling ruling = ViceExpansion072State.INSTANCE
         .createTyped(ViceExpansion072State.INSTANCE.rulings, "fine", "RULING_FINE", actor((CommandSourceStack)c.getSource()), new ViceExpansion072State.CourtRuling());
      ruling.ownerRef = ownerRef;
      ruling.targetRef = ownerRef;
      ruling.fineMinor = amount;
      ruling.title = "Court fine for " + ViceDisplayApi.label("owner", ownerRef);
      ruling.description = reason;
      ruling.fields.put("targetOwnerRef", ownerRef);
      ruling.fields.put("amount", Long.toString(amount));
      ruling.fields.put("currency", currency);
      ruling.fields.put("reason", reason);
      ruling.fields.put("enforcement", "FINE_NOTICE");
      ViceExpansion072State.OfficialDocument doc = legalDoc(
         "COURT_FINE_NOTICE",
         "",
         "",
         ownerRef,
         "Court fine: " + MoneyState.formatAmount(amount, currency) + ". " + reason,
         actor((CommandSourceStack)c.getSource()),
         Map.of("rulingId", ruling.id, "targetOwnerRef", ownerRef)
      );
      doc.appealable = true;
      ruling.fields.put("documentRef", doc.documentId);
      ViceExpansion072State.INSTANCE.save();
      audit("justice.ruling.fine", ruling.id, ownerRef, MoneyState.formatAmount(amount, currency) + " " + reason);
      msg(
         (CommandSourceStack)c.getSource(),
         "§aFine ruling created for §f"
            + ViceDisplayApi.label("owner", ownerRef)
            + "§a: §f"
            + MoneyState.formatAmount(amount, currency)
            + "§a. Document ID: §f"
            + doc.documentId
      );
      return 1;
   }

   private static int rulingPropertySeize(CommandContext<CommandSourceStack> c) {
      String propertyId = str(c, "property");
      PropertyState.PropertyRecord property = PropertyState.INSTANCE.properties.get(propertyId);
      if (property == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown property.");
         return 0;
      } else {
         property.status = PropertyState.PropertyStatus.SEIZED;
         property.metadata.put("courtFrozen", "true");
         property.metadata.put("seizureReason", str(c, "reason"));
         PropertyState.INSTANCE.save();
         ViceExpansion072State.Record ruling = ViceExpansion072State.INSTANCE
            .create(ViceExpansion072State.INSTANCE.rulings, "seize", "RULING_PROPERTY_SEIZE", actor((CommandSourceStack)c.getSource()));
         ruling.ownerRef = PropertyPermissionService.ownerRef(property);
         ruling.targetRef = property.id;
         ruling.jurisdictionId = property.jurisdictionId;
         ruling.title = "Property seizure order";
         ruling.description = str(c, "reason");
         ruling.fields.put("propertyId", property.id);
         ruling.fields.put("reason", ruling.description);
         ViceExpansion072State.OfficialDocument doc = legalDoc(
            "PROPERTY_SEIZURE_ORDER",
            "",
            property.jurisdictionId,
            ruling.ownerRef,
            "Property seizure/freeze order for " + property.propertyNumber + ": " + ruling.description,
            actor((CommandSourceStack)c.getSource()),
            Map.of("rulingId", ruling.id, "propertyId", property.id)
         );
         ruling.fields.put("documentRef", doc.documentId);
         ViceExpansion072State.INSTANCE.save();
         audit("justice.ruling.property_seize", ruling.id, ruling.ownerRef, property.id + " " + ruling.description);
         msg(
            (CommandSourceStack)c.getSource(),
            "§aProperty seized/frozen by court order: §f"
               + property.propertyNumber
               + " §8(ID: "
               + property.id
               + ")§a. Sale and major asset actions are blocked."
         );
         return 1;
      }
   }

   private static int rulingCompanyFreeze(CommandContext<CommandSourceStack> c) {
      ViceCoreState.Institution company = ViceCoreState.INSTANCE.findCompany(str(c, "company"));
      if (company == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown company.");
         return 0;
      } else {
         company.status = ViceCoreState.InstitutionStatus.SUSPENDED;
         company.metadata.put("courtFrozen", "true");
         company.metadata.put("courtFreezeReason", str(c, "reason"));
         company.updatedTimestamp = ViceCoreState.now();
         ViceExpansion072State.Record ruling = ViceExpansion072State.INSTANCE
            .create(ViceExpansion072State.INSTANCE.rulings, "company-freeze", "RULING_COMPANY_FREEZE", actor((CommandSourceStack)c.getSource()));
         ruling.ownerRef = "company:" + company.id;
         ruling.targetRef = company.id;
         ruling.title = "Company freeze order";
         ruling.description = str(c, "reason");
         ruling.fields.put("companyId", company.id);
         ruling.fields.put("reason", ruling.description);
         ViceExpansion072State.OfficialDocument doc = legalDoc(
            "COMPANY_FREEZE_ORDER",
            "",
            company.jurisdictionId,
            ruling.ownerRef,
            "Company freeze order for " + company.displayName + ": " + ruling.description,
            actor((CommandSourceStack)c.getSource()),
            Map.of("rulingId", ruling.id, "companyId", company.id)
         );
         ruling.fields.put("documentRef", doc.documentId);
         ViceCoreState.INSTANCE.save();
         ViceExpansion072State.INSTANCE.save();
         audit("justice.ruling.company_freeze", ruling.id, ruling.ownerRef, company.displayName + " " + ruling.description);
         msg((CommandSourceStack)c.getSource(), "§aCompany frozen by court order: §f" + company.displayName + " §8(ID: " + company.id + ")");
         return 1;
      }
   }

   private static int rulingBankruptcy(CommandContext<CommandSourceStack> c) {
      String ownerRef = ViceOwnerRefService.normalize(str(c, "ownerRef"));
      ViceExpansion072State.Record bankruptcy = ViceExpansion072State.INSTANCE
         .create(
            ViceExpansion072State.INSTANCE.bankruptcyCases,
            "bk-court",
            ownerRef.startsWith("company:") ? "COMPANY_BANKRUPTCY_FILE" : "PLAYER_BANKRUPTCY_FILE",
            actor((CommandSourceStack)c.getSource())
         );
      bankruptcy.ownerRef = ownerRef;
      bankruptcy.targetRef = ownerRef;
      bankruptcy.status = "BANKRUPTCY_PROTECTION";
      bankruptcy.title = "Court-ordered bankruptcy";
      bankruptcy.description = str(c, "reason");
      bankruptcy.fields.put("ownerRef", ownerRef);
      bankruptcy.fields.put("courtOrdered", "true");
      bankruptcy.fields.put("reason", bankruptcy.description);
      ViceExpansion072State.OfficialDocument bkDoc = legalDoc(
         "BANKRUPTCY_FILING",
         "",
         "",
         ownerRef,
         "Court-ordered bankruptcy: " + bankruptcy.description,
         actor((CommandSourceStack)c.getSource()),
         Map.of("bankruptcyCaseId", bankruptcy.id)
      );
      bankruptcy.fields.put("documentRef", bkDoc.documentId);
      ViceExpansion072State.Record ruling = ViceExpansion072State.INSTANCE
         .create(ViceExpansion072State.INSTANCE.rulings, "ruling-bankruptcy", "RULING_BANKRUPTCY", actor((CommandSourceStack)c.getSource()));
      ruling.ownerRef = ownerRef;
      ruling.targetRef = bankruptcy.id;
      ruling.title = "Bankruptcy order";
      ruling.description = bankruptcy.description;
      ruling.fields.put("bankruptcyCaseId", bankruptcy.id);
      ruling.fields.put("documentRef", bkDoc.documentId);
      ViceExpansion072State.INSTANCE.save();
      audit("justice.ruling.bankruptcy", ruling.id, ownerRef, bankruptcy.id + " " + bankruptcy.description);
      msg((CommandSourceStack)c.getSource(), "§aBankruptcy case opened for §f" + ViceDisplayApi.label("owner", ownerRef) + "§a. Case ID: §f" + bankruptcy.id);
      return 1;
   }

   private static int rulingEnforce(CommandContext<CommandSourceStack> c) {
      String id = str(c, "rulingId");
      ViceExpansion072State.Record ruling = ViceExpansion072State.INSTANCE.rulings.get(id);
      if (ruling == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown ruling.");
         return 0;
      } else if ("ENFORCED".equalsIgnoreCase(ruling.status)) {
         msg((CommandSourceStack)c.getSource(), "§eRuling already enforced. Ruling ID: §f" + id);
         return 1;
      } else {
         ruling.status = "ENFORCED";
         ruling.fields.put("enforcedAt", ViceCoreState.now());
         ruling.updatedAt = ViceCoreState.now();
         ViceExpansion072State.INSTANCE.save();
         audit("justice.ruling.enforce", id, ruling.ownerRef, ruling.title + " " + ruling.description);
         msg(
            (CommandSourceStack)c.getSource(),
            "§aRuling marked enforced: §f" + (ruling.title != null && !ruling.title.isBlank() ? ruling.title : "Ruling") + " §8(ID: " + id + ")"
         );
         return 1;
      }
   }

   private static int shopLicenseRequire(CommandContext<CommandSourceStack> c) {
      ViceCoreState.Jurisdiction jurisdiction = ViceCoreState.INSTANCE.findJurisdiction(str(c, "jurisdiction"));
      if (jurisdiction == null) {
         jurisdiction = ViceCoreState.INSTANCE.jurisdictions.get(str(c, "jurisdiction"));
      }

      if (jurisdiction == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown jurisdiction.");
         return 0;
      } else {
         boolean enabled = BoolArgumentType.getBool(c, "enabled");
         jurisdiction.metadata.put("requireShopLicenses", Boolean.toString(enabled));
         jurisdiction.updatedTimestamp = ViceCoreState.now();
         ViceExpansion072State.Record policy = ViceExpansion072State.INSTANCE
            .create(ViceExpansion072State.INSTANCE.shopRecords, "shop-policy", "SHOP_LICENSE_POLICY", actor((CommandSourceStack)c.getSource()));
         policy.jurisdictionId = jurisdiction.id;
         policy.status = enabled ? "ACTIVE" : "DISABLED";
         policy.title = "Shop license policy";
         policy.description = "Shop licenses " + (enabled ? "required" : "optional") + " in " + jurisdiction.name;
         policy.fields.put("jurisdictionId", jurisdiction.id);
         policy.fields.put("enabled", Boolean.toString(enabled));
         ViceCoreState.INSTANCE.save();
         ViceExpansion072State.INSTANCE.save();
         audit("shop.license.policy", policy.id, "jurisdiction:" + jurisdiction.id, policy.description);
         msg(
            (CommandSourceStack)c.getSource(),
            "§aShop licenses are now §f" + (enabled ? "required" : "optional") + "§a in §f" + jurisdiction.name + " §8(ID: " + jurisdiction.id + ")"
         );
         return 1;
      }
   }

   private static int eviction(CommandContext<CommandSourceStack> c, String status) {
      String leaseId = str(c, "leaseId");
      PropertyState.LeaseRecord lease = PropertyState.INSTANCE.leases.get(leaseId);
      if (lease == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown lease.");
         return 0;
      }

      PropertyState.PropertyRecord property = PropertyState.INSTANCE.properties.get(lease.propertyId);
      UUID actor = actorUuid((CommandSourceStack)c.getSource());
      if (actor != null && !admin((CommandSourceStack)c.getSource()) && !PropertyPermissionService.canLeaseProperty(actor, property)) {
         msg((CommandSourceStack)c.getSource(), PropertyPermissionService.denial(property, PropertyPermissionService.PropertyAction.LEASE));
         return 0;
      }

      ViceExpansion072State.Record r = ViceExpansion072State.INSTANCE
         .create(ViceExpansion072State.INSTANCE.evictions, "eviction", "EVICTION_" + status, actor((CommandSourceStack)c.getSource()));
      r.ownerRef = property == null ? "" : PropertyPermissionService.ownerRef(property);
      r.targetRef = leaseId;
      r.jurisdictionId = property == null ? "" : property.jurisdictionId;
      r.title = "Eviction " + status.toLowerCase(Locale.ROOT);
      r.description = str(c, "reason");
      r.status = status;
      r.fields.put("leaseId", leaseId);
      r.fields.put("propertyId", lease.propertyId);
      r.fields
         .put("tenantOwnerRef", lease.metadata == null ? lease.tenantInstitutionId : lease.metadata.getOrDefault("tenantOwnerRef", lease.tenantInstitutionId));
      r.fields.put("reason", r.description);
      lease.status = PropertyState.LeaseStatus.EVICTION_PENDING.name();
      if (property != null) {
         property.updatedTimestamp = ViceCoreState.now();
      }

      PropertyState.INSTANCE.save();
      ViceExpansion072State.INSTANCE.save();
      audit("property.eviction." + status.toLowerCase(Locale.ROOT), r.id, r.ownerRef, leaseId + " " + r.description);
      msg(
         (CommandSourceStack)c.getSource(),
         "§aEviction "
            + status.toLowerCase(Locale.ROOT)
            + " for property §f"
            + (property == null ? "" : property.propertyNumber)
            + "§a. Eviction ID: §f"
            + r.id
            + " §7Lease ID: §f"
            + leaseId
      );
      return 1;
   }

   private static int evictionStatus(CommandSourceStack s, String evictionId, String status) {
      ViceExpansion072State.Record r = ViceExpansion072State.INSTANCE.evictions.get(evictionId);
      if (r == null) {
         msg(s, "§cUnknown eviction.");
         return 0;
      } else {
         r.status = status;
         r.updatedAt = ViceCoreState.now();
         ViceExpansion072State.INSTANCE.save();
         audit("property.eviction." + status.toLowerCase(Locale.ROOT), evictionId, r.ownerRef, r.fields.getOrDefault("leaseId", ""));
         msg(s, "§aEviction updated to §f" + status + "§a. Eviction ID: §f" + evictionId);
         return 1;
      }
   }

   private static int evictionReject(CommandSourceStack s, String evictionId, String reason) {
      ViceExpansion072State.Record r = ViceExpansion072State.INSTANCE.evictions.get(evictionId);
      if (r == null) {
         msg(s, "§cUnknown eviction.");
         return 0;
      }

      r.status = "REJECTED";
      r.fields.put("decisionReason", reason);
      r.updatedAt = ViceCoreState.now();
      PropertyState.LeaseRecord lease = PropertyState.INSTANCE.leases.get(r.fields.get("leaseId"));
      if (lease != null && PropertyState.LeaseStatus.EVICTION_PENDING.name().equals(lease.status)) {
         lease.status = PropertyState.LeaseStatus.ACTIVE.name();
      }

      PropertyState.INSTANCE.save();
      ViceExpansion072State.INSTANCE.save();
      audit("property.eviction.rejected", evictionId, r.ownerRef, reason);
      msg(s, "§eEviction rejected. Eviction ID: §f" + evictionId);
      return 1;
   }

   private static int evictionEnforce(CommandContext<CommandSourceStack> c) {
      String evictionId = str(c, "evictionId");
      ViceExpansion072State.Record r = ViceExpansion072State.INSTANCE.evictions.get(evictionId);
      if (r == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown eviction.");
         return 0;
      }

      if (!"APPROVED".equalsIgnoreCase(r.status)) {
         msg((CommandSourceStack)c.getSource(), "§cEviction must be approved before enforcement.");
         return 0;
      }

      PropertyState.LeaseRecord lease = PropertyState.INSTANCE.leases.get(r.fields.get("leaseId"));
      PropertyState.PropertyRecord property = lease == null ? null : PropertyState.INSTANCE.properties.get(lease.propertyId);
      if (lease != null && property != null) {
         String tenant = r.fields.getOrDefault("tenantOwnerRef", lease.metadata == null ? "" : lease.metadata.getOrDefault("tenantOwnerRef", ""));
         if ((tenant == null || tenant.isBlank()) && lease.tenantPlayerUuid != null && !lease.tenantPlayerUuid.isBlank()) {
            tenant = "player:" + lease.tenantPlayerUuid;
         }

         if (tenant != null && !tenant.isBlank()) {
            String canonical = ViceOwnerRefService.normalize(tenant);

            for (PropertyState.PropertyAccessGrant g : PropertyState.INSTANCE.accessGrants.values()) {
               if (g != null && property.id.equals(g.propertyId) && canonical.equals(ViceOwnerRefService.normalize(g.targetOwnerRef))) {
                  g.active = false;
               }
            }

            for (ViceCoreState.TerritoryRight right : List.of(
               ViceCoreState.TerritoryRight.INTERACT,
               ViceCoreState.TerritoryRight.CONTAINER_ACCESS,
               ViceCoreState.TerritoryRight.DOOR_ACCESS,
               ViceCoreState.TerritoryRight.BUILD,
               ViceCoreState.TerritoryRight.DESTROY,
               ViceCoreState.TerritoryRight.LEASE
            )) {
               ViceCoreState.INSTANCE.revokeTerritoryRight(property.territoryId, canonical, right, actor((CommandSourceStack)c.getSource()));
            }
         }

         lease.status = PropertyState.LeaseStatus.EVICTED.name();
         lease.endTimestamp = ViceCoreState.now();

         for (PropertyState.RentalUnitRecord u : PropertyState.INSTANCE.rentalUnits.values()) {
            if (u != null && lease.id.equals(u.leaseId)) {
               u.status = "VACANT";
               u.tenantOwnerRef = "";
               u.leaseId = "";
               u.updatedTimestamp = ViceCoreState.now();
            }
         }

         r.status = "ENFORCED";
         r.updatedAt = ViceCoreState.now();
         PropertyState.INSTANCE.save();
         ViceExpansion072State.INSTANCE.save();
         audit("property.eviction.enforced", evictionId, r.ownerRef, lease.id);
         msg((CommandSourceStack)c.getSource(), "§aEviction enforced. Lease ended and tenant property access was revoked.");
         return 1;
      } else {
         msg((CommandSourceStack)c.getSource(), "§cEviction has broken lease/property link.");
         return 0;
      }
   }

   private static int outageCreate(CommandContext<CommandSourceStack> c) {
      String operator = str(c, "operator");
      if (!MobileState.INSTANCE.operators.containsKey(operator)) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown mobile operator. Outages must target a real operator so coverage checks can enforce them.");
         return 0;
      } else {
         String details = str(c, "details");
         ViceExpansion072State.Record r = ViceExpansion072State.INSTANCE
            .create(ViceExpansion072State.INSTANCE.mobileOutages, "outage", "NETWORK_OUTAGE", actor((CommandSourceStack)c.getSource()));
         r.ownerRef = "mobile_operator:" + operator;
         r.targetRef = operator;
         r.title = "Mobile network outage";
         r.description = details;
         r.fields.put("operator", operator);
         r.fields.put("details", details);
         r.fields.put("effect", "Coverage and roaming service from this operator are unavailable while active.");
         ViceExpansion072State.INSTANCE.save();
         audit("mobile.network.outage.create", r.id, r.ownerRef, operator + " " + details);
         msg(
            (CommandSourceStack)c.getSource(),
            "§aNetwork outage active for §f"
               + MobileState.INSTANCE.displayName(operator)
               + "§a. Affected players will lose service until §f/mobile network outage resolve "
               + r.id
               + "§a."
         );
         return 1;
      }
   }

   private static int outageResolve(CommandContext<CommandSourceStack> c) {
      String id = str(c, "outageId");
      ViceExpansion072State.Record r = ViceExpansion072State.INSTANCE.mobileOutages.get(id);
      if (r == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown outage.");
         return 0;
      } else {
         r.status = "RESOLVED";
         r.updatedAt = ViceCoreState.now();
         ViceExpansion072State.INSTANCE.save();
         audit("mobile.network.outage.resolve", id, r.ownerRef, r.description);
         msg((CommandSourceStack)c.getSource(), "§aNetwork outage resolved. Outage ID: §f" + id);
         return 1;
      }
   }

   private static int stockVoteCreate(CommandContext<CommandSourceStack> c) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(str(c, "ticker"));
      if (sec == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown ticker.");
         return 0;
      } else {
         ViceExpansion072State.StockVote vote = ViceExpansion072State.INSTANCE
            .createTyped(
               ViceExpansion072State.INSTANCE.stockVotes, "vote", "STOCK_VOTE", actor((CommandSourceStack)c.getSource()), new ViceExpansion072State.StockVote()
            );
         vote.targetRef = sec.ticker;
         vote.ownerRef = "company:" + sec.companyCoreId;
         vote.title = str(c, "title");
         vote.proposalTitle = vote.title;
         vote.description = str(c, "description");
         vote.fields.put("ticker", sec.ticker);
         vote.fields.put("securityId", sec.id);
         vote.fields.put("yesShares", "0");
         vote.fields.put("noShares", "0");
         vote.fields.put("abstainShares", "0");
         ViceExpansion072State.INSTANCE.save();
         audit("stock.vote.create", vote.id, vote.ownerRef, vote.title);
         msg((CommandSourceStack)c.getSource(), "§aStock vote opened for §f" + sec.displayName + "§a: §f" + vote.title + " §8(ID: " + vote.id + ")");
         return 1;
      }
   }

   private static int bankruptcyClaimFile(CommandContext<CommandSourceStack> c) {
      String caseId = str(c, "caseId");
      ViceExpansion072State.Record bankruptcy = ViceExpansion072State.INSTANCE.bankruptcyCases.get(caseId);
      if (bankruptcy == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown bankruptcy case.");
         return 0;
      } else {
         String creditor = ViceOwnerRefService.normalize(str(c, "creditorOwnerRef"));
         long amount = LongArgumentType.getLong(c, "amount");
         String currency = str(c, "currency").toUpperCase(Locale.ROOT);
         String priority = normalizeClaimPriority(str(c, "priority"));
         ViceExpansion072State.BankruptcyClaim claim = ViceExpansion072State.INSTANCE
            .createTyped(
               ViceExpansion072State.INSTANCE.bankruptcyClaims,
               "claim",
               "BANKRUPTCY_CLAIM",
               actor((CommandSourceStack)c.getSource()),
               new ViceExpansion072State.BankruptcyClaim()
            );
         claim.caseId = caseId;
         claim.creditorOwnerRef = creditor;
         claim.amountMinor = amount;
         claim.currency = currency;
         claim.priority = priority;
         claim.ownerRef = creditor;
         claim.targetRef = caseId;
         claim.title = "Bankruptcy claim";
         claim.description = str(c, "reason");
         claim.status = "FILED";
         claim.fields.put("caseId", caseId);
         claim.fields.put("creditorOwnerRef", creditor);
         claim.fields.put("amount", Long.toString(amount));
         claim.fields.put("paid", "0");
         claim.fields.put("currency", currency);
         claim.fields.put("priority", priority);
         claim.fields.put("reason", claim.description);
         ViceExpansion072State.INSTANCE.save();
         audit("company.bankruptcy.claim.file", claim.id, creditor, MoneyState.formatAmount(amount, currency) + " " + priority);
         msg(
            (CommandSourceStack)c.getSource(),
            "§aBankruptcy claim filed for §f"
               + ViceDisplayApi.label("owner", creditor)
               + "§a. Claim ID: §f"
               + claim.id
               + " §7Priority: §f"
               + priority
               + " §7Amount: §f"
               + MoneyState.formatAmount(amount, currency)
         );
         return 1;
      }
   }

   private static int capTableList(CommandSourceStack s, String companyRef) {
      ViceCoreState.Institution company = ViceCoreState.INSTANCE.findCompany(companyRef);
      if (company == null) {
         msg(s, "§cUnknown company.");
         return 0;
      }

      ViceExpansion072State.Record cap = capTableFor(company, false);
      StringBuilder out = new StringBuilder("§bCap table for §f").append(company.displayName).append(" §8(").append(company.id).append(")");
      double total = 0.0;

      for (Entry<String, String> e : cap.fields.entrySet()) {
         if (e.getKey().startsWith("owner:")) {
            double pct = parseDouble(e.getValue(), 0.0);
            total += pct;
            String owner = e.getKey().substring("owner:".length());
            out.append("\n§8- §f").append(ViceDisplayApi.label("owner", owner)).append(" §7").append(String.format(Locale.ROOT, "%.4f", pct)).append("%");
         }
      }

      out.append("\n§7Total: §f").append(String.format(Locale.ROOT, "%.4f", total)).append("%");
      out.append("\n§7Controller: §f").append(ViceDisplayApi.label("owner", cap.fields.getOrDefault("controllingOwnerRef", "")));
      msg(s, out.toString());
      return 1;
   }

   private static int capTableTransfer(CommandContext<CommandSourceStack> c) {
      ViceCoreState.Institution company = ViceCoreState.INSTANCE.findCompany(str(c, "company"));
      if (company == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown company.");
         return 0;
      } else {
         String from = ViceOwnerRefService.normalize(str(c, "fromOwnerRef"));
         String to = ViceOwnerRefService.normalize(str(c, "toOwnerRef"));
         double pct = DoubleArgumentType.getDouble(c, "percent");
         return transferCompanyStake((CommandSourceStack)c.getSource(), company, from, to, pct, false);
      }
   }

   private static int companyAcquire(CommandContext<CommandSourceStack> c) {
      ViceCoreState.Institution target = ViceCoreState.INSTANCE.findCompany(str(c, "targetCompany"));
      if (target == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown target company.");
         return 0;
      } else {
         ViceCoreState.Institution buyer = ViceCoreState.INSTANCE.findCompany(str(c, "buyerCompany"));
         if (buyer == null) {
            msg((CommandSourceStack)c.getSource(), "§cUnknown buyer company.");
            return 0;
         } else if (target.id.equalsIgnoreCase(buyer.id)) {
            msg((CommandSourceStack)c.getSource(), "§cAcquisition blocked: a company cannot buy its own cap-table stake through this command.");
            return 0;
         } else {
            String from = ViceOwnerRefService.normalize(str(c, "fromOwnerRef"));
            String to = ViceOwnerRefService.normalize("company:" + buyer.id);
            double pct = DoubleArgumentType.getDouble(c, "percent");
            return transferCompanyStake((CommandSourceStack)c.getSource(), target, from, to, pct, true);
         }
      }
   }

   private static int transferCompanyStake(CommandSourceStack source, ViceCoreState.Institution company, String from, String to, double pct, boolean acquisition) {
      ViceExpansion072State.Record cap = capTableFor(company, true);
      double fromPct = parseDouble(cap.fields.get("owner:" + from), 0.0);
      if (fromPct + 1.0E-5 < pct) {
         msg(source, "§cStake transfer blocked: " + ViceDisplayApi.label("owner", from) + " only holds " + String.format(Locale.ROOT, "%.4f", fromPct) + "%.");
         return 0;
      }

      cap.fields.put("owner:" + from, String.format(Locale.ROOT, "%.4f", Math.max(0.0, fromPct - pct)));
      cap.fields.put("owner:" + to, String.format(Locale.ROOT, "%.4f", parseDouble(cap.fields.get("owner:" + to), 0.0) + pct));
      refreshCapControl(company, cap);
      cap.updatedAt = ViceCoreState.now();
      if (acquisition && to.startsWith("company:")) {
         ViceExpansion072State.CompanyAcquisitionRecord acq = ViceExpansion072State.INSTANCE
            .createTyped(
               ViceExpansion072State.INSTANCE.stakeOffers, "acq", "COMPANY_ACQUISITION", actor(source), new ViceExpansion072State.CompanyAcquisitionRecord()
            );
         acq.ownerRef = to;
         acq.targetRef = company.id;
         acq.targetCompanyId = company.id;
         acq.buyerCompanyId = to.substring("company:".length());
         acq.sellerOwnerRef = from;
         acq.percent = pct;
         acq.status = parseDouble(cap.fields.getOrDefault("owner:" + to, "0"), 0.0) > 50.0 ? "CONTROL_ACQUIRED" : "MINORITY_STAKE";
         acq.title = "Company acquisition: " + ViceDisplayApi.label("owner", to) + " -> " + company.displayName;
         acq.description = String.format(Locale.ROOT, "%.4f%% from %s to %s", pct, from, to);
         acq.fields.put("targetCompanyId", acq.targetCompanyId);
         acq.fields.put("buyerCompanyId", acq.buyerCompanyId);
         acq.fields.put("sellerOwnerRef", from);
         acq.fields.put("percent", String.format(Locale.ROOT, "%.4f", pct));
         ViceExpansion072State.OfficialDocument doc = legalDoc(
            "COMPANY_ACQUISITION_FILING",
            "",
            company.jurisdictionId,
            to,
            acq.description,
            actor(source),
            Map.of("acquisitionId", acq.id, "targetCompanyId", company.id)
         );
         acq.fields.put("documentRef", doc.documentId);
      }

      ViceExpansion072State.INSTANCE.save();
      ViceCoreState.INSTANCE.save();
      audit(acquisition ? "company.acquisition" : "company.stake.transfer", company.id, to, String.format(Locale.ROOT, "%.4f%% from %s to %s", pct, from, to));
      String pctLabel = String.format(Locale.ROOT, "%.4f", pct);
      String controller = cap.fields.getOrDefault("controllingOwnerRef", "");
      if (acquisition) {
         msg(
            source,
            "§aAcquisition recorded: §f"
               + ViceDisplayApi.label("owner", to)
               + " §7now owns §f"
               + pctLabel
               + "% §7more of §f"
               + company.displayName
               + "§7.\n§8Company-owned assets remain owned by "
               + company.displayName
               + "; control flows through this cap table.\n§7Current controller: §f"
               + (controller.isBlank() ? "none" : ViceDisplayApi.label("owner", controller))
               + " §8(use /company stake list "
               + company.id
               + ")"
         );
      } else {
         msg(source, "§aStake transferred: §f" + pctLabel + "% §7of §f" + company.displayName + " §7to §f" + ViceDisplayApi.label("owner", to));
      }

      return 1;
   }

   private static int companyAcquisitionHelp(CommandContext<CommandSourceStack> c) {
      msg(
         (CommandSourceStack)c.getSource(),
         "§bCompany acquisition\n§7Use §f/company acquire <targetCompany> <buyerCompany> <fromOwnerRef> <percent>§7 to let one company buy a stake in another.\n§7Example: §f/company acquire PadinaPizza AvalaHolding player:<seller-uuid> 60\n§7Equivalent low-level form: §f/company stake transfer <targetCompany> <fromOwnerRef> company:<buyerCompanyId> <percent>\n§8Important: the target keeps legal ownership of its property. The buyer gains governance/control only through the cap table."
      );
      return 1;
   }

   private static ViceExpansion072State.Record capTableFor(ViceCoreState.Institution company, boolean initialize) {
      ViceExpansion072State.Record cap = ViceExpansion072State.INSTANCE.capTables.computeIfAbsent(company.id, id -> {
         ViceExpansion072State.Record r = new ViceExpansion072State.Record();
         r.id = id;
         r.type = "COMPANY_CAP_TABLE";
         r.status = "ACTIVE";
         r.ownerRef = "company:" + company.id;
         r.targetRef = company.id;
         r.title = company.displayName + " cap table";
         r.createdAt = r.updatedAt = ViceCoreState.now();
         return r;
      });
      boolean hasOwner = cap.fields.keySet().stream().anyMatch(k -> k.startsWith("owner:"));
      if (initialize && !hasOwner) {
         String founder = company.founderOwnerUuid != null && !company.founderOwnerUuid.isBlank()
            ? "player:" + company.founderOwnerUuid
            : "system:" + company.id;
         cap.fields.put("owner:" + founder, "100.0000");
      }

      refreshCapControl(company, cap);
      return cap;
   }

   private static void refreshCapControl(ViceCoreState.Institution company, ViceExpansion072State.Record cap) {
      String controller = "";
      double best = 0.0;
      double total = 0.0;

      for (Entry<String, String> e : cap.fields.entrySet()) {
         if (e.getKey().startsWith("owner:")) {
            double pct = parseDouble(e.getValue(), 0.0);
            total += pct;
            if (pct > best) {
               best = pct;
               controller = e.getKey().substring("owner:".length());
            }
         }
      }

      cap.fields.put("totalPercent", String.format(Locale.ROOT, "%.4f", total));
      cap.fields.put("controllingOwnerRef", best > 50.0 ? controller : "");
      cap.fields.put("controllingOwnerPercent", String.format(Locale.ROOT, "%.4f", best));
      company.metadata.put("capTableId", cap.id);
      company.metadata.put("controllingOwnerRef", best > 50.0 ? controller : "");
      company.metadata.put("controllingOwnerPercent", String.format(Locale.ROOT, "%.4f", best));
   }

   private static int bankruptcyCreditors(CommandSourceStack s, String caseId) {
      StringBuilder out = new StringBuilder("§bCreditors for bankruptcy case §f").append(caseId);
      int count = 0;

      for (ViceExpansion072State.Record claim : sortedBankruptcyClaims(caseId)) {
         count++;
         out.append("\n§8- §f")
            .append(claim.id)
            .append(" §7")
            .append(claim.status)
            .append(" §f")
            .append(ViceDisplayApi.label("owner", claim.fields.get("creditorOwnerRef")))
            .append(" §7")
            .append(claim.fields.getOrDefault("priority", "UNSECURED_DEBT"))
            .append(" §f")
            .append(MoneyState.formatAmount(parseLong(claim.fields.get("amount"), 0L), claim.fields.getOrDefault("currency", "")))
            .append(" §7paid §f")
            .append(MoneyState.formatAmount(parseLong(claim.fields.get("paid"), 0L), claim.fields.getOrDefault("currency", "")));
      }

      if (count == 0) {
         out.append("\n§7No creditor claims.");
      }

      msg(s, out.toString());
      return count == 0 ? 0 : 1;
   }

   private static int bankruptcyClaimReject(CommandSourceStack s, String claimId, String reason) {
      ViceExpansion072State.Record claim = ViceExpansion072State.INSTANCE.bankruptcyClaims.get(claimId);
      if (claim == null) {
         msg(s, "§cUnknown claim.");
         return 0;
      } else {
         claim.status = "REJECTED";
         claim.fields.put("rejectionReason", reason);
         claim.updatedAt = ViceCoreState.now();
         ViceExpansion072State.INSTANCE.save();
         audit("company.bankruptcy.claim.reject", claim.id, claim.ownerRef, reason);
         msg(s, "§aClaim rejected. Claim ID: §f" + claim.id);
         return 1;
      }
   }

   private static int bankruptcyLiquidate(CommandContext<CommandSourceStack> c) {
      String caseId = str(c, "caseId");
      String sourceAccount = str(c, "sourceAccount");
      ViceExpansion072State.Record bankruptcy = ViceExpansion072State.INSTANCE.bankruptcyCases.get(caseId);
      MoneyState.Account source = MoneyState.INSTANCE.accounts.get(sourceAccount);
      if (bankruptcy == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown bankruptcy case.");
         return 0;
      }

      if (source == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown liquidation source account.");
         return 0;
      }

      long paidTotal = 0L;
      int paidClaims = 0;

      for (ViceExpansion072State.Record claim : sortedBankruptcyClaims(caseId)) {
         if ("APPROVED".equalsIgnoreCase(claim.status) || "PARTIAL_PAID".equalsIgnoreCase(claim.status)) {
            String currency = claim.fields.getOrDefault("currency", source.currency);
            if (source.currency.equalsIgnoreCase(currency)) {
               long amount = parseLong(claim.fields.get("amount"), 0L);
               long paid = parseLong(claim.fields.get("paid"), 0L);
               long remaining = Math.max(0L, amount - paid);
               if (remaining > 0L && source.balance > 0L) {
                  long payment = Math.min(remaining, source.balance);
                  String creditorAccount = firstAccountForOwner(claim.fields.get("creditorOwnerRef"), currency);
                  if (creditorAccount == null) {
                     claim.fields.put("paymentIssue", "No creditor account in " + currency);
                  } else if (MoneyState.INSTANCE
                     .transferSystem(
                        sourceAccount,
                        creditorAccount,
                        payment,
                        "bankruptcy liquidation " + caseId,
                        "BANKRUPTCY-" + caseId,
                        "BANKRUPTCY_DISTRIBUTION_OUT",
                        "BANKRUPTCY_DISTRIBUTION_IN"
                     )) {
                     paid += payment;
                     paidTotal += payment;
                     paidClaims++;
                     claim.fields.put("paid", Long.toString(paid));
                     claim.fields.put("paidAccount", creditorAccount);
                     claim.status = paid >= amount ? "PAID" : "PARTIAL_PAID";
                     claim.updatedAt = ViceCoreState.now();
                  }
               }
            }
         }
      }

      bankruptcy.status = "LIQUIDATION";
      bankruptcy.fields.put("liquidationAccount", sourceAccount);
      bankruptcy.fields.put("lastDistributionPaid", Long.toString(paidTotal));
      bankruptcy.updatedAt = ViceCoreState.now();
      ViceExpansion072State.INSTANCE.save();
      audit(
         "company.bankruptcy.liquidate",
         caseId,
         bankruptcy.ownerRef,
         "distributed " + MoneyState.formatAmount(paidTotal, source.currency) + " to " + paidClaims + " claim(s)"
      );
      msg(
         (CommandSourceStack)c.getSource(),
         "§aLiquidation distribution complete: §f" + MoneyState.formatAmount(paidTotal, source.currency) + " §7paid across §f" + paidClaims + " §7claim(s)."
      );
      return paidClaims > 0 ? 1 : 0;
   }

   private static List<ViceExpansion072State.Record> sortedBankruptcyClaims(String caseId) {
      return ViceExpansion072State.INSTANCE
         .bankruptcyClaims
         .values()
         .stream()
         .filter(r -> r != null && caseId.equals(r.fields.get("caseId")))
         .sorted(Comparator.comparingInt(r -> claimPriorityRank(r.fields.get("priority"))))
         .toList();
   }

   private static String normalizeClaimPriority(String priority) {
      String p = priority == null ? "" : priority.toUpperCase(Locale.ROOT).replace('-', '_');

      return switch (p) {
         case "COURT", "COURT_PENALTY", "JUSTICE", "JUSTICE_ORDER" -> "COURT_PENALTY";
         case "TAX", "TAX_DEBT" -> "TAX_DEBT";
         case "SECURED", "SECURED_BANK_LOAN", "MORTGAGE" -> "SECURED_BANK_LOAN";
         case "WAGES", "PAYROLL" -> "WAGES";
         case "SHAREHOLDER", "OWNER" -> "SHAREHOLDER_CLAIM";
         default -> "UNSECURED_DEBT";
      };
   }

   private static int claimPriorityRank(String priority) {
      return switch (normalizeClaimPriority(priority)) {
         case "COURT_PENALTY" -> 1;
         case "TAX_DEBT" -> 2;
         case "SECURED_BANK_LOAN" -> 3;
         case "WAGES" -> 4;
         case "UNSECURED_DEBT" -> 5;
         case "SHAREHOLDER_CLAIM" -> 6;
         default -> 9;
      };
   }

   private static String firstAccountForOwner(String ownerRef, String currency) {
      String normalized = ownerRef == null ? "" : ViceOwnerRefService.normalize(ownerRef);

      for (String id : MoneyState.INSTANCE.accounts.keySet()) {
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(id);
         if (a != null && (currency == null || currency.isBlank() || currency.equalsIgnoreCase(a.currency))) {
            String owner = MoneyState.INSTANCE.accountOwnerRef(id);
            if (normalized.equalsIgnoreCase(owner)) {
               return id;
            }
         }
      }

      return null;
   }

   private static int stockVoteCast(CommandContext<CommandSourceStack> c) {
      String id = str(c, "voteId");
      ViceExpansion072State.Record vote = ViceExpansion072State.INSTANCE.stockVotes.get(id);
      if (vote == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown vote.");
         return 0;
      }

      if (!"ACTIVE".equalsIgnoreCase(vote.status)) {
         msg((CommandSourceStack)c.getSource(), "§cVote is not active.");
         return 0;
      }

      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(vote.fields.getOrDefault("ticker", vote.targetRef));
      if (sec == null) {
         msg((CommandSourceStack)c.getSource(), "§cVote ticker no longer exists.");
         return 0;
      }

      String owner = ownerRefForSource((CommandSourceStack)c.getSource());
      long shares = stockHolding(owner, sec);
      if (shares <= 0L) {
         msg((CommandSourceStack)c.getSource(), "§cYou do not hold voting shares for " + sec.ticker + ".");
         return 0;
      }

      String choice = str(c, "choice").toLowerCase(Locale.ROOT);
      if (!choice.equals("yes") && !choice.equals("no") && !choice.equals("abstain")) {
         msg((CommandSourceStack)c.getSource(), "§cChoice must be yes, no, or abstain.");
         return 0;
      }

      String old = vote.fields.get("ballot:" + owner);
      if (old != null && !old.isBlank()) {
         String[] parts = old.split(":", 2);
         if (parts.length == 2) {
            vote.fields.put(parts[0] + "Shares", Long.toString(Math.max(0L, parseLong(vote.fields.get(parts[0] + "Shares"), 0L) - parseLong(parts[1], 0L))));
         }
      }

      vote.fields.put("ballot:" + owner, choice + ":" + shares);
      vote.fields.put(choice + "Shares", Long.toString(parseLong(vote.fields.get(choice + "Shares"), 0L) + shares));
      vote.updatedAt = ViceCoreState.now();
      ViceExpansion072State.INSTANCE.save();
      audit("stock.vote.cast", id, owner, choice + " " + shares + " shares");
      msg((CommandSourceStack)c.getSource(), "§aVote cast: §f" + choice + " §7weighted by §f" + shares + " §7shares.");
      return 1;
   }

   private static int stockVoteStatus(CommandSourceStack s, String id, boolean close) {
      ViceExpansion072State.Record vote = ViceExpansion072State.INSTANCE.stockVotes.get(id);
      if (vote == null) {
         msg(s, "§cUnknown vote.");
         return 0;
      }

      long yes = parseLong(vote.fields.get("yesShares"), 0L);
      long no = parseLong(vote.fields.get("noShares"), 0L);
      long abstain = parseLong(vote.fields.get("abstainShares"), 0L);
      if (close && "ACTIVE".equalsIgnoreCase(vote.status)) {
         vote.status = yes > no ? "APPROVED" : "REJECTED";
         vote.updatedAt = ViceCoreState.now();
         ViceExpansion072State.INSTANCE.save();
         audit("stock.vote.close", id, vote.ownerRef, vote.status);
      }

      msg(
         s,
         "§bStock vote §f"
            + id
            + "\n§7Title: §f"
            + vote.title
            + "\n§7Status: §f"
            + vote.status
            + "\n§aYes: §f"
            + yes
            + " §cNo: §f"
            + no
            + " §eAbstain: §f"
            + abstain
      );
      return 1;
   }

   private static int takeoverOffer(CommandContext<CommandSourceStack> c) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(str(c, "ticker"));
      if (sec == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown ticker.");
         return 0;
      } else {
         String buyer = ViceOwnerRefService.normalize(str(c, "buyerOwnerRef"));
         long price = Math.max(1L, Math.round(DoubleArgumentType.getDouble(c, "pricePerShare") * 100.0));
         String currency = str(c, "currency").toUpperCase(Locale.ROOT);
         double min = DoubleArgumentType.getDouble(c, "minimumPercent");
         ViceExpansion072State.Record offer = ViceExpansion072State.INSTANCE
            .create(ViceExpansion072State.INSTANCE.stakeOffers, "takeover", "HOSTILE_TAKEOVER", actor((CommandSourceStack)c.getSource()));
         offer.ownerRef = buyer;
         offer.targetRef = sec.ticker;
         offer.title = "Takeover offer for " + sec.ticker;
         offer.description = MoneyState.formatAmount(price, currency) + " per share, minimum " + min + "%";
         offer.fields.put("ticker", sec.ticker);
         offer.fields.put("securityId", sec.id);
         offer.fields.put("buyerOwnerRef", buyer);
         offer.fields.put("pricePerShare", Long.toString(price));
         offer.fields.put("currency", currency);
         offer.fields.put("minimumPercent", Double.toString(min));
         offer.fields.put("acceptedShares", "0");
         ViceExpansion072State.INSTANCE.save();
         audit("stock.takeover.offer", offer.id, buyer, offer.description);
         msg((CommandSourceStack)c.getSource(), "§aTakeover offer opened: §f" + offer.id + " §7for §f" + sec.displayName);
         return 1;
      }
   }

   private static int takeoverAccept(CommandContext<CommandSourceStack> c) {
      ViceExpansion072State.Record offer = ViceExpansion072State.INSTANCE.stakeOffers.get(str(c, "offerId"));
      if (offer == null || !offer.type.toUpperCase(Locale.ROOT).contains("TAKEOVER")) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown takeover offer.");
         return 0;
      }

      if (!"ACTIVE".equalsIgnoreCase(offer.status)) {
         msg((CommandSourceStack)c.getSource(), "§cTakeover offer is not active.");
         return 0;
      }

      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(offer.fields.getOrDefault("ticker", offer.targetRef));
      if (sec == null) {
         msg((CommandSourceStack)c.getSource(), "§cOffer ticker no longer exists.");
         return 0;
      }

      String seller = ownerRefForSource((CommandSourceStack)c.getSource());
      String buyer = offer.fields.get("buyerOwnerRef");
      long shares = LongArgumentType.getLong(c, "shares");
      if (stockHolding(seller, sec) < shares) {
         msg((CommandSourceStack)c.getSource(), "§cYou do not hold enough shares to accept.");
         return 0;
      }

      moveStockHolding(seller, buyer, sec, shares, parseLong(offer.fields.get("pricePerShare"), Math.max(1L, sec.lastPriceMinor)));
      long accepted = parseLong(offer.fields.get("acceptedShares"), 0L) + shares;
      offer.fields.put("acceptedShares", Long.toString(accepted));
      double pct = accepted * 100.0 / Math.max(1L, sec.issuedShares);
      double min = parseDouble(offer.fields.get("minimumPercent"), 50.0);
      if (pct >= min) {
         offer.status = "SUCCESSFUL";
      }

      offer.updatedAt = ViceCoreState.now();
      StockState.INSTANCE
         .event(sec.ticker, "TAKEOVER_ACCEPT", ViceDisplayApi.label("owner", seller) + " accepted " + shares + " shares into offer " + offer.id + ".");
      StockState.INSTANCE.save();
      ViceExpansion072State.INSTANCE.save();
      audit("stock.takeover.accept", offer.id, seller, shares + " shares");
      msg(
         (CommandSourceStack)c.getSource(),
         "§aTakeover acceptance recorded: §f" + shares + " §7shares. Accepted total: §f" + accepted + " §8(" + String.format(Locale.ROOT, "%.2f", pct) + "%)"
      );
      return 1;
   }

   private static int takeoverStatus(CommandSourceStack s, String id) {
      ViceExpansion072State.Record offer = ViceExpansion072State.INSTANCE.stakeOffers.get(id);
      if (offer == null) {
         msg(s, "§cUnknown takeover offer.");
         return 0;
      } else {
         StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(offer.fields.getOrDefault("ticker", offer.targetRef));
         long accepted = parseLong(offer.fields.get("acceptedShares"), 0L);
         double pct = accepted * 100.0 / Math.max(1L, sec == null ? 1L : sec.issuedShares);
         msg(
            s,
            "§bTakeover §f"
               + id
               + "\n§7Status: §f"
               + offer.status
               + "\n§7Buyer: §f"
               + ViceDisplayApi.label("owner", offer.fields.get("buyerOwnerRef"))
               + "\n§7Accepted: §f"
               + accepted
               + " shares §8("
               + String.format(Locale.ROOT, "%.2f", pct)
               + "%)"
         );
         return 1;
      }
   }

   private static LiteralArgumentBuilder<CommandSourceStack> group(
      String name, Map<String, ViceExpansion072State.Record> map, String prefix, String type, String... commands
   ) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(name);

      for (String command : commands) {
         root.then(record(command, map, prefix + "-" + command, type + "_" + command.toUpperCase(Locale.ROOT).replace('-', '_'), name + "." + command));
      }

      return root;
   }

   private static LiteralArgumentBuilder<CommandSourceStack> record(
      String name, Map<String, ViceExpansion072State.Record> map, String prefix, String type, String audit
   ) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal(name)
            .executes(c -> list((CommandSourceStack)c.getSource(), map, pretty(type))))
         .then(
            Commands.argument("details", StringArgumentType.greedyString())
               .executes(c -> create((CommandSourceStack)c.getSource(), map, prefix, type, audit, str(c, "details")))
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> adminRecord(
      String name, Map<String, ViceExpansion072State.Record> map, String prefix, String type, String audit
   ) {
      return (LiteralArgumentBuilder<CommandSourceStack>)record(name, map, prefix, type, audit).requires(ViceExpansion072Commands::admin);
   }

   private static int create(CommandSourceStack s, Map<String, ViceExpansion072State.Record> map, String prefix, String type, String audit, String details) {
      ViceExpansion072State.Record r = ViceExpansion072State.INSTANCE.create(map, prefix, type, actor(s));
      r.title = type;
      r.description = details == null ? "" : details;
      r.ownerRef = inferOwner(details);
      r.targetRef = "";
      r.fields.put("details", r.description);
      audit(audit, r.id, r.ownerRef, r.description);
      ViceExpansion072State.INSTANCE.save();
      msg(s, "§aRecorded " + pretty(type) + ": §f" + r.id + (r.ownerRef.isBlank() ? "" : " §7for " + ViceDisplayApi.label("owner", r.ownerRef)));
      return 1;
   }

   private static ViceExpansion072State.OfficialDocument legalDoc(
      String type, String issuer, String jurisdiction, String subject, String summary, String actor, Map<String, String> refs
   ) {
      return ViceExpansion072State.INSTANCE.createDocument(type, issuer, jurisdiction, subject, summary, actor, refs);
   }

   private static int documentsInbox(CommandSourceStack s) {
      String owner = ownerRefForSource(s);
      StringBuilder out = new StringBuilder("§bOfficial documents");
      int shown = 0;

      for (ViceExpansion072State.OfficialDocument d : ViceExpansion072State.INSTANCE.officialDocuments.values()) {
         if (d != null && (admin(s) || d.subjectOwnerRef == null || d.subjectOwnerRef.isBlank() || d.subjectOwnerRef.equalsIgnoreCase(owner))) {
            out.append("\n§8- §f")
               .append(d.documentId)
               .append(" §7")
               .append(d.type)
               .append(" §8")
               .append(d.status)
               .append(" §7")
               .append(d.summary == null ? "" : d.summary);
            if (++shown >= 12) {
               break;
            }
         }
      }

      if (shown == 0) {
         out.append("\n§7No official documents visible to you.");
      }

      msg(s, out.toString());
      return 1;
   }

   private static int documentView(CommandSourceStack s, String id) {
      ViceExpansion072State.OfficialDocument d = ViceExpansion072State.INSTANCE.officialDocuments.get(id);
      if (d == null) {
         msg(s, "§cUnknown official document.");
         return 0;
      } else {
         String owner = ownerRefForSource(s);
         if (!admin(s) && d.subjectOwnerRef != null && !d.subjectOwnerRef.isBlank() && !d.subjectOwnerRef.equalsIgnoreCase(owner)) {
            msg(
               s,
               "§cDenied: this official document belongs to §f"
                  + ViceDisplayApi.label("owner", d.subjectOwnerRef)
                  + "§c. Required: subject owner or server/legal authority override."
            );
            return 0;
         } else {
            msg(
               s,
               "§bOfficial document §f"
                  + d.documentId
                  + "\n§7Type: §f"
                  + d.type
                  + "\n§7Status: §f"
                  + d.status
                  + "\n§7Subject: §f"
                  + ViceDisplayApi.label("owner", d.subjectOwnerRef == null ? "" : d.subjectOwnerRef)
                  + "\n§7Jurisdiction: §f"
                  + (d.jurisdictionId != null && !d.jurisdictionId.isBlank() ? ViceDisplayApi.label("jurisdiction", d.jurisdictionId) : "-")
                  + "\n§7Created: §f"
                  + d.createdAt
                  + "\n§7Summary: §f"
                  + (d.summary == null ? "" : d.summary)
                  + (d.relatedEntityRefs != null && !d.relatedEntityRefs.isEmpty() ? "\n§7Refs: §f" + d.relatedEntityRefs : "")
            );
            return 1;
         }
      }
   }

   private static int documentStatus(CommandSourceStack s, String id, String status) {
      ViceExpansion072State.OfficialDocument d = ViceExpansion072State.INSTANCE.officialDocuments.get(id);
      if (d == null) {
         msg(s, "§cUnknown official document.");
         return 0;
      } else {
         String owner = ownerRefForSource(s);
         if (!admin(s) && d.subjectOwnerRef != null && !d.subjectOwnerRef.isBlank() && !d.subjectOwnerRef.equalsIgnoreCase(owner)) {
            msg(s, "§cDenied: only the document subject or legal/server authority can update this document.");
            return 0;
         } else {
            d.status = status;
            d.updatedAt = ViceCoreState.now();
            ViceExpansion072State.INSTANCE.save();
            msg(s, "§aDocument §f" + id + " §aupdated to §f" + status);
            return 1;
         }
      }
   }

   private static int documentAppeal(CommandSourceStack s, String id, String reason) {
      ViceExpansion072State.OfficialDocument d = ViceExpansion072State.INSTANCE.officialDocuments.get(id);
      if (d == null) {
         msg(s, "§cUnknown official document.");
         return 0;
      } else if (!d.appealable) {
         msg(s, "§cThis document is not marked appealable. Ask the issuing authority for review.");
         return 0;
      } else {
         ViceExpansion072State.Record appeal = ViceExpansion072State.INSTANCE
            .create(ViceExpansion072State.INSTANCE.taxCases, "doc-appeal", "DOCUMENT_APPEAL", actor(s));
         appeal.ownerRef = ownerRefForSource(s);
         appeal.targetRef = id;
         appeal.title = "Appeal for " + d.type;
         appeal.description = reason;
         appeal.fields.put("documentId", id);
         appeal.fields.put("reason", reason);
         d.status = "APPEALED";
         d.updatedAt = ViceCoreState.now();
         ViceExpansion072State.INSTANCE.save();
         audit("document.appeal", appeal.id, appeal.ownerRef, id + " " + reason);
         msg(s, "§aAppeal filed for document §f" + id + "§a. Appeal ID: §f" + appeal.id);
         return 1;
      }
   }

   private static int taxNoticeAppeal(CommandContext<CommandSourceStack> c) {
      String noticeId = str(c, "noticeId");
      String reason = str(c, "reason");
      String owner = ownerRefForSource((CommandSourceStack)c.getSource());
      ViceExpansion072State.TaxCase r = ViceExpansion072State.INSTANCE
         .createTyped(
            ViceExpansion072State.INSTANCE.taxCases, "tax-appeal", "TAX_NOTICE_APPEAL", actor((CommandSourceStack)c.getSource()), new ViceExpansion072State.TaxCase()
         );
      r.ownerRef = owner;
      r.targetRef = noticeId;
      r.noticeId = noticeId;
      r.taxpayerOwnerRef = owner;
      r.appealReason = reason;
      r.title = "Tax notice appeal";
      r.description = reason;
      r.fields.put("noticeId", noticeId);
      r.fields.put("reason", reason);
      ViceExpansion072State.OfficialDocument doc = legalDoc(
         "TAX_APPEAL_FILING",
         "",
         "",
         owner,
         "Appeal of tax/customs notice " + noticeId + ": " + reason,
         actor((CommandSourceStack)c.getSource()),
         Map.of("noticeId", noticeId, "appealId", r.id)
      );
      r.fields.put("documentRef", doc.documentId);
      ViceExpansion072State.INSTANCE.save();
      audit("tax.notice.appeal", r.id, owner, noticeId + " " + reason);
      msg((CommandSourceStack)c.getSource(), "§aTax notice appeal filed. Appeal ID: §f" + r.id + " §7Document: §f" + doc.documentId);
      return 1;
   }

   private static int setupWizard(CommandSourceStack s, boolean continuing) {
      String actor = actor(s);
      ViceExpansion072State.Record wizard = ViceExpansion072State.INSTANCE.setupWizards.computeIfAbsent(actor, id -> {
         ViceExpansion072State.Record r = new ViceExpansion072State.Record();
         r.id = "wizard-" + actor;
         r.type = "SETUP_WIZARD";
         r.status = "ACTIVE";
         r.actor = actor;
         r.createdAt = r.updatedAt = ViceCoreState.now();
         r.description = "0.7.2 guided world setup";
         r.fields.put("step", "jurisdiction");
         return r;
      });
      wizard.updatedAt = ViceCoreState.now();
      ViceExpansion072State.INSTANCE.save();
      MutableComponent out = Component.literal((continuing ? "§bVICE setup wizard continued" : "§bVICE setup wizard started") + "\n")
         .append(
            Component.literal(
               "§7Use these steps in order. Existing objects can be reused; the buttons suggest safe commands instead of forcing duplicate setup.\n"
            )
         );
      out.append(step("1. Create jurisdiction", "/vice core jurisdiction create HR STATE Croatia", "Creates the country/state jurisdiction."));
      out.append(step("2. Create currency", "/vice core currency create HRK Croatian Kuna", "Creates the starting currency."));
      out.append(step("3. Create central bank", "/vice core institution create central_bank BANK Central Bank", "Creates a bank-capable institution."));
      out.append(
         step("4. Create tax authority", "/tax authority create HR national_tax National Tax Authority", "Creates a tax authority for the jurisdiction.")
      );
      out.append(step("5. Create identity authority", "/authority create HR IDENTITY Identity Authority", "Creates an identity authority."));
      out.append(step("6. Create mobile operator", "/mobile operator create HR Telecom HR", "Creates a mobile operator backed by Core."));
      out.append(step("7. Create stock exchange", "/stock exchange create HRX HRK", "Creates the first stock exchange."));
      out.append(step("8. Create company", "/vice company create HR \"Example Company\"", "Creates a playable company."));
      out.append(step("9. Register territory/property", "/vice territory draft start PROPERTY", "Begins territory/property setup."));
      s.sendSuccess(() -> out, false);
      audit("setup.wizard", wizard.id, actor, continuing ? "continue" : "start");
      return 1;
   }

   private static MutableComponent step(String label, String command, String hover) {
      return Component.literal("§8- ")
         .append(Component.literal(label + " ").withStyle(ChatFormatting.WHITE))
         .append(
            Component.literal("[suggest]")
               .withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.UNDERLINE})
               .withStyle(
                  style -> style.withClickEvent(new SuggestCommand(command)).withHoverEvent(new ShowText(Component.literal(hover + "\n" + command)))
               )
         )
         .append(Component.literal("\n"));
   }

   private static int put(CommandSourceStack s, Map<String, ViceExpansion072State.Record> map, String id, String key, String value, String audit) {
      ViceExpansion072State.Record r = map.get(id);
      if (r == null) {
         return create(s, map, key, "UPDATE_" + key.toUpperCase(Locale.ROOT), audit, value);
      }

      r.put(key, value);
      audit(audit, id, key, value);
      ViceExpansion072State.INSTANCE.save();
      msg(s, "§aUpdated §f" + id + "§a: §7" + key + " = §f" + value);
      return 1;
   }

   private static int list(CommandSourceStack s, Map<String, ViceExpansion072State.Record> map, String title) {
      if (map.isEmpty()) {
         msg(s, "§eNo " + title.toLowerCase(Locale.ROOT) + " records.");
         return 0;
      } else {
         StringBuilder out = new StringBuilder("§b").append(title).append("\n");
         map.values()
            .stream()
            .limit(40L)
            .forEach(
               r -> out.append("§8- §f")
                  .append(r.id)
                  .append(" §7")
                  .append(r.type)
                  .append(" §e")
                  .append(r.status)
                  .append(" §8")
                  .append(r.description == null ? "" : r.description)
                  .append("\n")
            );
         msg(s, out.toString());
         return 1;
      }
   }

   private static int credit(CommandSourceStack s, String ownerRef, boolean report) {
      String canonical = ViceOwnerRefService.normalize(ownerRef);
      ViceExpansion072State.Record r = ViceExpansion072State.INSTANCE.creditProfiles.computeIfAbsent(canonical, k -> {
         ViceExpansion072State.Record nr = new ViceExpansion072State.Record();
         nr.id = canonical;
         nr.type = "CREDIT_PROFILE";
         nr.ownerRef = canonical;
         nr.status = "ACTIVE";
         nr.createdAt = nr.updatedAt = ViceCoreState.now();
         nr.fields.put("score", "650");
         return nr;
      });
      msg(
         s,
         report
            ? "§bCredit report for §f"
               + ViceDisplayApi.label("owner", canonical)
               + "\n§7Score: §f"
               + r.fields.getOrDefault("score", "650")
               + "\n§7Factors: debts, bankruptcy, paid loans, defaults, court fines, tax debt."
            : "§bCredit score: §f" + r.fields.getOrDefault("score", "650")
      );
      ViceExpansion072State.INSTANCE.save();
      return 1;
   }

   private static String inferOwner(String details) {
      if (details == null) {
         return "";
      }

      for (String token : details.split("\\s+")) {
         if (token.contains(":")) {
            try {
               return ViceOwnerRefService.normalize(token);
            } catch (Exception ignored) {
               return token;
            }
         }
      }

      return "";
   }

   private static void audit(String action, String target, String owner, String detail) {
      ViceCoreState.INSTANCE
         .log("system", "vice-core", action, "0.7.2-record", target, null, detail == null ? "" : detail, Map.of("owner", owner == null ? "" : owner));
      if (owner != null && !owner.isBlank()) {
         ViceNotificationService.notify(action, owner, "VICE update: " + action, detail != null && !detail.isBlank() ? detail : target, "vice-core");
      }
   }

   private static String actor(CommandSourceStack s) {
      try {
         return s.getPlayerOrException().getStringUUID();
      } catch (Exception ignored) {
         return "system";
      }
   }

   private static UUID actorUuid(CommandSourceStack s) {
      try {
         return s.getPlayerOrException().getUUID();
      } catch (Exception ignored) {
         return null;
      }
   }

   private static boolean admin(CommandSourceStack s) {
      return ViceGameplayAuthorityService.canRun(
         s,
         "vice_gameplay_admin",
         "property_registry",
         "tax_authority",
         "document_authority",
         "police_authority",
         "court_authority",
         "prosecutor_authority",
         "stock_exchange",
         "stock_exchange_officer",
         "mobile_operator",
         "business_registry",
         "bank_officer",
         "justice_officer"
      );
   }

   private static String str(CommandContext<CommandSourceStack> c, String name) {
      return StringArgumentType.getString(c, name);
   }

   private static long parseLong(String value, long fallback) {
      try {
         return Long.parseLong(value == null ? "" : value);
      } catch (Exception ignored) {
         return fallback;
      }
   }

   private static double parseDouble(String value, double fallback) {
      try {
         return Double.parseDouble(value == null ? "" : value);
      } catch (Exception ignored) {
         return fallback;
      }
   }

   private static String ownerRefForSource(CommandSourceStack s) {
      UUID uuid = actorUuid(s);
      return uuid == null ? "system:command" : "player:" + uuid;
   }

   private static long stockHolding(String ownerRef, StockState.ListedSecurity sec) {
      if (ownerRef != null && sec != null) {
         StockState.Portfolio pf = StockState.INSTANCE.portfolioFor(ownerRef);
         StockState.Holding h = pf.holdings.get(sec.id);
         return h == null ? 0L : h.quantity;
      } else {
         return 0L;
      }
   }

   private static void moveStockHolding(String from, String to, StockState.ListedSecurity sec, long shares, long priceMinor) {
      if (shares > 0L && sec != null) {
         addStockHolding(from, sec, -shares, priceMinor);
         addStockHolding(to, sec, shares, priceMinor);
         refreshStockControl(sec);
      }
   }

   private static void addStockHolding(String ownerRef, StockState.ListedSecurity sec, long shares, long priceMinor) {
      StockState.Portfolio pf = StockState.INSTANCE.portfolioFor(ownerRef);
      StockState.Holding h = pf.holdings.computeIfAbsent(sec.id, id -> {
         StockState.Holding created = new StockState.Holding();
         created.securityId = sec.id;
         created.ticker = sec.ticker;
         return created;
      });
      long old = h.quantity;
      h.quantity += shares;
      if (shares > 0L) {
         h.averageCostMinor = old <= 0L ? priceMinor : (h.averageCostMinor * old + priceMinor * shares) / Math.max(1L, old + shares);
      }

      if (h.quantity <= 0L) {
         pf.holdings.remove(sec.id);
      }

      pf.history.add(ViceCoreState.now() + " GOVERNANCE_TRANSFER " + shares + " " + sec.ticker);
   }

   private static void refreshStockControl(StockState.ListedSecurity sec) {
      if (sec != null && sec.issuedShares > 0L) {
         String bestOwner = "";
         long bestShares = 0L;

         for (StockState.Portfolio pf : StockState.INSTANCE.portfolios.values()) {
            if (pf != null) {
               StockState.Holding h = pf.holdings.get(sec.id);
               if (h != null && h.quantity > bestShares) {
                  bestShares = h.quantity;
                  bestOwner = pf.ownerRef;
               }
            }
         }

         double pct = bestShares * 100.0 / Math.max(1L, sec.issuedShares);
         sec.metadata.put("controllingOwnerRef", pct > 50.0 ? bestOwner : "");
         sec.metadata.put("controllingOwnerPercent", String.format(Locale.ROOT, "%.4f", pct));
      }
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

   private static CompletableFuture<Suggestions> suggestMortgages(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceExpansion072State.INSTANCE.mortgages.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestLiens(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceExpansion072State.INSTANCE.liens.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestLeases(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      PropertyState.INSTANCE.leases.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestEvictions(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceExpansion072State.INSTANCE.evictions.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestCapTableOwners(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      String companyArg = "";

      try {
         companyArg = str(ctx, "company");
      } catch (Exception var7) {
      }

      if (companyArg.isBlank()) {
         try {
            companyArg = str(ctx, "targetCompany");
         } catch (Exception var6) {
         }
      }

      ViceCoreState.Institution company = companyArg.isBlank() ? null : ViceCoreState.INSTANCE.findCompany(companyArg);
      if (company != null) {
         ViceExpansion072State.Record cap = ViceExpansion072State.INSTANCE.capTables.get(company.id);
         if (cap == null) {
            String founder = company.founderOwnerUuid != null && !company.founderOwnerUuid.isBlank()
               ? "player:" + company.founderOwnerUuid
               : "system:" + company.id;
            b.suggest(founder);
         } else {
            cap.fields
               .keySet()
               .stream()
               .filter(k -> k.startsWith("owner:"))
               .map(k -> k.substring("owner:".length()))
               .filter(ref -> parseDouble(cap.fields.get("owner:" + ref), 0.0) > 0.0)
               .forEach(b::suggest);
         }
      }

      ViceCoreState.INSTANCE
         .institutions
         .values()
         .stream()
         .filter(
            i -> i != null && (i.type == ViceCoreState.InstitutionType.COMPANY || i.capabilities != null && i.capabilities.contains("can_receive_payments"))
         )
         .map(i -> "company:" + i.id)
         .forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestDocuments(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      String owner = ownerRefForSource((CommandSourceStack)ctx.getSource());
      ViceExpansion072State.INSTANCE
         .officialDocuments
         .forEach(
            (id, doc) -> {
               if (doc != null) {
                  if (admin((CommandSourceStack)ctx.getSource())
                     || doc.subjectOwnerRef == null
                     || doc.subjectOwnerRef.isBlank()
                     || doc.subjectOwnerRef.equalsIgnoreCase(owner)) {
                     b.suggest(id);
                  }
               }
            }
         );
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestRulings(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceExpansion072State.INSTANCE.rulings.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestOutages(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceExpansion072State.INSTANCE.mobileOutages.forEach((id, record) -> {
         if (record != null && !"RESOLVED".equalsIgnoreCase(record.status)) {
            b.suggest(id);
         }
      });
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestStockVotes(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceExpansion072State.INSTANCE.stockVotes.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestVoteChoices(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      b.suggest("yes");
      b.suggest("no");
      b.suggest("abstain");
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestTakeovers(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceExpansion072State.INSTANCE.stakeOffers.forEach((id, record) -> {
         if (record != null && record.type != null && record.type.toUpperCase(Locale.ROOT).contains("TAKEOVER")) {
            b.suggest(id);
         }
      });
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestBankruptcyCases(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceExpansion072State.INSTANCE.bankruptcyCases.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestBankruptcyClaims(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      ViceExpansion072State.INSTANCE.bankruptcyClaims.keySet().forEach(b::suggest);
      return b.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestClaimPriorities(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder b) {
      b.suggest("COURT_PENALTY");
      b.suggest("TAX_DEBT");
      b.suggest("SECURED_BANK_LOAN");
      b.suggest("WAGES");
      b.suggest("UNSECURED_DEBT");
      b.suggest("SHAREHOLDER_CLAIM");
      return b.buildFuture();
   }

   private static void msg(CommandSourceStack s, String text) {
      s.sendSuccess(() -> Component.literal(text), false);
   }

   private static String pretty(String type) {
      return type.toLowerCase(Locale.ROOT).replace('_', ' ');
   }
}
