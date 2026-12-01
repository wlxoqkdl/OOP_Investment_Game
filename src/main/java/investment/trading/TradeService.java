package investment.trading;

import java.util.Objects;

/**
 * 주문 검증과 실행.
 * 검증과 금액 계산은 여기서 하고, 계좌 상태 확정은 Account.settle에 맡긴다.
 * 잔고 부족처럼 예상할 수 있는 실패는 예외 대신 TradeResult로 돌려준다.
 */
public class TradeService {

    private final PriceSource prices;
    private final FeePolicy fees;

    public TradeService(PriceSource prices) {
        this(prices, new FeePolicy());
    }

    public TradeService(PriceSource prices, FeePolicy fees) {
        this.prices = Objects.requireNonNull(prices, "prices");
        this.fees = Objects.requireNonNull(fees, "fees");
    }

    public TradeResult execute(Account account, Order order) {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(order, "order");

        // 1) 검증과 계산: 여기까지는 계좌를 바꾸지 않는다.
        String code = order.code();
        long quantity = order.quantity();
        if (!prices.containsSymbol(code)) {
            return TradeResult.rejected(TradeStatus.UNKNOWN_SYMBOL, "등록되지 않은 종목: " + code);
        }
        long price = prices.priceOf(code);
        if (price <= 0) {
            return TradeResult.rejected(TradeStatus.INVALID_PRICE, code + " 시세를 확인할 수 없습니다");
        }

        long amount;
        long fee;
        try {
            amount = Math.multiplyExact(price, quantity);
            fee = fees.fee(amount);
        } catch (ArithmeticException e) {
            return TradeResult.rejected(TradeStatus.AMOUNT_TOO_LARGE, "주문 금액이 너무 큽니다");
        }

        switch (order.type()) {
            case BUY -> {
                long buyCost;
                try {
                    buyCost = Math.addExact(amount, fee);
                } catch (ArithmeticException e) {
                    return TradeResult.rejected(TradeStatus.AMOUNT_TOO_LARGE, "주문 금액이 너무 큽니다");
                }
                if (buyCost > account.getCash()) {
                    return TradeResult.rejected(TradeStatus.INSUFFICIENT_FUNDS,
                            "잔고 부족: 필요 " + buyCost + "원(수수료 " + fee + "원 포함), 보유 "
                                    + account.getCash() + "원");
                }
            }
            case SELL -> {
                long held = account.quantityOf(code);
                if (quantity > held) {
                    return TradeResult.rejected(TradeStatus.INSUFFICIENT_SHARES,
                            code + " 보유 수량 부족: 요청 " + quantity + "주, 보유 " + held + "주");
                }
            }
        }

        // 2) 확정: 현금·보유 종목·거래 내역을 Account가 한 번에 바꾼다.
        Transaction transaction = new Transaction(order.type(), code, quantity, price, fee);
        try {
            account.settle(transaction);
        } catch (ArithmeticException e) {
            return TradeResult.rejected(TradeStatus.AMOUNT_TOO_LARGE, "주문 금액이 너무 큽니다");
        }
        return TradeResult.filled(transaction);
    }

    /** 수수료까지 포함해 현금으로 살 수 있는 최대 수량. */
    public long maxBuyQuantity(long cash, long price) {
        return fees.maxBuyableQuantity(cash, price);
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
}
