package investment.trading;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TradeResultTest {

    private final Transaction buy = new Transaction(OrderType.BUY, "AAA", 10, 1_000, 10);

    @Test
    void 체결_결과는_거래_기록과_메시지를_갖는다() {
        TradeResult result = TradeResult.filled(buy);

        assertTrue(result.isFilled());
        assertEquals(buy, result.filledTransaction().orElseThrow());
        assertEquals("AAA 10주 매수 완료 (수수료 10원)", result.message());
    }

    @Test
    void 거절_결과는_거래_기록이_없다() {
        TradeResult result = TradeResult.rejected(TradeStatus.INSUFFICIENT_FUNDS, "잔고 부족");

        assertFalse(result.isFilled());
        assertTrue(result.filledTransaction().isEmpty());
    }

    @Test
    void 상태와_거래_기록이_맞지_않으면_만들_수_없다() {
        assertThrows(IllegalArgumentException.class,
                () -> new TradeResult(TradeStatus.FILLED, null, "체결"));
        assertThrows(IllegalArgumentException.class,
                () -> new TradeResult(TradeStatus.INSUFFICIENT_FUNDS, buy, "거절"));
    }
}
