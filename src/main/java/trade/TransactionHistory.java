package trade;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 체결된 거래 내역. 추가는 같은 패키지(TradeService)에서만 가능하고,
 * 밖으로는 수정 불가능한 복사본만 내보낸다.
 */
public class TransactionHistory {

    private final List<Transaction> transactions = new ArrayList<>();

    void add(Transaction transaction) {
        transactions.add(Objects.requireNonNull(transaction, "transaction"));
    }

    /** 체결 순서대로의 수정 불가능한 복사본. 이후에 추가된 거래는 반영되지 않는다. */
    public List<Transaction> getTransactions() {
        return List.copyOf(transactions);
    }

    public int size() {
        return transactions.size();
    }
}
