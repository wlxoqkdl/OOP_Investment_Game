package trade;

import java.util.Objects;

/**
 * 한 종목의 보유 정보. 평균 매입가는 수수료를 제외한 주가 기준이며 원 미만은 버린다.
 * 값 변경은 같은 패키지(Portfolio)에서만 가능하다.
 */
public class Holding {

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

    /** 추가 매수: 평균 매입가 = (기존 총액 + 신규 총액) / 전체 수량. 계산이 모두 끝난 뒤에 필드를 바꾼다. */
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

    /**
     * 현재가 기준 평가 손익: (현재가 - 평균 매입가) × 수량.
     * 평균 매입가가 수수료를 제외하고 원 미만을 버린 값이므로 수수료는 반영되지 않는다.
     */
    public long profit(long currentPrice) {
        if (currentPrice <= 0) {
            throw new IllegalArgumentException("현재가는 0보다 커야 합니다: " + currentPrice);
        }
        return Math.multiplyExact(currentPrice - averagePrice, quantity);
    }

    /** 매도: 수량만 줄고 평균 매입가는 그대로. */
    void removeShares(long removeQuantity) {
        if (removeQuantity <= 0) {
            throw new IllegalArgumentException("수량은 0보다 커야 합니다: " + removeQuantity);
        }
        if (removeQuantity > quantity) {
            throw new InsufficientSharesException(
                    code + " 보유 수량 부족: 요청 " + removeQuantity + "주, 보유 " + quantity + "주");
        }
        quantity -= removeQuantity;
    }

    Holding copy() {
        return new Holding(code, quantity, averagePrice);
    }

    @Override
    public String toString() {
        return code + " " + quantity + "주 (평균 " + averagePrice + "원)";
    }
}
