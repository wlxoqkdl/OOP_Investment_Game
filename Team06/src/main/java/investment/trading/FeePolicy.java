package investment.trading;

/**
 * 설정 주입 가능한 거래 수수료. 기본값 0.1%(10bp), 원 미만 올림.
 * static 메소드는 기존 코드의 기본 10bp 호환용이며 설정 모드는 fee()를 사용한다.
 */
public final class FeePolicy {

    /** 수수료율 10bp = 0.1% */
    public static final long RATE_BPS = 10L;
    private static final long BPS_DENOMINATOR = 10_000L;

    private final int basisPoints;

    public FeePolicy() {
        this((int) RATE_BPS);
    }

    public FeePolicy(int basisPoints) {
        if (basisPoints < 0 || basisPoints > BPS_DENOMINATOR) {
            throw new IllegalArgumentException("수수료는 0~10000bp여야 합니다");
        }
        this.basisPoints = basisPoints;
    }

    public long fee(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("거래 금액은 음수일 수 없습니다: " + amount);
        }
        return (amount / BPS_DENOMINATOR) * basisPoints
                + Math.ceilDiv((amount % BPS_DENOMINATOR) * basisPoints, BPS_DENOMINATOR);
    }

    /** 예산을 초과하는 후보를 덧셈 오버플로 없이 비교한다. */
    public long maxBuyableQuantity(long budget, long price) {
        if (price <= 0) {
            throw new IllegalArgumentException("가격은 0보다 커야 합니다: " + price);
        }
        if (budget <= 0) {
            return 0;
        }
        long low = 0;
        long high = budget / price;
        while (low < high) {
            long distance = high - low;
            long mid = low + distance / 2 + distance % 2;
            long gross = mid * price; // mid <= budget / price
            if (fee(gross) <= budget - gross) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    /**
     * 거래대금에 대한 수수료. 원 미만은 올림.
     * 예) feeOf(10_001) = 11
     */
    public static long feeOf(long amount) {
        return new FeePolicy().fee(amount);
    }

    /** 매수에 필요한 총액: 거래대금 + 수수료 */
    public static long buyCost(long amount) {
        return Math.addExact(amount, feeOf(amount));
    }

    /** 매도로 받는 금액: 거래대금 - 수수료 */
    public static long sellProceeds(long amount) {
        return amount - feeOf(amount);
    }
}
