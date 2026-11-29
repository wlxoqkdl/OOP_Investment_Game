package investment.trading;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class OrderTest {

    @Test
    void 수량이_0_이하면_예외() {
        assertThrows(InvalidOrderException.class, () -> new Order(OrderType.BUY, "AAA", 0));
        assertThrows(InvalidOrderException.class, () -> new Order(OrderType.SELL, "AAA", -1));
    }

    @Test
    void 종류나_코드가_없으면_예외() {
        assertThrows(InvalidOrderException.class, () -> new Order(null, "AAA", 1));
        assertThrows(InvalidOrderException.class, () -> new Order(OrderType.BUY, " ", 1));
        assertThrows(InvalidOrderException.class, () -> new Order(OrderType.BUY, null, 1));
    }
}
