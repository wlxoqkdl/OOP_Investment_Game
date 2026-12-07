package investment.strategy;

import investment.market.AssetType;
import investment.market.MarketSnapshot;
import investment.market.QuoteSnapshot;
import investment.trading.AccountState;
import investment.trading.FeePolicy;
import investment.trading.HoldingState;
import java.math.BigInteger;
import java.util.Comparator;
import java.util.Objects;

/** 직전 턴 수익률을 비교하고 수수료를 포함한 예산·매수 후 종목 비중을 제한한다. */
public final class MomentumStrategy implements TradingStrategy {
    private static final BigInteger HUNDRED = BigInteger.valueOf(100);
    private static final BigInteger TWO = BigInteger.valueOf(2);
    private static final BigInteger FIVE = BigInteger.valueOf(5);
    private final FeePolicy fees;

    public MomentumStrategy(FeePolicy fees) {
        this.fees = Objects.requireNonNull(fees, "fees");
    }

    @Override
    public TradeDecision decide(MarketSnapshot market, AccountState account) {
        Objects.requireNonNull(market, "market");
        Objects.requireNonNull(account, "account");
        var sell = account.holdings().stream()
                .filter(holding -> holding.quantity() > 0)
                .filter(holding -> {
                    var quote = market.quotes().get(holding.code());
                    return hasSignalData(quote) && isDownOnePercent(quote);
                })
                .sorted(Comparator.comparing(HoldingState::code)).findFirst();
        if (sell.isPresent()) {
            var holding = sell.orElseThrow();
            return TradeDecision.sell(holding.code(), holding.quantity() / 2 + holding.quantity() % 2);
        }
        if (account.cash() <= 0 || account.totalAssets() <= 0) {
            return TradeDecision.hold();
        }
        var buy = market.quotes().values().stream()
                .filter(MomentumStrategy::hasSignalData)
                .filter(MomentumStrategy::isUpOnePercent)
                .sorted(((Comparator<QuoteSnapshot>) (a, b) -> compareReturn(b, a))
                        .thenComparing(QuoteSnapshot::code)).findFirst();
        if (buy.isEmpty()) {
            return TradeDecision.hold();
        }
        var quote = buy.orElseThrow();
        long quantity = maxBuyQuantity(quote, account);
        return quantity == 0 ? TradeDecision.hold() : TradeDecision.buy(quote.code(), quantity);
    }

    private long maxBuyQuantity(QuoteSnapshot quote, AccountState account) {
        long high = fees.maxBuyableQuantity(account.cash() / 5, quote.currentPrice());
        long held = account.holdings().stream().filter(h -> h.code().equals(quote.code()))
                .findFirst().map(HoldingState::quantity).orElse(0L);
        var currentValue = BigInteger.valueOf(held).multiply(BigInteger.valueOf(quote.currentPrice()));
        long low = 0;
        while (low < high) {
            long distance = high - low;
            long mid = low + distance / 2 + distance % 2;
            long gross = mid * quote.currentPrice(); // high <= cash/5/price
            var afterPosition = currentValue.add(BigInteger.valueOf(gross));
            var afterAssets = BigInteger.valueOf(account.totalAssets())
                    .subtract(BigInteger.valueOf(fees.fee(gross)));
            // 매수 후 종목 평가액 / 수수료 차감 후 총자산 <= 2/5를 정수로 판정한다.
            if (afterPosition.multiply(FIVE).compareTo(afterAssets.multiply(TWO)) <= 0) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    private static boolean hasSignalData(QuoteSnapshot quote) {
        return quote != null && quote.assetType() == AssetType.COMMON_STOCK && quote.previousPrice().isPresent();
    }

    private static BigInteger changeTimesHundred(QuoteSnapshot quote) {
        return BigInteger.valueOf(quote.currentPrice() - quote.previousPrice().orElseThrow()).multiply(HUNDRED);
    }

    private static boolean isUpOnePercent(QuoteSnapshot quote) {
        return changeTimesHundred(quote).compareTo(BigInteger.valueOf(quote.previousPrice().orElseThrow())) >= 0;
    }

    private static boolean isDownOnePercent(QuoteSnapshot quote) {
        return changeTimesHundred(quote).compareTo(BigInteger.valueOf(quote.previousPrice().orElseThrow()).negate()) <= 0;
    }

    private static int compareReturn(QuoteSnapshot a, QuoteSnapshot b) {
        return BigInteger.valueOf(a.currentPrice()).multiply(BigInteger.valueOf(b.previousPrice().orElseThrow()))
                .compareTo(BigInteger.valueOf(b.currentPrice()).multiply(BigInteger.valueOf(a.previousPrice().orElseThrow())));
    }
}
