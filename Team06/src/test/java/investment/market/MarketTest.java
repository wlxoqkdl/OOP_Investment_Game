package investment.market;

import investment.config.GameConfig;
import investment.trading.Account;
import investment.trading.FeePolicy;
import investment.trading.Order;
import investment.trading.OrderType;
import investment.trading.TradeService;
import investment.trading.TradeStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MarketTest {
    @Test void standardMarketHasSixVirtualStocksAndNoPreviousPrices() {
        var market = Market.standard(GameConfig.defaults());
        assertEquals(0, market.snapshot().turn());
        assertEquals(6, market.stocks().size());
        var counts = market.stocks().stream()
                .collect(Collectors.groupingBy(CommonStock::riskLevel, Collectors.counting()));
        assertEquals(Map.of(RiskLevel.DEFENSIVE, 2L, RiskLevel.NORMAL, 2L, RiskLevel.GROWTH, 2L), counts);
        assertTrue(market.snapshot().quotes().values().stream().allMatch(q ->
                q.assetType() == AssetType.COMMON_STOCK && q.previousPrice().isEmpty()));
        assertThrows(UnsupportedOperationException.class, () -> market.stocks().clear());
    }

    @Test void nextTurnReplacesEveryPriceAndKeepsPreviousTurn() {
        var market = new Market(StockCatalog.standardStocks(), (stock, context) -> stock.currentPrice() + 1, 7);
        var original = market.snapshot();
        var oldStocks = market.stocks();
        var next = market.advancePrices();
        assertEquals(1, next.turn());
        assertEquals(next, market.snapshot());
        original.quotes().forEach((code, quote) -> {
            assertEquals(quote.currentPrice() + 1, next.quotes().get(code).currentPrice());
            assertEquals(quote.currentPrice(), next.quotes().get(code).previousPrice().orElseThrow());
        });
        assertEquals(0, original.turn());
        assertTrue(oldStocks.stream().allMatch(s -> s.previousPrice().isEmpty()));
        assertThrows(UnsupportedOperationException.class, () -> next.quotes().clear());
    }

    @Test void seededSequenceIsIndependentOfInputOrderAndSnapshotReads() {
        var input = new ArrayList<>(StockCatalog.standardStocks());
        Collections.shuffle(input, new Random(91));
        var first = new Market(input, new RandomWalkPriceModel(7), 20261114L);
        var second = Market.standard(GameConfig.defaults());
        input.clear();
        for (int i = 0; i < 35; i++) {
            first.snapshot(); first.snapshot();
            var a = first.advancePrices();
            assertEquals(a, second.advancePrices());
            assertEquals(i + 1, a.turn());
            assertTrue(a.quotes().values().stream().allMatch(q -> q.currentPrice() >= 1));
        }
    }

    @Test void differentSeedChangesFirstTurn() {
        var a = new Market(StockCatalog.standardStocks(), new RandomWalkPriceModel(7), 20261114);
        var b = new Market(StockCatalog.standardStocks(), new RandomWalkPriceModel(7), 20261115);
        assertNotEquals(a.advancePrices().quotes(), b.advancePrices().quotes());
    }

    @Test void modelRunsInCodeOrderWithOnlyCalculatedPricesVisible() {
        var calls = new ArrayList<String>();
        var contexts = new ArrayList<PriceContext>();
        PriceModel model = (stock, context) -> {
            calls.add(stock.code()); contexts.add(context);
            assertEquals(stock.currentPrice(), context.previousPrices().get(stock.code()));
            return stock.currentPrice() + 1;
        };
        var market = new Market(List.of(
                new CommonStock("ZZZ", "종목Z", RiskLevel.NORMAL, 10),
                new CommonStock("AAA", "종목A", RiskLevel.NORMAL, 20)), model, 1);
        market.advancePrices();
        assertEquals(List.of("AAA", "ZZZ"), calls);
        assertTrue(contexts.get(0).updatedPrices().isEmpty());
        assertEquals(Map.of("AAA", 21L), contexts.get(1).updatedPrices());
        assertEquals(2, contexts.get(0).previousPrices().size());
        assertThrows(UnsupportedOperationException.class,
                () -> contexts.get(0).previousPrices().put("AAA", 1L));
    }

    @Test void failingModelDoesNotPartiallyCommitAndRetryKeepsRandomInputs() {
        var fail = new AtomicBoolean(true);
        var real = new RandomWalkPriceModel(7);
        PriceModel unreliable = (stock, context) -> {
            if (stock.code().equals("ZZZ") && fail.getAndSet(false)) {
                throw new IllegalStateException("모델 오류");
            }
            return real.nextPrice(stock, context);
        };
        var stocks = List.of(new CommonStock("AAA", "종목A", RiskLevel.NORMAL, 10_000),
                new CommonStock("ZZZ", "종목Z", RiskLevel.GROWTH, 20_000));
        var market = new Market(stocks, unreliable, 123);
        var expected = new Market(stocks, real, 123);
        var before = market.snapshot();
        assertThrows(IllegalStateException.class, market::advancePrices);
        assertEquals(before, market.snapshot());
        assertEquals(expected.advancePrices(), market.advancePrices());
        assertEquals(expected.advancePrices(), market.advancePrices());
    }

    @Test void invalidPriceResultAndDuplicateSymbolsAreRejected() {
        var stock = new CommonStock("AAA", "종목A", RiskLevel.NORMAL, 100);
        assertThrows(IllegalArgumentException.class, () -> new Market(List.of(stock, stock), (s, c) -> 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Market(List.of(), (s, c) -> 1, 1));
        var market = new Market(List.of(stock), (s, c) -> 0, 1);
        var before = market.snapshot();
        assertThrows(IllegalArgumentException.class, market::advancePrices);
        assertEquals(before, market.snapshot());
    }

    @Test void allParticipantsTradeAtFrozenPriceAndAccountsRevalueAfterAdvance() {
        var config = GameConfig.defaults();
        var market = new Market(List.of(new CommonStock("AAA", "종목A", RiskLevel.NORMAL, 1_000)),
                (stock, context) -> stock.currentPrice() * 2, config.marketSeed());
        var frozen = market.snapshot().asPriceSource();
        var service = new TradeService(frozen, new FeePolicy(config.feeBasisPoints()));
        var accounts = List.of(new Account(10_000), new Account(10_000), new Account(10_000));
        for (var account : accounts) {
            var result = service.execute(account, new Order(OrderType.BUY, "AAA", 1));
            assertTrue(result.isFilled());
            assertEquals(1_000, result.filledTransaction().orElseThrow().price());
        }
        var next = market.advancePrices();
        for (var account : accounts) {
            assertEquals(9_999, account.snapshot(frozen).totalAssets());
            assertEquals(10_999, account.snapshot(next.asPriceSource()).totalAssets());
        }
        assertEquals(1_000, service.execute(accounts.get(0),
                new Order(OrderType.SELL, "AAA", 1)).filledTransaction().orElseThrow().price());
        var nextService = new TradeService(next.asPriceSource());
        assertEquals(2_000, nextService.execute(accounts.get(1),
                new Order(OrderType.SELL, "AAA", 1)).filledTransaction().orElseThrow().price());
        var before = accounts.get(2).snapshot(next.asPriceSource());
        assertEquals(TradeStatus.UNKNOWN_SYMBOL, nextService.execute(accounts.get(2),
                new Order(OrderType.BUY, "MISSING", 1)).status());
        assertEquals(before, accounts.get(2).snapshot(next.asPriceSource()));
    }
}
