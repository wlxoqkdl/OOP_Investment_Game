package investment.player;

import investment.strategy.TradeDecision;
import investment.trading.TradeResult;

import java.util.Objects;
import java.util.Optional;

public final class HumanPlayer extends Player {
    private final DecisionSource input;

    public HumanPlayer(String id, String name, long initialCash, DecisionSource input) {
        super(id, name, initialCash);
        this.input = Objects.requireNonNull(input, "input");
    }

    @Override
    public Optional<TradeDecision> decide(Turn turn) {
        return input.decide(turn);
    }

    @Override
    public boolean handleTradeResult(TradeResult result) {
        input.showTradeResult(result);
        return result.isFilled();
    }

    @FunctionalInterface
    public interface DecisionSource {
        Optional<TradeDecision> decide(Turn turn);

        default void showTradeResult(TradeResult result) {}
    }
}
