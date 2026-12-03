package investment.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class MenuActionTest {

    @Test
    void 값은_계약의_여섯_개로_고정() {
        assertArrayEquals(new MenuAction[] {
                MenuAction.QUOTES, MenuAction.ACCOUNT, MenuAction.HISTORY,
                MenuAction.BUY, MenuAction.SELL, MenuAction.HOLD}, MenuAction.values());
    }

    @Test
    void 번호_1부터_6에_대응() {
        for (MenuAction action : MenuAction.values()) {
            assertEquals(Optional.of(action), MenuAction.fromNumber(action.number()));
        }
        assertTrue(MenuAction.fromNumber(0).isEmpty());
        assertTrue(MenuAction.fromNumber(7).isEmpty());
    }
}
