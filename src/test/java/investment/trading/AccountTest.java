package investment.trading;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class AccountTest {

    @Test
    void 시작_현금으로_만들어지고_보유_종목과_거래_내역은_비어_있다() {
        Account account = new Account(10_000_000);

        assertEquals(10_000_000, account.getCash());
        assertEquals(0, account.quantityOf("AAA"));
        assertTrue(account.getTransactions().isEmpty());
    }

    @Test
    void 시작_현금이_음수면_예외() {
        assertThrows(IllegalArgumentException.class, () -> new Account(-1));
    }

    @Test
    void 매수_체결은_현금_보유량_거래_내역을_함께_바꾼다() {
        Account account = new Account(1_000_000);
        Transaction buy = new Transaction(OrderType.BUY, "AAA", 10, 50_000, 500);

        account.settle(buy);

        assertEquals(1_000_000 - 500_500, account.getCash());
        assertEquals(10, account.quantityOf("AAA"));
        assertEquals(List.of(buy), account.getTransactions());
    }

    @Test
    void 매도_체결은_현금_보유량_거래_내역을_함께_바꾼다() {
        Account account = new Account(1_000_000);
        Transaction buy = new Transaction(OrderType.BUY, "AAA", 10, 50_000, 500);
        Transaction sell = new Transaction(OrderType.SELL, "AAA", 4, 60_000, 240);
        account.settle(buy);

        account.settle(sell);

        assertEquals(499_500 + 239_760, account.getCash());
        assertEquals(6, account.quantityOf("AAA"));
        assertEquals(List.of(buy, sell), account.getTransactions());
    }

    @Test
    void 현금이_모자라는_체결은_예외이고_아무것도_바뀌지_않는다() {
        Account account = new Account(10_000);
        Transaction buy = new Transaction(OrderType.BUY, "AAA", 1, 20_000, 20);

        assertThrows(IllegalStateException.class, () -> account.settle(buy));
        assertAccountUnchanged(account, 10_000);
    }

    @Test
    void 보유량보다_많은_매도_체결은_예외이고_아무것도_바뀌지_않는다() {
        Account account = new Account(10_000);
        Transaction sell = new Transaction(OrderType.SELL, "AAA", 1, 1_000, 1);

        assertThrows(IllegalStateException.class, () -> account.settle(sell));
        assertAccountUnchanged(account, 10_000);
    }

    @Test
    void 받은_거래_내역은_수정할_수_없다() {
        Account account = new Account(1_000_000);
        account.settle(new Transaction(OrderType.BUY, "AAA", 1, 1_000, 1));
        List<Transaction> transactions = account.getTransactions();

        assertThrows(UnsupportedOperationException.class, transactions::clear);
        assertEquals(1, account.getTransactions().size());
    }

    @Test
    void 음수_수수료_체결은_계좌_반영_전에_거절된다() {
        Account account = new Account(1_000);
        Transaction buy = new Transaction(OrderType.BUY, "AAA", 1, 100, 0);
        account.settle(buy);

        assertThrows(IllegalArgumentException.class,
                () -> account.settle(new Transaction(OrderType.SELL, "AAA", 1, 100, -50)));

        assertEquals(900, account.getCash());
        assertEquals(1, account.quantityOf("AAA"));
        assertEquals(List.of(buy), account.getTransactions());
    }

    @Test
    void 잘못된_체결_데이터와_표현_범위를_넘긴_금액은_생성을_거절한다() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new Transaction(null, "AAA", 1, 100, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Transaction(OrderType.BUY, null, 1, 100, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Transaction(OrderType.BUY, " ", 1, 100, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Transaction(OrderType.BUY, "AAA", 0, 100, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Transaction(OrderType.BUY, "AAA", 1, 0, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Transaction(OrderType.SELL, "AAA", 1, 100, 101)),
                () -> assertThrows(ArithmeticException.class, () -> new Transaction(OrderType.SELL, "AAA", 2, Long.MAX_VALUE, 0)),
                () -> assertThrows(ArithmeticException.class, () -> new Transaction(OrderType.BUY, "AAA", 1, Long.MAX_VALUE, 1)));
    }

    private static void assertAccountUnchanged(Account account, long cash) {
        assertEquals(cash, account.getCash());
        assertEquals(0, account.quantityOf("AAA"));
        assertTrue(account.getTransactions().isEmpty());
    }
}
