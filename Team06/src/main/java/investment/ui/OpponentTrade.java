package investment.ui;

import investment.trading.Transaction;
import java.util.Objects;

/**
 * 직전 턴 상대(봇) 체결 표시용 값. Game이 체결된 주문만 모아 전달하며 콘솔은 체결 여부를 판단하지 않는다.
 *
 * @param playerName  체결한 상대 이름
 * @param transaction 체결 기록
 */
public record OpponentTrade(String playerName, Transaction transaction) {

    public OpponentTrade {
        Objects.requireNonNull(playerName, "playerName");
        Objects.requireNonNull(transaction, "transaction");
        if (playerName.isBlank()) {
            throw new IllegalArgumentException("playerName이 비어 있습니다");
        }
    }
}
