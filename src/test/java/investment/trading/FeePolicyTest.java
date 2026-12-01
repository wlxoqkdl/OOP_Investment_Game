package investment.trading;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class FeePolicyTest {

    @Test
    void 수수료는_원_단위로_올림한다() {
        assertEquals(11, FeePolicy.feeOf(10_001));
    }

    @Test
    void 나누어떨어지면_올림하지_않는다() {
        assertEquals(10, FeePolicy.feeOf(10_000));
        assertEquals(0, FeePolicy.feeOf(0));
        assertEquals(1, FeePolicy.feeOf(1));
    }

    @Test
    void 아주_큰_금액도_넘치지_않고_계산한다() {
        assertEquals(Math.ceilDiv(Long.MAX_VALUE, 1_000L), FeePolicy.feeOf(Long.MAX_VALUE));
    }

    @Test
    void 수수료는_거래대금의_천분의_일을_올림한_값과_같다() {
        long[] amounts = {0, 1, 999, 1_000, 1_001, 9_999, 10_000, 10_001, 123_456_789};
        for (long amount : amounts) {
            assertEquals(Math.ceilDiv(amount, 1_000L), FeePolicy.feeOf(amount), "amount=" + amount);
        }
    }

    @Test
    void 음수_금액은_예외() {
        assertThrows(IllegalArgumentException.class, () -> FeePolicy.feeOf(-1));
    }

    @Test
    void 매수_총액은_금액_더하기_수수료_매도_수령액은_금액_빼기_수수료() {
        assertEquals(500_500, FeePolicy.buyCost(500_000));
        assertEquals(239_760, FeePolicy.sellProceeds(240_000));
        assertEquals(0, FeePolicy.sellProceeds(1));   // 1원 - 수수료 1원
    }
}
