package trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TransactionHistoryTest {

    private final Transaction buy = new Transaction(OrderType.BUY, "AAA", 10, 1_000, 10);
    private final Transaction sell = new Transaction(OrderType.SELL, "AAA", 4, 1_200, 5);

    @Test
    void 처음에는_비어_있다() {
        TransactionHistory history = new TransactionHistory();
        assertEquals(0, history.size());
        assertTrue(history.getTransactions().isEmpty());
    }

    @Test
    void 추가한_순서대로_조회된다() {
        TransactionHistory history = new TransactionHistory();
        history.add(buy);
        history.add(sell);

        assertEquals(List.of(buy, sell), history.getTransactions());
        assertEquals(2, history.size());
    }

    @Test
    void 받은_목록은_수정할_수_없다() {
        TransactionHistory history = new TransactionHistory();
        history.add(buy);
        List<Transaction> list = history.getTransactions();

        assertThrows(UnsupportedOperationException.class, () -> list.add(sell));
        assertThrows(UnsupportedOperationException.class, () -> list.remove(0));
        assertThrows(UnsupportedOperationException.class, list::clear);
        assertEquals(1, history.size());
    }

    @Test
    void 받은_뒤에_추가된_거래는_이미_받은_목록에_반영되지_않는다() {
        TransactionHistory history = new TransactionHistory();
        history.add(buy);
        List<Transaction> before = history.getTransactions();
        history.add(sell);

        assertEquals(List.of(buy), before);
        assertEquals(List.of(buy, sell), history.getTransactions());
    }

    @Test
    void null은_추가할_수_없다() {
        assertThrows(NullPointerException.class, () -> new TransactionHistory().add(null));
    }
}
