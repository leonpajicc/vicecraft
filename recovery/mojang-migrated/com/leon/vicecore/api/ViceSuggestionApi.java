package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.beta.ViceContractState;
import com.leon.vicecore.beta.ViceInsuranceState;
import com.leon.vicecore.beta.ViceLoanV2State;
import com.leon.vicecore.ownership.ViceOwnershipTransferService;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.vicejustice.JusticeState;
import com.leon.vicemobile.data.MobileState;
import com.leon.viceproperty.PropertyState;
import com.leon.vicestock.StockState;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ViceSuggestionApi {
   private ViceSuggestionApi() {
   }

   private static CompletableFuture<Suggestions> suggest(SuggestionsBuilder b, Stream<String> s) {
      return SharedSuggestionProvider.suggest(s.filter(x -> x != null && !x.isBlank()).distinct().sorted().toList(), b);
   }

   public static CompletableFuture<Suggestions> allRefs(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(
         b,
         Stream.of(
               institutionStream(),
               jurisdictionStream(),
               companyStream(),
               bankStream(),
               accountStream(),
               stockTickerStream(),
               exchangeStream(),
               propertyStream(),
               justiceCaseStream()
            )
            .flatMap(x -> (Stream<? extends String>)x)
      );
   }

   public static CompletableFuture<Suggestions> institutions(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, institutionStream());
   }

   public static CompletableFuture<Suggestions> jurisdictions(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, jurisdictionStream());
   }

   public static CompletableFuture<Suggestions> companies(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, companyStream());
   }

   public static CompletableFuture<Suggestions> banks(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, bankStream());
   }

   public static CompletableFuture<Suggestions> accounts(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, accountStream());
   }

   public static CompletableFuture<Suggestions> currencies(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, MoneyState.INSTANCE.currencies.keySet().stream());
   }

   public static CompletableFuture<Suggestions> cards(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, MoneyState.INSTANCE.cards.keySet().stream());
   }

   public static CompletableFuture<Suggestions> receipts(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, MoneyState.INSTANCE.receipts.keySet().stream());
   }

   public static CompletableFuture<Suggestions> receiptBooks(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, MoneyState.INSTANCE.receiptBooks.keySet().stream());
   }

   public static CompletableFuture<Suggestions> mobileOperators(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, MobileState.INSTANCE.operators.keySet().stream());
   }

   public static CompletableFuture<Suggestions> mobilePlans(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, MobileState.INSTANCE.plans.keySet().stream());
   }

   public static CompletableFuture<Suggestions> sims(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, MobileState.INSTANCE.simsByNumber.keySet().stream());
   }

   public static CompletableFuture<Suggestions> territories(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, ViceCoreState.INSTANCE.territories.keySet().stream());
   }

   public static CompletableFuture<Suggestions> documents(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, ViceCoreState.INSTANCE.documents.keySet().stream());
   }

   public static CompletableFuture<Suggestions> properties(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, propertyStream());
   }

   public static CompletableFuture<Suggestions> justiceCases(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, justiceCaseStream());
   }

   public static CompletableFuture<Suggestions> facilities(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, JusticeState.INSTANCE.facilities.keySet().stream());
   }

   public static CompletableFuture<Suggestions> laws(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, JusticeState.INSTANCE.laws.keySet().stream());
   }

   public static CompletableFuture<Suggestions> stockExchanges(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, exchangeStream());
   }

   public static CompletableFuture<Suggestions> stockTickers(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, stockTickerStream());
   }

   public static CompletableFuture<Suggestions> portfolios(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, StockState.INSTANCE.portfolios.keySet().stream());
   }

   public static CompletableFuture<Suggestions> brokerAccounts(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, StockState.INSTANCE.brokerAccounts.keySet().stream());
   }

   public static CompletableFuture<Suggestions> persons(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(
         b,
         VicePersonDirectory.INSTANCE
            .persons
            .values()
            .stream()
            .flatMap(r -> Stream.of(r.displayName, r.offlineIdentityName, r.uuid, r.uuid == null ? null : "player:" + r.uuid))
      );
   }

   public static CompletableFuture<Suggestions> simPlayers(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(
         b,
         VicePersonDirectory.INSTANCE
            .persons
            .values()
            .stream()
            .filter(r -> r.type == VicePersonDirectory.PersonType.SIM_PLAYER)
            .flatMap(r -> Stream.of(r.displayName, r.offlineIdentityName, r.uuid, r.uuid == null ? null : "player:" + r.uuid))
      );
   }

   public static CompletableFuture<Suggestions> loanIntervals(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, Stream.of("hourly", "daily", "weekly", "monthly"));
   }

   public static CompletableFuture<Suggestions> pendingLoanRequests(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, ViceLoanV2State.INSTANCE.requests.values().stream().filter(r -> r != null && "pending".equalsIgnoreCase(r.status)).map(r -> r.id));
   }

   public static CompletableFuture<Suggestions> pendingLoanOffers(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, ViceLoanV2State.INSTANCE.offers.values().stream().filter(o -> o != null && "pending".equalsIgnoreCase(o.status)).map(o -> o.id));
   }

   public static CompletableFuture<Suggestions> activeLoans(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(
         b,
         ViceLoanV2State.INSTANCE
            .loans
            .values()
            .stream()
            .filter(l -> l != null && ("active".equalsIgnoreCase(l.status) || "defaulted".equalsIgnoreCase(l.status)))
            .map(l -> l.id)
      );
   }

   public static CompletableFuture<Suggestions> loanInterestRates(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, Stream.of("0", "2.5", "5", "7.5", "10", "15"));
   }

   public static CompletableFuture<Suggestions> loanTerms(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, Stream.of("1", "3", "6", "12", "24", "36", "48", "60"));
   }

   public static CompletableFuture<Suggestions> contracts(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, ViceContractState.INSTANCE.contracts.keySet().stream());
   }

   public static CompletableFuture<Suggestions> loans(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(
         b,
         Stream.concat(
            Stream.concat(ViceLoanV2State.INSTANCE.loans.keySet().stream(), ViceLoanV2State.INSTANCE.offers.keySet().stream()),
            ViceLoanV2State.INSTANCE.requests.keySet().stream()
         )
      );
   }

   public static CompletableFuture<Suggestions> insurancePolicies(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, ViceInsuranceState.INSTANCE.policies.keySet().stream());
   }

   public static CompletableFuture<Suggestions> insuranceClaims(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, ViceInsuranceState.INSTANCE.claims.keySet().stream());
   }

   public static CompletableFuture<Suggestions> itemIds(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, BuiltInRegistries.ITEM.keySet().stream().map(Object::toString));
   }

   public static CompletableFuture<Suggestions> orderIds(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, StockState.INSTANCE.orders.keySet().stream());
   }

   public static CompletableFuture<Suggestions> ownershipTypes(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      return suggest(b, ViceOwnershipTransferService.types().stream());
   }

   public static CompletableFuture<Suggestions> ownershipObjectIds(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
      String type = "";

      try {
         type = StringArgumentType.getString(c, "type");
      } catch (Exception var4) {
      }

      return suggest(b, ViceOwnershipTransferService.idsForType(type));
   }

   public static Stream<String> institutionStream() {
      return ViceCoreState.INSTANCE.institutions.keySet().stream();
   }

   public static Stream<String> jurisdictionStream() {
      return ViceCoreState.INSTANCE.jurisdictions.keySet().stream();
   }

   public static Stream<String> companyStream() {
      return MoneyState.INSTANCE.companies.values().stream().map(c -> MoneyState.INSTANCE.companyCommandId(c)).filter(x -> x != null && !x.isBlank());
   }

   public static Stream<String> bankStream() {
      return MoneyState.INSTANCE.banks.keySet().stream().map(x -> x.toUpperCase(Locale.ROOT));
   }

   public static Stream<String> accountStream() {
      return MoneyState.INSTANCE.accounts.keySet().stream();
   }

   public static Stream<String> stockTickerStream() {
      return StockState.INSTANCE.securities.values().stream().map(s -> s.ticker);
   }

   public static Stream<String> exchangeStream() {
      return StockState.INSTANCE.exchanges.keySet().stream();
   }

   public static Stream<String> propertyStream() {
      return PropertyState.INSTANCE.properties.keySet().stream();
   }

   public static Stream<String> justiceCaseStream() {
      return JusticeState.INSTANCE.cases.keySet().stream();
   }
}
