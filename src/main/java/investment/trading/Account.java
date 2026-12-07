package investment.trading;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * 플레이어 한 명의 계좌. 현금, 보유 종목, 거래 내역을 함께 갖는다.
 * 체결 반영(settle)은 거래 패키지에서 호출할 수 있다. 실제 주문 처리에서는 TradeService가 호출한다.
 */
public class Account {

    private long cash;
    private final Portfolio portfolio = new Portfolio();
    private final TransactionHistory history = new TransactionHistory();

    // 조립 시 GameConfig.initialCash()를 전달한다.
    public Account(long initialCash) {
        if (initialCash < 0) {
            throw new IllegalArgumentException("초기 현금은 음수일 수 없습니다: " + initialCash);
        }
        this.cash = initialCash;
    }

    public long getCash() {
        return cash;
    }

    public long quantityOf(String code) {
        return portfolio.quantityOf(code);
    }

    /** 체결 순서대로의 거래 내역. 수정할 수 없는 복사본이다. */
    public List<Transaction> getTransactions() {
        return history.snapshot();
    }

    /** 현재 시세로 만든 읽기 전용 계좌 스냅샷. Player와 TradingStrategy는 이것을 본다. */
    public AccountState snapshot(PriceSource prices) {
        return AccountState.of(cash, portfolio.holdings(), prices);
    }

    /** 계좌 상태를 복사하고, 요청받았을 때에만 전달된 시세로 복사본을 평가한다. */
    public Supplier<AccountState> deferredSnapshot(PriceSource prices) {
        Objects.requireNonNull(prices, "prices");
        long savedCash = cash;
        var savedHoldings = portfolio.holdings().stream().map(Holding::new).toList();
        return () -> AccountState.of(savedCash, savedHoldings, prices);
    }

    /**
     * 체결된 거래를 계좌에 반영한다. 현금, 보유 종목, 거래 내역이 모두 바뀌거나 하나도 바뀌지 않는다.
     * 실패할 수 있는 계산과 검사를 먼저 끝내고, 상태 변경은 마지막에 한다.
     */
    void settle(Transaction transaction) {
        Objects.requireNonNull(transaction, "transaction");

        // 1) 새 현금 계산과 검사: 여기까지는 아무것도 바꾸지 않는다.
        long newCash = Math.addExact(cash, transaction.cashChange());
        if (newCash < 0) {
            throw new IllegalStateException("잔고가 음수가 됩니다: " + newCash);
        }
        if (transaction.type() == OrderType.SELL
                && transaction.quantity() > portfolio.quantityOf(transaction.code())) {
            throw new IllegalStateException(transaction.code() + " 보유 수량보다 많이 팔 수 없습니다");
        }

        // 2) 보유 종목 변경: 매수는 평균 매입가 계산에서 실패할 수 있지만, 그때는 Holding이 바뀌기 전에 멈춘다.
        if (transaction.type() == OrderType.BUY) {
            portfolio.add(transaction.code(), transaction.quantity(), transaction.price());
        } else {
            portfolio.remove(transaction.code(), transaction.quantity());
        }

        // 3) 실패할 수 없는 변경은 마지막에 한다.
        cash = newCash;
        history.add(transaction);
    }
}
