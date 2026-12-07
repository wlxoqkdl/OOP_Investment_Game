package investment.trading;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AccountStateTest {

    @Test
    void 총자산은_현금과_평가액의_합이고_종목별_손익을_담는다() {
        Account account = new Account(10_000_000);
        account.settle(new Transaction(OrderType.BUY, "AAA", 10, 10_000, 100));
        account.settle(new Transaction(OrderType.BUY, "BBB", 2, 30_000, 60));
        Map<String, Long> prices = Map.of("AAA", 12_000L, "BBB", 25_000L);

        AccountState state = account.snapshot(prices::get);

        long cash = 10_000_000 - 100_100 - 60_060;
        assertEquals(cash, state.cash());
        assertEquals(120_000 + 50_000, state.marketValue());
        assertEquals(cash + 170_000, state.totalAssets());
        assertEquals(List.of(
                new HoldingState("AAA", 10, 10_000, 12_000, 120_000, 20_000),
                new HoldingState("BBB", 2, 30_000, 25_000, 50_000, -10_000)), state.holdings());
    }

    @Test
    void 보유_종목이_없으면_총자산은_현금이다() {
        AccountState state = new Account(5_000).snapshot(code -> 1_000L);

        assertEquals(5_000, state.totalAssets());
        assertEquals(0, state.marketValue());
        assertTrue(state.holdings().isEmpty());
    }

    @Test
    void 스냅샷은_나중에_계좌가_바뀌어도_그대로다() {
        Account account = new Account(1_000_000);
        AccountState before = account.snapshot(code -> 1_000L);

        account.settle(new Transaction(OrderType.BUY, "AAA", 5, 1_000, 5));

        assertEquals(1_000_000, before.cash());
        assertTrue(before.holdings().isEmpty());
    }

    @Test
    void 스냅샷의_보유_목록은_수정할_수_없다() {
        Account account = new Account(1_000_000);
        account.settle(new Transaction(OrderType.BUY, "AAA", 5, 1_000, 5));
        AccountState state = account.snapshot(code -> 1_000L);

        assertThrows(UnsupportedOperationException.class, () -> state.holdings().clear());
    }

    @Test
    void 시세를_모르는_종목이_있으면_예외() {
        Account account = new Account(1_000_000);
        account.settle(new Transaction(OrderType.BUY, "AAA", 1, 1_000, 1));

        assertThrows(IllegalStateException.class, () -> account.snapshot(code -> 0L));
    }
}
