package investment.player;

import investment.market.MarketSnapshot;
import investment.strategy.TradeDecision;
import investment.trading.AccountState;
import investment.trading.FeePolicy;
import investment.trading.OrderType;
import investment.trading.TradeResult;
import investment.trading.Transaction;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Supplier;

public abstract class Player {
    private final String id;
    private final String name;
    private final long initialCash;

    protected Player(String id, String name, long initialCash) {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("참가자 ID와 이름이 필요합니다");
        }
        if (initialCash < 0) {
            throw new IllegalArgumentException("초기 현금은 음수일 수 없습니다: " + initialCash);
        }
        this.id = id;
        this.name = name;
        this.initialCash = initialCash;
    }

    public final String id() {
        return id;
    }

    public final String name() {
        return name;
    }

    public final long initialCash() {
        return initialCash;
    }

    /** 읽기 전용 턴 정보를 보고 주문을 결정한다. 빈 값은 입력 종료이고 관망은 TradeDecision.hold()다. */
    public abstract Optional<TradeDecision> decide(Turn turn);

    /** 체결 결과를 알린다. 거절된 경우에만 false로 같은 턴의 재입력을 요청할 수 있다. */
    public abstract boolean handleTradeResult(TradeResult result);

    /** 입력을 처리하는 동안 조회할 수 있는 현재 턴의 값과 MAX 계산. */
    public static final class Turn {
        private final MarketSnapshot market;
        private final Supplier<AccountState> accountSnapshot;
        private final List<Transaction> transactions;
        private final FeePolicy fees;

        public Turn(MarketSnapshot market, Supplier<AccountState> accountSnapshot,
                    List<Transaction> transactions, FeePolicy fees) {
            this.market = Objects.requireNonNull(market, "market");
            this.accountSnapshot = Objects.requireNonNull(accountSnapshot, "accountSnapshot");
            this.transactions = List.copyOf(transactions);
            this.fees = Objects.requireNonNull(fees, "fees");
        }

        public MarketSnapshot market() {
            return market;
        }

        public AccountState account() {
            return accountSnapshot.get();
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
                case BUY -> fees.maxBuyableQuantity(account().cash(), quote.currentPrice());
                case SELL -> account().holdings().stream()
                        .filter(holding -> holding.code().equals(code))
                        .mapToLong(holding -> holding.quantity())
                        .findFirst().orElse(0);
            };
            return OptionalLong.of(quantity);
        }
    }
}
