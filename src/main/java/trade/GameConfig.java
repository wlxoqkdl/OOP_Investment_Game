package trade;

/**
 * 게임 전역 설정값. 모든 금액은 원 단위 long.
 */
public final class GameConfig {

    /** 시작 현금: 1,000만 원 */
    public static final long INITIAL_CASH = 10_000_000L;

    /** 수수료율 0.1% = 1 / 1000 (double을 쓰지 않도록 분수로 표현) */
    public static final long FEE_RATE_NUMERATOR = 1L;
    public static final long FEE_RATE_DENOMINATOR = 1_000L;

    private GameConfig() {
    }

    /**
     * 거래 금액에 대한 수수료. 원 미만은 올림.
     * 예) feeOf(10_001) = 11
     */
    public static long feeOf(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("거래 금액은 음수일 수 없습니다: " + amount);
        }
        return Math.ceilDiv(Math.multiplyExact(amount, FEE_RATE_NUMERATOR), FEE_RATE_DENOMINATOR);
    }
}
