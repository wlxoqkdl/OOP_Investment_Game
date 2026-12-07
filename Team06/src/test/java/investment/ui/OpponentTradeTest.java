package investment.ui;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import investment.trading.OrderType;
import investment.trading.Transaction;
import org.junit.jupiter.api.Test;

class OpponentTradeTest {

    private final Transaction fill = new Transaction(OrderType.BUY, "DEF01", 1, 10_000, 10);

    @Test
    void 정상_값은_허용() {
        assertDoesNotThrow(() -> new OpponentTrade("Random", fill));
    }

    @Test
    void 이름_null_공백과_거래_null은_거절() {
        assertThrows(NullPointerException.class, () -> new OpponentTrade(null, fill));
        assertThrows(IllegalArgumentException.class, () -> new OpponentTrade(" ", fill));
        assertThrows(NullPointerException.class, () -> new OpponentTrade("Random", null));
    }
}
