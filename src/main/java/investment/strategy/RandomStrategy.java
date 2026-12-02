package investment.strategy;

import investment.market.AssetType;
import investment.market.MarketSnapshot;
import investment.market.QuoteSnapshot;
import investment.trading.AccountState;
import investment.trading.FeePolicy;
import investment.trading.HoldingState;
import java.util.Comparator;
import java.util.Objects;
import java.util.Random;

/** BUY/SELL/HOLD를 각각 1/3 확률로 선택한다. 계좌·시장 원본은 변경하지 않는다. */
public final class RandomStrategy implements TradingStrategy {
    private final Random random;
    private final FeePolicy fees;

    public RandomStrategy(long seed, FeePolicy fees) {
        this(new Random(seed), fees);
    }

    /** 시장 난수와 별도의 봇 전용 Random을 주입한다. */
    public RandomStrategy(Random random, FeePolicy fees) {
        this.random = Objects.requireNonNull(random, "random");
        this.fees = Objects.requireNonNull(fees, "fees");
    }

    @Override
    public TradeDecision decide(MarketSnapshot market, AccountState account) {
        Objects.requireNonNull(market, "market");
        Objects.requireNonNull(account, "account");
        return switch (random.nextInt(3)) {
            case 0 -> buy(market, account);
            case 1 -> sell(market, account);
            default -> TradeDecision.hold();
        };
    }

    private TradeDecision buy(MarketSnapshot market, AccountState account) {
        var candidates = market.quotes().values().stream()
                .filter(quote -> quote.assetType() == AssetType.COMMON_STOCK)
                .sorted(Comparator.comparing(QuoteSnapshot::code)).toList();
        if (candidates.isEmpty()) {
            return TradeDecision.hold();
        }
        var quote = candidates.get(random.nextInt(candidates.size()));
        long budget = account.cash() / 10;
        long quantity = fees.maxBuyableQuantity(budget, quote.currentPrice());
        return quantity == 0 ? TradeDecision.hold() : TradeDecision.buy(quote.code(), quantity);
    }

    private TradeDecision sell(MarketSnapshot market, AccountState account) {
        var candidates = account.holdings().stream()
                .filter(holding -> holding.quantity() > 0)
                .filter(holding -> market.quotes().containsKey(holding.code())
                        && market.quotes().get(holding.code()).assetType() == AssetType.COMMON_STOCK)
                .sorted(Comparator.comparing(HoldingState::code)).toList();
        if (candidates.isEmpty()) {
            return TradeDecision.hold();
        }
        var holding = candidates.get(random.nextInt(candidates.size()));
        long quantity = holding.quantity() / 4 + (holding.quantity() % 4 == 0 ? 0 : 1);
        return TradeDecision.sell(holding.code(), quantity);
    }
}
