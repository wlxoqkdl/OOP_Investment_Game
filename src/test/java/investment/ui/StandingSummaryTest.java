package investment.ui;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class StandingSummaryTest {

    @Test
    void 정상_값과_음수_격차_초기_자금_0은_허용() {
        assertDoesNotThrow(() -> new StandingSummary(3, "Random", -1, 0, 0));
        assertDoesNotThrow(() -> new StandingSummary(1, "Momentum", 0, 10, 10));
    }

    @Test
    void 봇_이름_순위_음수_자산은_거절() {
        assertThrows(NullPointerException.class, () -> new StandingSummary(1, null, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new StandingSummary(1, " ", 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new StandingSummary(0, "Bot", 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new StandingSummary(1, "Bot", 0, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new StandingSummary(1, "Bot", 0, 1, -1));
    }
}
