package investment.player;

import investment.market.MarketSnapshot;
import investment.strategy.TradeDecision;
import investment.trading.AccountState;
import investment.trading.OrderType;
import investment.trading.TradeResult;
import investment.trading.TradeService;
import investment.trading.Transaction;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

public final class HumanPlayer extends Player {
    private final DecisionSource input;

    public HumanPlayer(String id, String name, long initialCash, DecisionSource input) {
        super(id, name, initialCash);
        this.input = Objects.requireNonNull(input, "input");
    }

    @Override
    public Optional<TradeDecision> decide(MarketSnapshot market, TradeService trades) {
        return input.decide(new Turn(market, snapshot(market.asPriceSource()), transactions(), trades));
    }

    @Override
    public boolean handleTradeResult(TradeResult result) {
        input.showTradeResult(result);
        return result.isFilled();
    }

    @FunctionalInterface
    public interface DecisionSource {
        Optional<TradeDecision> decide(Turn turn);

        default void showTradeResult(TradeResult result) {}
    }

    /** 입력을 처리하는 동안 조회할 수 있는 현재 턴의 값과 MAX 계산. */
    public static final class Turn {
        private final MarketSnapshot market;
        private final AccountState account;
        private final List<Transaction> transactions;
        private final TradeService trades;

        private Turn(MarketSnapshot market, AccountState account, List<Transaction> transactions, TradeService trades) {
            this.market = market;
            this.account = account;
            this.transactions = transactions;
            this.trades = trades;
        }

        public MarketSnapshot market() {
            return market;
        }

        public AccountState account() {
            return account;
        }

        public List<Transaction> transactions() {
            return transactions;
        }

        /** 미등록 종목이면 비어 있고, 등록 종목이지만 거래할 수 없으면 0이다. */
        public OptionalLong maxQuantity(OrderType type, String code) {
            Objects.requireNonNull(type, "type");
            var quote = market.quotes().get(code);
            if (quote == null) {
                return OptionalLong.empty();
            }
            long quantity = switch (type) {
                case BUY -> trades.maxBuyQuantity(account.cash(), quote.currentPrice());
                case SELL -> account.holdings().stream()
                        .filter(holding -> holding.code().equals(code))
                        .mapToLong(holding -> holding.quantity())
                        .findFirst().orElse(0);
            };
            return OptionalLong.of(quantity);
        }
    }
}
