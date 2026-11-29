package trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AccountTest {

    @Test
    void 기본_계좌는_초기_현금으로_시작한다() {
        assertEquals(GameConfig.INITIAL_CASH, new Account().getCash());
    }

    @Test
    void 영_이하_금액은_입출금할_수_없다() {
        Account account = new Account(1_000);
        assertThrows(IllegalArgumentException.class, () -> account.deposit(0));
        assertThrows(IllegalArgumentException.class, () -> account.withdraw(-5));
        assertEquals(1_000, account.getCash());
    }

    @Test
    void 잔고를_넘는_출금은_예외이고_잔고는_그대로다() {
        Account account = new Account(1_000);
        assertThrows(InsufficientFundsException.class, () -> account.withdraw(1_001));
        assertEquals(1_000, account.getCash());
    }
}
