package investment.strategy;

import investment.trading.Order;
import investment.trading.OrderType;
import java.util.Objects;
import java.util.Optional;

/** HOLD를 주문과 분리한다. BUY/SELL은 양수 수량과 종목 코드가 필요하다. */
public record TradeDecision(Action action, Optional<String> code, long quantity) {
    public TradeDecision {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(code, "code");
        if (action == Action.HOLD) {
            if (code.isPresent() || quantity != 0) {
                throw new IllegalArgumentException("HOLD는 종목 없음·수량 0이어야 합니다");
            }
        } else if (code.isEmpty() || code.orElseThrow().isBlank() || quantity <= 0) {
            throw new IllegalArgumentException("매매는 종목 코드와 양수 수량이 필요합니다");
        }
    }

    public static TradeDecision hold() {
        return new TradeDecision(Action.HOLD, Optional.empty(), 0);
    }

    public static TradeDecision buy(String code, long quantity) {
        return new TradeDecision(Action.BUY, Optional.of(code), quantity);
    }

    public static TradeDecision sell(String code, long quantity) {
        return new TradeDecision(Action.SELL, Optional.of(code), quantity);
    }

    public Optional<Order> toOrder() {
        if (action == Action.HOLD) {
            return Optional.empty();
        }
        return Optional.of(new Order(action == Action.BUY ? OrderType.BUY : OrderType.SELL,
                code.orElseThrow(), quantity));
    }
}
