package investment.market;

import investment.config.GameConfig;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.TreeMap;

/** 단일 스레드 시장. 가격 계산을 위임하고 모든 계산 성공 후 한 턴의 상태를 교체한다. */
public final class Market {
    private final PriceModel priceModel;
    private final Random random;
    private Map<String, CommonStock> stocks;
    private int turn;
    // 모델 실패 시에도 같은 턴을 재시도할 때 난수 입력이 바뀌지 않게 보존한다.
    private Map<String, Double> pendingGaussian;

    public Market(Collection<CommonStock> stocks, PriceModel priceModel, long seed) {
        Objects.requireNonNull(stocks, "stocks");
        this.priceModel = Objects.requireNonNull(priceModel, "priceModel");
        var sorted = new TreeMap<String, CommonStock>();
        for (var stock : stocks) {
            Objects.requireNonNull(stock, "stock");
            if (sorted.putIfAbsent(stock.code(), stock) != null) {
                throw new IllegalArgumentException("중복 종목 코드: " + stock.code());
            }
        }
        if (sorted.isEmpty()) {
            throw new IllegalArgumentException("종목이 하나 이상 필요합니다");
        }
        this.stocks = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
        this.random = new Random(seed);
    }

    public static Market standard(GameConfig config) {
        Objects.requireNonNull(config, "config");
        return new Market(StockCatalog.standardStocks(),
                new RandomWalkPriceModel(config.turnsPerDay()), config.marketSeed());
    }

    public List<CommonStock> stocks() {
        return List.copyOf(stocks.values());
    }

    public MarketSnapshot snapshot() {
        return snapshotOf(turn, stocks);
    }

    public MarketSnapshot advancePrices() {
        int nextTurn = Math.incrementExact(turn);
        var previous = new LinkedHashMap<String, Long>();
        stocks.forEach((code, stock) -> previous.put(code, stock.currentPrice()));
        if (pendingGaussian == null) {
            var gaussian = new LinkedHashMap<String, Double>();
            stocks.keySet().forEach(code -> gaussian.put(code, random.nextGaussian()));
            pendingGaussian = Map.copyOf(gaussian);
        }
        var updated = new LinkedHashMap<String, Long>();
        var nextStocks = new LinkedHashMap<String, CommonStock>();
        for (var stock : stocks.values()) {
            var context = new PriceContext(previous, updated, pendingGaussian.get(stock.code()));
            long nextPrice = priceModel.nextPrice(stock, context);
            nextStocks.put(stock.code(), stock.withPrice(nextPrice));
            updated.put(stock.code(), nextPrice);
        }
        // 유효한 전체 스냅샷을 먼저 완성해 가격·턴의 부분 반영을 막는다.
        var result = snapshotOf(nextTurn, nextStocks);
        stocks = Collections.unmodifiableMap(nextStocks);
        turn = nextTurn;
        pendingGaussian = null;
        return result;
    }

    private static MarketSnapshot snapshotOf(int turn, Map<String, CommonStock> stocks) {
        var quotes = new LinkedHashMap<String, QuoteSnapshot>();
        stocks.forEach((code, stock) -> quotes.put(code, stock.snapshot()));
        return new MarketSnapshot(turn, quotes);
    }
}
