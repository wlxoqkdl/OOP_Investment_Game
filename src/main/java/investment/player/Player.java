package investment.player;

import investment.market.MarketSnapshot;
import investment.strategy.TradeDecision;
import investment.trading.Account;
import investment.trading.AccountState;
import investment.trading.Order;
import investment.trading.PriceSource;
import investment.trading.TradeResult;
import investment.trading.TradeService;
import investment.trading.Transaction;

import java.util.List;
import java.util.Optional;

public abstract class Player {
    private final String id;
    private final String name;
    private final Account account;

    protected Player(String id, String name, long initialCash) {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("참가자 ID와 이름이 필요합니다");
        }
        this.id = id;
        this.name = name;
        this.account = new Account(initialCash);
    }

    public final String id() {
        return id;
    }

    public final String name() {
        return name;
    }

    public final AccountState snapshot(PriceSource prices) {
        return account.snapshot(prices);
    }

    public final List<Transaction> transactions() {
        return account.getTransactions();
    }

    public final TradeResult execute(TradeService trades, Order order) {
        return trades.execute(account, order);
    }

    /** 비어 있으면 입력 종료다. 관망은 TradeDecision.hold()로 표현한다. */
    public abstract Optional<TradeDecision> decide(MarketSnapshot market, TradeService trades);

    /** 이번 행동이 완료됐으면 true를 반환한다. false면 현재 참가자가 다시 결정한다. */
    public abstract boolean handleTradeResult(TradeResult result);
}
