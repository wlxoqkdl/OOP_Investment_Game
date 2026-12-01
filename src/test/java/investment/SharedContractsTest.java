package investment;

import investment.config.GameConfig;
import investment.market.*;
import investment.strategy.*;
import investment.trading.*;
import java.math.BigInteger;
import java.time.Duration;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SharedContractsTest {
    private QuoteSnapshot quote(String code, long price) {
        return new QuoteSnapshot(code, price, OptionalLong.empty(), AssetType.COMMON_STOCK, RiskLevel.NORMAL);
    }

    @Test void defaultAndExtendedConfiguration() {
        var config = GameConfig.defaults();
        assertEquals(10_000_000, config.initialCash());
        assertEquals(35, config.totalTurns());
        assertEquals(70, config.withDays(10).totalTurns());
        assertEquals(35, config.totalTurns());
        assertEquals(10, config.feeBasisPoints());
        assertEquals(20261114L, config.marketSeed());
        assertEquals(20261115L, config.botSeedBase());
        assertFalse(config.newsEnabled());
        assertThrows(IllegalArgumentException.class, () -> config.withDays(0));
        assertThrows(ArithmeticException.class, () -> config.withDays(Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> new FeePolicy(-1));
        assertThrows(IllegalArgumentException.class, () -> new FeePolicy(10_001));
    }

    @Test void sameTurnUsesFrozenPricesForAllParticipants() {
        var input = new HashMap<String, QuoteSnapshot>();
        input.put("AAA", quote("AAA", 1_000));
        var turn = new MarketSnapshot(0, input);
        var service = new TradeService(turn.asPriceSource());
        var human = new Account(10_000);
        var bot = new Account(10_000);
        var first = service.execute(human, new Order(OrderType.BUY, "AAA", 1));
        input.put("AAA", quote("AAA", 2_000));
        var next = new MarketSnapshot(1, input);
        var second = service.execute(bot, new Order(OrderType.BUY, "AAA", 1));
        assertEquals(1_000, first.filledTransaction().orElseThrow().price());
        assertEquals(1_000, second.filledTransaction().orElseThrow().price());
        assertEquals(2_000, human.snapshot(next.asPriceSource()).marketValue());
        assertEquals(1_000, human.snapshot(turn.asPriceSource()).marketValue());
        assertThrows(UnsupportedOperationException.class, () -> turn.quotes().clear());
        assertTrue(turn.quotes().get("AAA").previousPrice().isEmpty());
    }

    @Test void injectedFeeControlsExecutionAndQuantityCalculation() {
        var config = new GameConfig(10_010, 5, 7, 20, 1, 2, false);
        var fees = new FeePolicy(config.feeBasisPoints());
        var market = new MarketSnapshot(0, Map.of("AAA", quote("AAA", 5_000)));
        var service = new TradeService(market.asPriceSource(), fees);
        var account = new Account(config.initialCash());
        assertEquals(20, fees.fee(10_000));
        assertEquals(2, new FeePolicy().fee(1_001));
        assertEquals(1, service.maxBuyQuantity(account.getCash(), 5_000));
        assertEquals(TradeStatus.INSUFFICIENT_FUNDS,
                service.execute(account, new Order(OrderType.BUY, "AAA", 2)).status());
        var filled = service.execute(account, new Order(OrderType.BUY, "AAA", 1));
        assertEquals(10, filled.filledTransaction().orElseThrow().fee());
        assertEquals(5_000, account.getCash());
    }

    @Test void unknownSymbolAndInvalidRegisteredPriceAreDifferent() {
        var market = new MarketSnapshot(0, Map.of("AAA", quote("AAA", 1_000)));
        var account = new Account(10_000);
        var before = account.snapshot(market.asPriceSource());
        assertEquals(TradeStatus.UNKNOWN_SYMBOL,
                new TradeService(market.asPriceSource()).execute(account, new Order(OrderType.BUY, "NONE", 1)).status());
        var brokenPrices = new PriceSource() {
            public long priceOf(String code) { return 0; }
            public boolean containsSymbol(String code) { return code.equals("AAA"); }
        };
        assertEquals(TradeStatus.INVALID_PRICE,
                new TradeService(brokenPrices).execute(account, new Order(OrderType.BUY, "AAA", 1)).status());
        assertEquals(before, account.snapshot(market.asPriceSource()));
        assertTrue(account.getTransactions().isEmpty());
    }

    @Test void strategyReceivesExistingAccountStateAndHoldCreatesNoOrder() {
        var market = new MarketSnapshot(0, Map.of("AAA", quote("AAA", 1_000)));
        var account = new Account(10_000);
        TradingStrategy strategy = (m, a) -> a.cash() >= m.quotes().get("AAA").currentPrice()
                ? TradeDecision.buy("AAA", 1) : TradeDecision.hold();
        var decision = strategy.decide(market, account.snapshot(market.asPriceSource()));
        assertEquals(new Order(OrderType.BUY, "AAA", 1), decision.toOrder().orElseThrow());
        assertTrue(TradeDecision.hold().toOrder().isEmpty());
        assertEquals(OrderType.SELL, TradeDecision.sell("AAA", 1).toOrder().orElseThrow().type());
        assertThrows(IllegalArgumentException.class, () -> TradeDecision.buy("AAA", 0));
        assertThrows(IllegalArgumentException.class, () -> new TradeDecision(Action.HOLD, Optional.of("AAA"), 0));
        assertThrows(InvalidOrderException.class, () -> new Order(OrderType.BUY, "AAA", 0));
    }

    @Test void snapshotsValidateMetadataAndExposeDeterministicOrder() {
        var market = new MarketSnapshot(0, Map.of("ZZZ", quote("ZZZ", 1), "AAA", quote("AAA", 2)));
        assertEquals(List.of("AAA", "ZZZ"), List.copyOf(market.quotes().keySet()));
        assertThrows(IllegalArgumentException.class, () -> new MarketSnapshot(-1, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new MarketSnapshot(0, Map.of("BBB", quote("AAA", 1))));
        assertThrows(IllegalArgumentException.class, () -> quote("AAA", 0));
        assertThrows(IllegalArgumentException.class, () -> new QuoteSnapshot("AAA", 1,
                OptionalLong.of(0), AssetType.ETF, RiskLevel.NORMAL));
        var input = new HashMap<String, Long>(Map.of("AAA", 1L));
        var context = new PriceContext(input, Map.of(), 1.0);
        input.put("AAA", 2L);
        assertEquals(1L, context.previousPrices().get("AAA"));
        assertThrows(UnsupportedOperationException.class, () -> context.updatedPrices().put("AAA", 2L));
        assertThrows(IllegalArgumentException.class, () -> new PriceContext(Map.of(), Map.of(), Double.NaN));
    }

    @Test void maximumQuantityHasBothBudgetBoundariesAcrossFeeRates() {
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            for (int bp : new int[]{0, 10, 20, 10_000}) {
                var fees = new FeePolicy(bp);
                for (long budget : new long[]{1, 10_010, 10_000_000, Long.MAX_VALUE}) {
                    for (long price : new long[]{1, 5_000, Long.MAX_VALUE}) {
                        long q = fees.maxBuyableQuantity(budget, price);
                        var limit = BigInteger.valueOf(budget);
                        assertTrue(cost(q, price, bp).compareTo(limit) <= 0);
                        var nextGross = BigInteger.valueOf(q).add(BigInteger.ONE).multiply(BigInteger.valueOf(price));
                        assertTrue(costOfGross(nextGross, bp).compareTo(limit) > 0);
                    }
                }
            }
        });
    }

    @Test void failedTradesPreserveCostAndFullSaleClearsIt() {
        long[] price = {3};
        var service = new TradeService(code -> price[0]);
        var account = new Account(100);
        service.execute(account, new Order(OrderType.BUY, "AAA", 2));
        price[0] = 4;
        service.execute(account, new Order(OrderType.BUY, "AAA", 1));
        var before = account.snapshot(code -> 4);
        var history = account.getTransactions();
        assertEquals(10, before.holdings().get(0).totalCost());
        assertEquals(TradeStatus.INSUFFICIENT_SHARES,
                service.execute(account, new Order(OrderType.SELL, "AAA", 4)).status());
        assertEquals(before, account.snapshot(code -> 4));
        assertEquals(history, account.getTransactions());
        service.execute(account, new Order(OrderType.SELL, "AAA", 1));
        assertEquals(7, account.snapshot(code -> 4).holdings().get(0).totalCost());
        service.execute(account, new Order(OrderType.SELL, "AAA", 2));
        assertTrue(account.snapshot(code -> 4).holdings().isEmpty());
        service.execute(account, new Order(OrderType.BUY, "AAA", 1));
        assertEquals(4, account.snapshot(code -> 4).holdings().get(0).totalCost());
    }

    private BigInteger cost(long q, long price, int bp) {
        return costOfGross(BigInteger.valueOf(q).multiply(BigInteger.valueOf(price)), bp);
    }

    private BigInteger costOfGross(BigInteger gross, int bp) {
        return gross.add(gross.multiply(BigInteger.valueOf(bp)).add(BigInteger.valueOf(9_999))
                .divide(BigInteger.valueOf(10_000)));
    }
}
