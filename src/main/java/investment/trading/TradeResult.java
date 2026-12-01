package investment.trading;

import java.util.Objects;
import java.util.Optional;

/**
 * 거래 처리 결과. 체결되면 transaction이 있고, 거절되면 transaction이 없다.
 * 거절은 예외가 아니라 이 결과로 알려 준다. 사람은 message를 보고 다시 입력하고, 봇은 관망한다.
 */
public record TradeResult(TradeStatus status, Transaction transaction, String message) {

    public TradeResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(message, "message");
        if ((status == TradeStatus.FILLED) != (transaction != null)) {
            throw new IllegalArgumentException("체결 결과에만 거래 기록이 있어야 합니다: " + status);
        }
    }

    static TradeResult filled(Transaction transaction) {
        Objects.requireNonNull(transaction, "transaction");
        String action = transaction.type() == OrderType.BUY ? "매수" : "매도";
        return new TradeResult(TradeStatus.FILLED, transaction,
                transaction.code() + " " + transaction.quantity() + "주 " + action + " 완료 (수수료 "
                        + transaction.fee() + "원)");
    }

    static TradeResult rejected(TradeStatus status, String message) {
        return new TradeResult(status, null, message);
    }

    public boolean isFilled() {
        return status == TradeStatus.FILLED;
    }

    /** 체결된 거래. 거절이면 비어 있다. */
    public Optional<Transaction> filledTransaction() {
        return Optional.ofNullable(transaction);
    }
}
