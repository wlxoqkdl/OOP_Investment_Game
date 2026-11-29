package trade;

import java.util.Objects;

/**
 * 매수·매도 실행.
 * 모든 검증을 먼저 하고, 실패하면 현금과 보유 주식 모두 바뀌지 않는다.
 */
public class TradeService {

    private final PriceSource priceSource;

    public TradeService(PriceSource priceSource) {
        this.priceSource = Objects.requireNonNull(priceSource, "priceSource");
    }

    /** 거래를 실행하고, 성공했을 때만 history에 기록한다. 실패하면 기록하지 않는다. */
    public Transaction execute(Account account, Portfolio portfolio, TransactionHistory history, Order order) {
        Objects.requireNonNull(history, "history");
        Transaction transaction = execute(account, portfolio, order);
        history.add(transaction);
        return transaction;
    }

    public Transaction execute(Account account, Portfolio portfolio, Order order) {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(portfolio, "portfolio");
        Objects.requireNonNull(order, "order");

        // 1) 검증: 여기까지는 아무것도 바꾸지 않는다.
        String code = order.code();
        long quantity = order.quantity();
        long price = priceSource.priceOf(code);
        if (price <= 0) {
            throw new InvalidOrderException(code + " 가격이 올바르지 않습니다: " + price);
        }
        long amount;
        long fee;
        long total;
        try {
            amount = Math.multiplyExact(price, quantity);
            fee = GameConfig.feeOf(amount);
            total = Math.addExact(amount, fee);
        } catch (ArithmeticException e) {
            throw new InvalidOrderException("주문 금액이 너무 큽니다");
        }

        // 2) 실행: 실패할 수 있는(오버플로) 변경을 먼저 하고,
        //    검증을 이미 통과해 실패할 수 없는 변경을 나중에 한다.
        switch (order.type()) {
            case BUY -> {
                if (total > account.getCash()) {
                    throw new InsufficientFundsException(
                            "잔고 부족: 필요 " + total + "원(수수료 " + fee + "원 포함), 보유 "
                                    + account.getCash() + "원");
                }
                portfolio.add(code, quantity, price);
                account.withdraw(total);
            }
            case SELL -> {
                long held = portfolio.quantityOf(code);
                if (quantity > held) {
                    throw new InsufficientSharesException(
                            code + " 보유 수량 부족: 요청 " + quantity + "주, 보유 " + held + "주");
                }
                long proceeds = amount - fee;
                if (proceeds > 0) {
                    account.deposit(proceeds);
                }
                portfolio.remove(code, quantity);
            }
        }
        return new Transaction(order.type(), code, quantity, price, fee);
    }

    /** 수수료까지 포함해 현금으로 살 수 있는 최대 수량. */
    public long maxBuyQuantity(long cash, long price) {
        if (price <= 0) {
            throw new IllegalArgumentException("가격은 0보다 커야 합니다: " + price);
        }
        if (cash <= 0) {
            return 0;
        }
        // cash / price주에서 시작해, 수수료까지 더한 총비용이 cash를 넘으면 한 주씩 줄인다.
        long quantity = cash / price;
        while (quantity > 0 && totalCost(quantity * price) > cash) {
            quantity--;
        }
        return quantity;
    }

    /** 현금의 percent%(원 미만 버림)로, 수수료까지 포함해 살 수 있는 최대 수량. percent는 1~100. */
    public long maxBuyQuantityByPercent(long cash, long price, int percent) {
        if (percent < 1 || percent > 100) {
            throw new IllegalArgumentException("비율은 1~100이어야 합니다: " + percent);
        }
        // cash * percent / 100과 같은 값을 곱셈 오버플로 없이 구한다.
        long budget = cash / 100 * percent + cash % 100 * percent / 100;
        return maxBuyQuantity(budget, price);
    }

    /** 총자산: 현금 + 보유 종목의 현재 평가액. */
    public long totalAssets(Account account, Portfolio portfolio) {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(portfolio, "portfolio");
        return Math.addExact(account.getCash(), portfolio.marketValue(priceSource));
    }

    private static long totalCost(long amount) {
        return amount + GameConfig.feeOf(amount);
    }
}
