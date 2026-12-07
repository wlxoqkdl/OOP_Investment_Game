package investment.trading;

import java.util.Objects;
import java.math.BigInteger;

/**
 * 한 종목의 수수료 제외 총 매입 원가를 보존한다. 표시 평균가는 원가/수량의 내림이다.
 * 값 변경은 같은 패키지(Portfolio)에서만 가능하다.
 */
class Holding {

    private final String code;
    private long quantity;
    private long totalCost;

    Holding(String code, long quantity, long averagePrice) {
        this.code = Objects.requireNonNull(code, "code");
        if (quantity <= 0 || averagePrice <= 0) {
            throw new IllegalArgumentException("수량과 평균 매입가는 0보다 커야 합니다");
        }
        this.quantity = quantity;
        this.totalCost = Math.multiplyExact(quantity, averagePrice);
    }

    Holding(Holding holding) {
        this.code = holding.code;
        this.quantity = holding.quantity;
        this.totalCost = holding.totalCost;
    }

    public String getCode() {
        return code;
    }

    public long getQuantity() {
        return quantity;
    }

    public long getAveragePrice() {
        return quantity == 0 ? 0 : totalCost / quantity;
    }

    public long getTotalCost() {
        return totalCost;
    }

    /** 평가손익 = 현재가 × 수량 - 남은 총 원가. 수수료는 반영하지 않는다. */
    public long profit(long currentPrice) {
        if (currentPrice <= 0) {
            throw new IllegalArgumentException("현재가는 0보다 커야 합니다: " + currentPrice);
        }
        return Math.subtractExact(Math.multiplyExact(currentPrice, quantity), totalCost);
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
        long newCost = Math.addExact(
                totalCost,
                Math.multiplyExact(price, addQuantity));
        this.totalCost = newCost;
        this.quantity = newQuantity;
    }

    /** 일부 매도 원가는 비례 배분 후 내림하고, 나머지 원가는 보유분에 남긴다. */
    void removeShares(long removeQuantity) {
        if (removeQuantity <= 0 || removeQuantity > quantity) {
            throw new IllegalArgumentException(
                    code + " 매도 수량이 올바르지 않습니다: 요청 " + removeQuantity + "주, 보유 " + quantity + "주");
        }
        long removedCost = BigInteger.valueOf(totalCost).multiply(BigInteger.valueOf(removeQuantity))
                .divide(BigInteger.valueOf(quantity)).longValueExact();
        totalCost -= removedCost;
        quantity -= removeQuantity;
    }

    @Override
    public String toString() {
        return code + " " + quantity + "주 (평균 " + getAveragePrice() + "원)";
    }
}
