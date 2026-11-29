package trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class GameConfigTest {

    @Test
    void 수수료는_원_단위로_올림한다() {
        assertEquals(11, GameConfig.feeOf(10_001));
    }

    @Test
    void 나누어떨어지면_올림하지_않는다() {
        assertEquals(10, GameConfig.feeOf(10_000));
        assertEquals(0, GameConfig.feeOf(0));
        assertEquals(1, GameConfig.feeOf(1));
    }

    @Test
    void 음수_금액은_예외() {
        assertThrows(IllegalArgumentException.class, () -> GameConfig.feeOf(-1));
    }
}
