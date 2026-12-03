package investment.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class QuantityInputTest {

    @Test
    void exact는_1이상_수량을_보관() {
        assertEquals(new QuantityInput(QuantityInput.Kind.EXACT, 1), QuantityInput.exact(1));
        assertEquals(Long.MAX_VALUE, QuantityInput.exact(Long.MAX_VALUE).quantity());
    }

    @Test
    void max는_수량_0의_선택값() {
        QuantityInput max = QuantityInput.max();
        assertEquals(QuantityInput.Kind.MAX, max.kind());
        assertEquals(0, max.quantity());
    }

    @Test
    void 잘못된_조합은_생성자에서_거절() {
        assertThrows(NullPointerException.class, () -> new QuantityInput(null, 1));
        assertThrows(IllegalArgumentException.class, () -> QuantityInput.exact(0));
        assertThrows(IllegalArgumentException.class, () -> QuantityInput.exact(-1));
        assertThrows(IllegalArgumentException.class, () -> new QuantityInput(QuantityInput.Kind.MAX, 5));
    }
}
