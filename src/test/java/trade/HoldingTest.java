package trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class HoldingTest {

    @Test
    void 현재가가_오르면_이익이다() {
        Holding holding = new Holding("AAA", 10, 1_000);
        assertEquals(2_000, holding.profit(1_200));
    }

    @Test
    void 현재가가_내리면_손실이다() {
        Holding holding = new Holding("AAA", 10, 1_000);
        assertEquals(-3_000, holding.profit(700));
    }

    @Test
    void 현재가가_평균_매입가와_같으면_0이다() {
        assertEquals(0, new Holding("AAA", 10, 1_000).profit(1_000));
    }

    @Test
    void 현재가가_0_이하면_예외() {
        Holding holding = new Holding("AAA", 10, 1_000);
        assertThrows(IllegalArgumentException.class, () -> holding.profit(0));
        assertThrows(IllegalArgumentException.class, () -> holding.profit(-1));
    }
}
