package investment.trading;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 체결된 거래 내역. Account 안에서만 쓰이며, 추가는 같은 패키지에서만 할 수 있다.
 */
class TransactionHistory {

    private final List<Transaction> transactions = new ArrayList<>();

    void add(Transaction transaction) {
        transactions.add(Objects.requireNonNull(transaction, "transaction"));
    }

    /** 체결 순서대로의 수정 불가능한 복사본. */
    List<Transaction> snapshot() {
        return List.copyOf(transactions);
    }

    int size() {
        return transactions.size();
    }
}
