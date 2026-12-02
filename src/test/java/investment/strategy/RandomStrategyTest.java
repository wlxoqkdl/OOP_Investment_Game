package investment.strategy;

import investment.config.GameConfig;
import investment.market.AssetType;
import investment.market.Market;
import investment.market.MarketSnapshot;
import investment.market.QuoteSnapshot;
import investment.market.RiskLevel;
import investment.trading.Account;
import investment.trading.AccountState;
import investment.trading.FeePolicy;
import investment.trading.HoldingState;
import investment.trading.Order;
import investment.trading.OrderType;
import investment.trading.TradeService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RandomStrategyTest {
    private QuoteSnapshot quote(String code, long price) {
        return new QuoteSnapshot(code, price, OptionalLong.empty(), AssetType.COMMON_STOCK, RiskLevel.NORMAL);
    }

    private MarketSnapshot market() {
        return new MarketSnapshot(0, Map.of("AAA", quote("AAA", 1_000)));
    }

    private AccountState cash(long value) {
        return new Account(value).snapshot(market().asPriceSource());
    }

    private RandomStrategy choose(int action, int index, FeePolicy fees) {
        return new RandomStrategy(new FixedRandom(action, index), fees);
    }

    @Test void buyUsesAtMostTenPercentIncludingFeeAndAllowsFirstTurn() {
        var fees = new FeePolicy();
        var account = new Account(100_000);
        var before = account.snapshot(market().asPriceSource());
        TradingStrategy strategy = choose(0, 0, fees);
        var decision = strategy.decide(market(), before);
        assertEquals(TradeDecision.buy("AAA", 9), decision);
        assertTrue(new TradeService(market().asPriceSource(), fees)
                .execute(account, decision.toOrder().orElseThrow()).isFilled());
        assertTrue(before.cash() - account.getCash() <= before.cash() / 10);
    }

    @Test void budgetUsesInjectedFeeInsteadOfDefaultStaticPolicy() {
        var m = new MarketSnapshot(0, Map.of("AAA", quote("AAA", 10_000)));
        var account = new Account(100_100).snapshot(m.asPriceSource());
        assertEquals(TradeDecision.buy("AAA", 1), choose(0, 0, new FeePolicy(10)).decide(m, account));
        assertEquals(TradeDecision.hold(), choose(0, 0, new FeePolicy(20)).decide(m, account));
    }

    @Test void sellRoundsQuarterUpWithoutExceedingHoldings() {
        long[][] cases = {{1, 1}, {3, 1}, {4, 1}, {5, 2}, {8, 2}, {Long.MAX_VALUE, Long.MAX_VALUE / 4 + 1}};
        for (long[] c : cases) {
            var holding = new HoldingState("AAA", c[0], 1, 1, c[0], 0, c[0]);
            var account = new AccountState(0, List.of(holding), c[0], c[0]);
            var decision = choose(1, 0, new FeePolicy()).decide(market(), account);
            assertEquals(TradeDecision.sell("AAA", c[1]), decision);
            assertTrue(decision.quantity() <= c[0]);
        }
    }

    @Test void holdActionDoesNotCreateOrder() {
        var decision = choose(2, 0, new FeePolicy()).decide(market(), cash(100_000));
        assertEquals(TradeDecision.hold(), decision);
        assertTrue(decision.toOrder().isEmpty());
    }

    @Test void unavailableBuyOrSellBecomesHoldWithoutSwitchingAction() {
        assertEquals(TradeDecision.hold(), choose(0, 0, new FeePolicy()).decide(market(), cash(0)));
        assertEquals(TradeDecision.hold(), choose(0, 0, new FeePolicy()).decide(market(), cash(10_000)));
        assertEquals(TradeDecision.hold(), choose(1, 0, new FeePolicy()).decide(market(), cash(100_000)));
        assertEquals(TradeDecision.hold(), new RandomStrategy(new FixedRandom(0), new FeePolicy())
                .decide(new MarketSnapshot(0, Map.of()), cash(100_000)));
    }

    @Test void candidateSelectionUsesCodeOrderAndRandomIndex() {
        var m = new MarketSnapshot(0, Map.of("ZZZ", quote("ZZZ", 1_000), "AAA", quote("AAA", 1_000)));
        var account = new AccountState(100_000,
                List.of(new HoldingState("ZZZ", 8, 1_000, 1_000, 8_000, 0),
                        new HoldingState("AAA", 4, 1_000, 1_000, 4_000, 0)), 12_000, 112_000);
        assertEquals("AAA", choose(0, 0, new FeePolicy()).decide(m, account).code().orElseThrow());
        assertEquals("ZZZ", choose(0, 1, new FeePolicy()).decide(m, account).code().orElseThrow());
        assertEquals(TradeDecision.sell("AAA", 1), choose(1, 0, new FeePolicy()).decide(m, account));
        assertEquals(TradeDecision.sell("ZZZ", 2), choose(1, 1, new FeePolicy()).decide(m, account));
    }

    @Test void excludedAssetsAndUnquotedHoldingsAreNotTraded() {
        var etf = new QuoteSnapshot("ETF", 1_000, OptionalLong.empty(), AssetType.ETF, RiskLevel.NORMAL);
        var m = new MarketSnapshot(0, Map.of("ETF", etf));
        var account = new AccountState(100_000,
                List.of(new HoldingState("MISSING", 4, 1_000, 1_000, 4_000, 0),
                        new HoldingState("ETF", 4, 1_000, 1_000, 4_000, 0)), 8_000, 108_000);
        assertEquals(TradeDecision.hold(), new RandomStrategy(new FixedRandom(0), new FeePolicy()).decide(m, account));
        assertEquals(TradeDecision.hold(), new RandomStrategy(new FixedRandom(1), new FeePolicy()).decide(m, account));
    }

    @Test void buyBudgetDoesNotOverflowAtLongMaximumCash() {
        var fees = new FeePolicy(20);
        var m = new MarketSnapshot(0, Map.of("AAA", quote("AAA", 1)));
        var account = new Account(Long.MAX_VALUE);
        var decision = choose(0, 0, fees).decide(m, account.snapshot(m.asPriceSource()));
        assertEquals(Action.BUY, decision.action());
        var before = account.getCash();
        assertTrue(new TradeService(m.asPriceSource(), fees)
                .execute(account, decision.toOrder().orElseThrow()).isFilled());
        assertTrue(before - account.getCash() <= before / 10);
    }

    @Test void sameSeedReproducesDecisionSequenceWithoutChangingSnapshots() {
        var m = market();
        var account = new Account(100_000);
        new TradeService(m.asPriceSource()).execute(account, new Order(OrderType.BUY, "AAA", 8));
        var before = account.snapshot(m.asPriceSource());
        var history = account.getTransactions();
        var first = new RandomStrategy(20261115, new FeePolicy());
        var second = new RandomStrategy(20261115, new FeePolicy());
        var actions = new ArrayList<Action>();
        for (int i = 0; i < 200; i++) {
            var a = first.decide(m, before);
            assertEquals(a, second.decide(m, before));
            actions.add(a.action());
        }
        assertTrue(actions.containsAll(List.of(Action.BUY, Action.SELL, Action.HOLD)));
        assertEquals(before, account.snapshot(m.asPriceSource()));
        assertEquals(history, account.getTransactions());
        assertEquals(0, m.turn());
    }

    @Test void decisionsExecuteSuccessfullyAgainstChangingMarketWithSameFeePolicy() {
        var config = GameConfig.defaults();
        var fees = new FeePolicy(20);
        var market = Market.standard(config);
        var referenceMarket = Market.standard(config);
        var account = new Account(config.initialCash());
        TradingStrategy strategy = new RandomStrategy(config.botSeedBase(), fees);
        for (int i = 0; i < 35; i++) {
            var snapshot = market.snapshot();
            var prices = snapshot.asPriceSource();
            var state = account.snapshot(prices);
            var decision = strategy.decide(snapshot, state);
            decision.toOrder().ifPresent(order ->
                    assertTrue(new TradeService(prices, fees).execute(account, order).isFilled()));
            assertTrue(account.getCash() >= 0);
            assertEquals(referenceMarket.advancePrices(), market.advancePrices());
        }
        assertEquals(35, market.snapshot().turn());
    }

    @Test void nullDependenciesAndSnapshotsAreRejected() {
        assertThrows(NullPointerException.class, () -> new RandomStrategy((Random) null, new FeePolicy()));
        assertThrows(NullPointerException.class, () -> new RandomStrategy(1, null));
        var strategy = new RandomStrategy(1, new FeePolicy());
        assertThrows(NullPointerException.class, () -> strategy.decide(null, cash(0)));
        assertThrows(NullPointerException.class, () -> strategy.decide(market(), null));
    }

    /** 경로 검증에만 사용하는 난수 대역. 선택 범위를 벗어나면 테스트를 실패시킨다. */
    private static final class FixedRandom extends Random {
        private final int[] values;
        private int position;

        FixedRandom(int... values) {
            this.values = values;
        }

        @Override
        public int nextInt(int bound) {
            assertTrue(position < values.length, "예상하지 않은 난수 호출");
            int value = values[position++];
            assertTrue(value >= 0 && value < bound, "난수 범위");
            return value;
        }
    }
}
