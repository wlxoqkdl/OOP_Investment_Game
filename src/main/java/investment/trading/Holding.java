package investment.trading;

import java.util.Objects;

/**
 * 한 종목의 보유 정보. 평균 매입가는 수수료를 제외한 주가 기준이며 원 미만은 버린다.
 * 값 변경은 같은 패키지(Portfolio)에서만 가능하다.
 */
class Holding {

    private final String code;
    private long quantity;
    private long averagePrice;

    Holding(String code, long quantity, long averagePrice) {
        this.code = Objects.requireNonNull(code, "code");
        if (quantity <= 0 || averagePrice <= 0) {
            throw new IllegalArgumentException("수량과 평균 매입가는 0보다 커야 합니다");
        }
        this.quantity = quantity;
        this.averagePrice = averagePrice;
    }

    public String getCode() {
        return code;
    }

    public long getQuantity() {
        return quantity;
    }

    public long getAveragePrice() {
        return averagePrice;
    }

    /** 현재가 기준 평가손익: (현재가 - 평균 매입가) × 수량. 수수료는 반영하지 않는다. */
    public long profit(long currentPrice) {
        if (currentPrice <= 0) {
            throw new IllegalArgumentException("현재가는 0보다 커야 합니다: " + currentPrice);
        }
        return Math.multiplyExact(currentPrice - averagePrice, quantity);
    }

    /**
     * 추가 매수: 평균 매입가 = (기존 총액 + 신규 총액) / 전체 수량.
     * 계산이 모두 끝난 뒤에 필드를 바꾸므로, 계산 중 예외가 나면 아무것도 바뀌지 않는다.
     */
    void addShares(long addQuantity, long price) {
        if (addQuantity <= 0 || price <= 0) {
            throw new IllegalArgumentException("수량과 가격은 0보다 커야 합니다");
        }
        long newQuantity = Math.addExact(quantity, addQuantity);
        long totalCost = Math.addExact(
                Math.multiplyExact(averagePrice, quantity),
                Math.multiplyExact(price, addQuantity));
        this.averagePrice = totalCost / newQuantity;
        this.quantity = newQuantity;
    }

    /** 매도: 수량만 줄고 평균 매입가는 그대로. */
    void removeShares(long removeQuantity) {
        if (removeQuantity <= 0 || removeQuantity > quantity) {
            throw new IllegalArgumentException(
                    code + " 매도 수량이 올바르지 않습니다: 요청 " + removeQuantity + "주, 보유 " + quantity + "주");
        }
        quantity -= removeQuantity;
    }

    @Override
    public String toString() {
        return code + " " + quantity + "주 (평균 " + averagePrice + "원)";
    }
}
