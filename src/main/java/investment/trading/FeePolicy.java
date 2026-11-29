package investment.trading;

/**
 * 거래 수수료 규칙. 매수·매도 모두 거래대금의 0.1%(10bp)를 받고, 원 미만은 올림한다.
 * double을 쓰지 않도록 비율을 분수(10 / 10,000)로 표현한다.
 */
public final class FeePolicy {

    /** 수수료율 10bp = 0.1% */
    public static final long RATE_BPS = 10L;
    private static final long BPS_DENOMINATOR = 10_000L;

    private FeePolicy() {
    }

    /**
     * 거래대금에 대한 수수료. 원 미만은 올림.
     * 예) feeOf(10_001) = 11
     */
    public static long feeOf(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("거래 금액은 음수일 수 없습니다: " + amount);
        }
        // amount × 10 / 10,000을 올림. 큰 금액에서 곱셈이 넘치지 않도록 몫과 나머지로 나눠 계산한다.
        long quotient = amount / BPS_DENOMINATOR;
        long remainder = amount % BPS_DENOMINATOR;
        return quotient * RATE_BPS + Math.ceilDiv(remainder * RATE_BPS, BPS_DENOMINATOR);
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
