package investment.trading;

/**
 * 체결된 거래의 불변 기록.
 *
 * @param price 체결 시점의 1주 가격
 * @param fee   이 거래에 부과된 수수료
 */
public record Transaction(OrderType type, String code, long quantity, long price, long fee) {

    public Transaction {
        if (type == null || code == null || code.isBlank()) {
            throw new IllegalArgumentException("체결에는 주문 종류와 종목 코드가 필요합니다");
        }
        if (quantity <= 0 || price <= 0) {
            throw new IllegalArgumentException("체결 수량과 가격은 0보다 커야 합니다");
        }
        long amount = Math.multiplyExact(price, quantity);
        if (fee < 0 || fee > amount) {
            throw new IllegalArgumentException("수수료는 0원 이상이고 거래대금 이하여야 합니다");
        }
        if (type == OrderType.BUY) {
            Math.addExact(amount, fee);
        }
    }

    /** 수수료를 제외한 거래대금 (가격 × 수량) */
    public long amount() {
        return Math.multiplyExact(price, quantity);
    }

    /** 현금 변화량: 매수는 음수(거래대금 + 수수료), 매도는 양수(거래대금 - 수수료) */
    public long cashChange() {
        return type == OrderType.BUY
                ? -Math.addExact(amount(), fee)
                : amount() - fee;
    }
}
