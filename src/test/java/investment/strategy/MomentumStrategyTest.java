package investment.strategy;

import investment.config.GameConfig;
import investment.market.*;
import investment.trading.*;
import java.math.BigInteger;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MomentumStrategyTest {
    private final FeePolicy fees = new FeePolicy();
    private final TradingStrategy strategy = new MomentumStrategy(fees);

    private QuoteSnapshot quote(String code, long previous, long current) {
        return new QuoteSnapshot(code, current, OptionalLong.of(previous), AssetType.COMMON_STOCK, RiskLevel.NORMAL);
    }

    private MarketSnapshot market(QuoteSnapshot... quotes) {
        var map = new HashMap<String, QuoteSnapshot>();
        for (var quote : quotes) map.put(quote.code(), quote);
        return new MarketSnapshot(1, map);
    }

    private AccountState state(long cash, MarketSnapshot market, Map<String, Long> quantities) {
        var holdings = new ArrayList<HoldingState>();
        long value = 0;
        for (var entry : quantities.entrySet()) {
            if (entry.getValue() <= 0) continue;
            long price = market.quotes().get(entry.getKey()).currentPrice();
            long gross = Math.multiplyExact(price, entry.getValue());
            holdings.add(new HoldingState(entry.getKey(), entry.getValue(), price, price, gross, 0, gross));
            value = Math.addExact(value, gross);
        }
        return new AccountState(cash, holdings, value, Math.addExact(cash, value));
    }

    @Test void firstTurnWithoutPreviousPriceHolds() {
        var market = Market.standard(GameConfig.defaults()).snapshot();
        assertEquals(TradeDecision.hold(), strategy.decide(market, state(100_000, market, Map.of())));
    }

    @Test void onePercentRiseIsIncludedButBelowThresholdHolds() {
        var exact = market(quote("AAA", 10_000, 10_100));
        var below = market(quote("AAA", 10_000, 10_099));
        assertEquals(TradeDecision.buy("AAA", 1), strategy.decide(exact, state(100_000, exact, Map.of())));
        assertEquals(TradeDecision.hold(), strategy.decide(below, state(100_000, below, Map.of())));
    }

    @Test void onePercentFallIsIncludedButAboveThresholdDoesNotSell() {
        var exact = market(quote("AAA", 10_000, 9_900));
        var above = market(quote("AAA", 10_000, 9_901));
        assertEquals(TradeDecision.sell("AAA", 3), strategy.decide(exact, state(100_000, exact, Map.of("AAA", 5L))));
        assertEquals(TradeDecision.hold(), strategy.decide(above, state(100_000, above, Map.of("AAA", 5L))));
    }

    @Test void sellTakesPriorityOverBuySignal() {
        var market = market(quote("BAD", 10_000, 9_900), quote("GOOD", 10_000, 11_000));
        assertEquals(TradeDecision.sell("BAD", 2), strategy.decide(market, state(100_000, market, Map.of("BAD", 3L))));
    }

    @Test void multipleSellCandidatesUseCodeOrder() {
        var market = market(quote("ZZZ", 100, 90), quote("AAA", 100, 99));
        assertEquals(TradeDecision.sell("AAA", 1), strategy.decide(market,
                state(10_000, market, Map.of("ZZZ", 2L, "AAA", 2L))));
    }

    @Test void halfSaleRoundsUpSafelyAtLongBoundary() {
        var market = market(quote("AAA", 2, 1));
        for (long quantity : new long[]{1, 3, 4, 5, Long.MAX_VALUE}) {
            var decision = strategy.decide(market, state(0, market, Map.of("AAA", quantity)));
            assertEquals(TradeDecision.sell("AAA", quantity / 2 + quantity % 2), decision);
            assertTrue(decision.quantity() <= quantity);
        }
    }

    @Test void highestPercentageRiseWinsRatherThanAbsolutePriceChange() {
        var market = market(quote("AAA", 10_000, 10_100), quote("ZZZ", 100, 102));
        assertEquals("ZZZ", strategy.decide(market, state(100_000, market, Map.of())).code().orElseThrow());
    }

    @Test void equalRationalReturnsUseCodeOrder() {
        var market = market(quote("ZZZ", 100, 102), quote("AAA", 50, 51));
        assertEquals("AAA", strategy.decide(market, state(100_000, market, Map.of())).code().orElseThrow());
    }

    @Test void buyBudgetIncludesFeeWithinTwentyPercent() {
        var market = market(quote("AAA", 990, 1_000));
        var account = new Account(100_000);
        var before = account.snapshot(market.asPriceSource());
        var decision = strategy.decide(market, before);
        assertEquals(TradeDecision.buy("AAA", 19), decision);
        assertTrue(new TradeService(market.asPriceSource(), fees).execute(account, decision.toOrder().orElseThrow()).isFilled());
        assertTrue(before.cash() - account.getCash() <= before.cash() / 5);
    }

    @Test void injectedFeeChangesAffordableQuantity() {
        var market = market(quote("AAA", 9_900, 10_000));
        var account = state(100_100, market, Map.of());
        assertEquals(TradeDecision.buy("AAA", 2), strategy.decide(market, account));
        assertEquals(TradeDecision.buy("AAA", 1), new MomentumStrategy(new FeePolicy(20)).decide(market, account));
    }

    @Test void concentrationLimitIncludesFeeReductionInTotalAssets() {
        var market = market(quote("AAA", 99, 100));
        var account = state(10_000, market, Map.of("AAA", 60L));
        // 6,000 + 400 = 40% of 16,000 only when fee is zero.
        assertEquals(TradeDecision.buy("AAA", 4), new MomentumStrategy(new FeePolicy(0)).decide(market, account));
        // Fee=1 lowers total assets to 15,999, so quantity 4 exceeds 40%.
        assertEquals(TradeDecision.buy("AAA", 3), strategy.decide(market, account));
    }

    @Test void topCandidateAtConcentrationLimitHoldsWithoutSearchingAnotherSymbol() {
        var market = market(quote("AAA", 98, 100), quote("BBB", 99, 100));
        assertEquals(TradeDecision.hold(), strategy.decide(market, state(6_000, market, Map.of("AAA", 40L))));
    }

    @Test void insufficientCashAndEmptyMarketHold() {
        var market = market(quote("AAA", 99, 100));
        assertEquals(TradeDecision.hold(), strategy.decide(market, state(499, market, Map.of())));
        assertEquals(TradeDecision.hold(), strategy.decide(market, state(0, market, Map.of())));
        var empty = market();
        assertEquals(TradeDecision.hold(), strategy.decide(empty, state(100_000, empty, Map.of())));
    }

    @Test void missingSymbolsAndExcludedEtfsDoNotCreateSignals() {
        var etf = new QuoteSnapshot("ETF", 99, OptionalLong.of(100), AssetType.ETF, RiskLevel.NORMAL);
        var market = market(etf);
        var account = new AccountState(100_000,
                List.of(new HoldingState("ETF", 1, 99, 99, 99, 0),
                        new HoldingState("MISSING", 1, 100, 100, 100, 0)), 199, 100_199);
        assertEquals(TradeDecision.hold(), strategy.decide(market, account));
        var upEtf = market(new QuoteSnapshot("ETF", 102, OptionalLong.of(100), AssetType.ETF, RiskLevel.NORMAL));
        assertEquals(TradeDecision.hold(), strategy.decide(upEtf, state(100_000, upEtf, Map.of())));
    }

    @Test void longPriceBoundaryDoesNotLoseOneWonThresholdPrecision() {
        long previous = Long.MAX_VALUE / 2;
        long limit = BigInteger.valueOf(previous).multiply(BigInteger.valueOf(99))
                .divide(BigInteger.valueOf(100)).longValueExact();
        var exactSide = market(quote("AAA", previous, limit));
        var above = market(quote("AAA", previous, limit + 1));
        assertEquals(TradeDecision.sell("AAA", 1), strategy.decide(exactSide, state(0, exactSide, Map.of("AAA", 1L))));
        assertEquals(TradeDecision.hold(), strategy.decide(above, state(0, above, Map.of("AAA", 1L))));
    }

    @Test void largeBudgetConcentrationProductsDoNotOverflow() {
        var market = market(quote("AAA", 100, 101));
        var account = new Account(Long.MAX_VALUE);
        var decision = strategy.decide(market, account.snapshot(market.asPriceSource()));
        assertEquals(Action.BUY, decision.action());
        long before = account.getCash();
        assertTrue(new TradeService(market.asPriceSource(), fees).execute(account, decision.toOrder().orElseThrow()).isFilled());
        assertTrue(before - account.getCash() <= before / 5);
        assertWithinConcentration(account.snapshot(market.asPriceSource()), "AAA");
    }

    @Test void binarySearchMatchesIndependentExhaustiveQuantityChecks() {
        var random = new Random(20261202L);
        var market = market(quote("AAA", 99, 100), quote("OTHER", 100, 100));
        for (int bp : new int[]{0, 10, 20, 500, 10_000}) {
            var strategy = new MomentumStrategy(new FeePolicy(bp));
            for (int i = 0; i < 100; i++) {
                long cash = 1 + random.nextInt(20_000);
                long held = random.nextInt(150);
                long other = random.nextInt(150);
                var account = state(cash, market, Map.of("AAA", held, "OTHER", other));
                long expected = 0;
                for (long q = 1; q <= cash / 5 / 100; q++) {
                    long gross = q * 100;
                    long fee = Math.ceilDiv(gross * bp, 10_000);
                    if (gross + fee <= cash / 5 && (held * 100 + gross) * 5 <= (account.totalAssets() - fee) * 2) {
                        expected = q;
                    }
                }
                var actual = strategy.decide(market, account);
                assertEquals(expected == 0 ? TradeDecision.hold() : TradeDecision.buy("AAA", expected), actual,
                        "bp=" + bp + ", cash=" + cash + ", held=" + held);
            }
        }
    }

    @Test void bothStrategiesRunThroughOneInterfaceAndPreserveSourceSnapshots() {
        var market = market(quote("AAA", 100, 101));
        var account = new Account(100_000);
        var before = account.snapshot(market.asPriceSource());
        var history = account.getTransactions();
        var fixedHold = new Random() { @Override public int nextInt(int bound) { return 2; } };
        var strategies = List.<TradingStrategy>of(new RandomStrategy(fixedHold, fees), strategy);
        assertEquals(Action.HOLD, strategies.get(0).decide(market, before).action());
        assertEquals(Action.BUY, strategies.get(1).decide(market, before).action());
        assertEquals(strategy.decide(market, before), strategy.decide(market, before));
        assertEquals(before, account.snapshot(market.asPriceSource()));
        assertEquals(history, account.getTransactions());
        assertEquals(1, market.turn());
    }

    @Test void twoBotStrategiesExecuteValidOrdersAcrossThirtyFiveMarketUpdates() {
        var config = GameConfig.defaults();
        var fees = new FeePolicy(20);
        var market = Market.standard(config);
        var strategies = List.<TradingStrategy>of(new RandomStrategy(config.botSeedBase(), fees), new MomentumStrategy(fees));
        var accounts = List.of(new Account(config.initialCash()), new Account(config.initialCash()));
        for (int turn = 0; turn < 35; turn++) {
            var snapshot = market.snapshot();
            var prices = snapshot.asPriceSource();
            for (int i = 0; i < strategies.size(); i++) {
                var account = accounts.get(i);
                var decision = strategies.get(i).decide(snapshot, account.snapshot(prices));
                decision.toOrder().ifPresent(order -> assertTrue(new TradeService(prices, fees).execute(account, order).isFilled()));
                if (i == 1 && decision.action() == Action.BUY) {
                    assertWithinConcentration(account.snapshot(prices), decision.code().orElseThrow());
                }
                assertTrue(account.getCash() >= 0);
            }
            market.advancePrices();
        }
        assertEquals(35, market.snapshot().turn());
    }

    @Test void nullDependenciesAndSnapshotsAreRejected() {
        assertThrows(NullPointerException.class, () -> new MomentumStrategy(null));
        var market = market();
        assertThrows(NullPointerException.class, () -> strategy.decide(null, state(0, market, Map.of())));
        assertThrows(NullPointerException.class, () -> strategy.decide(market, null));
    }

    private void assertWithinConcentration(AccountState state, String code) {
        long value = state.holdings().stream().filter(h -> h.code().equals(code)).findFirst().orElseThrow().marketValue();
        assertTrue(BigInteger.valueOf(value).multiply(BigInteger.valueOf(5))
                .compareTo(BigInteger.valueOf(state.totalAssets()).multiply(BigInteger.valueOf(2))) <= 0);
    }
}
