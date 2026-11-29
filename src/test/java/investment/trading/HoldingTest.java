package investment.trading;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class HoldingTest {

    @Test
    void 추가_매수하면_평균_매입가를_다시_계산한다() {
        Holding holding = new Holding("AAA", 10, 1_000);
        holding.addShares(10, 2_000);

        assertEquals(20, holding.getQuantity());
        assertEquals(1_500, holding.getAveragePrice());
    }

    @Test
    void 평균_매입가의_원_미만은_버린다() {
        Holding holding = new Holding("AAA", 1, 1_000);
        holding.addShares(2, 1_001);   // 3,002 / 3 = 1,000.67

        assertEquals(1_000, holding.getAveragePrice());
    }

    @Test
    void 평균_매입가_계산이_넘치면_예외이고_값은_그대로다() {
        Holding holding = new Holding("AAA", 2, Long.MAX_VALUE / 2);

        assertThrows(ArithmeticException.class, () -> holding.addShares(1, Long.MAX_VALUE / 2));
        assertEquals(2, holding.getQuantity());
        assertEquals(Long.MAX_VALUE / 2, holding.getAveragePrice());
    }

    @Test
    void 평가손익은_현재가에서_평균_매입가를_뺀_값에_수량을_곱한다() {
        Holding holding = new Holding("AAA", 10, 1_000);
        assertEquals(2_000, holding.profit(1_200));
        assertEquals(-3_000, holding.profit(700));
        assertEquals(0, holding.profit(1_000));
    }

    @Test
    void 현재가가_0_이하면_예외() {
        Holding holding = new Holding("AAA", 10, 1_000);
        assertThrows(IllegalArgumentException.class, () -> holding.profit(0));
    }
}
