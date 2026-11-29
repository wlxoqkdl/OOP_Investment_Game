package trade;

/**
 * 체결된 거래의 불변 기록.
 *
 * @param price 체결 시점의 1주 가격
 * @param fee   이 거래에 부과된 수수료
 */
public record Transaction(OrderType type, String code, long quantity, long price, long fee) {

    /** 수수료를 제외한 거래 금액 (가격 × 수량) */
    public long amount() {
        return price * quantity;
    }

    /** 현금 변화량: 매수는 음수(금액 + 수수료), 매도는 양수(금액 - 수수료) */
    public long cashChange() {
        return type == OrderType.BUY ? -(amount() + fee) : amount() - fee;
    }
}
