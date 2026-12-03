package investment.game;

import investment.player.HumanPlayer;
import investment.strategy.TradeDecision;
import investment.trading.OrderType;
import investment.trading.TradeResult;
import investment.ui.ConsoleView;
import investment.ui.MenuAction;
import investment.ui.QuantityInput;

import java.util.Objects;
import java.util.Optional;

/** 사람 참가자의 콘솔 메뉴를 읽고 현재 턴의 조회 또는 행동으로 연결한다. */
public final class ConsoleDecisionSource implements HumanPlayer.DecisionSource {
    private final ConsoleView view;

    public ConsoleDecisionSource(ConsoleView view) {
        this.view = Objects.requireNonNull(view, "view");
    }

    @Override
    public Optional<TradeDecision> decide(HumanPlayer.Turn turn) {
        while (true) {
            var selection = view.readMenu();
            if (selection.isEmpty()) {
                return Optional.empty();
            }
            var action = selection.orElseThrow();

            switch (action) {
                case QUOTES -> view.showMarket(turn.market());
                case ACCOUNT -> view.showAccount(turn.account());
                case HISTORY -> view.showTransactions(turn.transactions());
                case HOLD -> {
                    return Optional.of(TradeDecision.hold());
                }
                case BUY, SELL -> {
                    var symbol = view.readSymbol();
                    if (symbol.isEmpty()) {
                        return Optional.empty();
                    }
                    var quantityInput = view.readQuantity();
                    if (quantityInput.isEmpty()) {
                        return Optional.empty();
                    }

                    OrderType type = action == MenuAction.BUY ? OrderType.BUY : OrderType.SELL;
                    String code = symbol.orElseThrow();
                    QuantityInput input = quantityInput.orElseThrow();
                    long quantity = input.kind() == QuantityInput.Kind.MAX
                            ? maxQuantity(turn, type, code)
                            : input.quantity();
                    if (quantity == 0) {
                        continue;
                    }
                    return Optional.of(type == OrderType.BUY
                            ? TradeDecision.buy(code, quantity)
                            : TradeDecision.sell(code, quantity));
                }
            }
        }
    }

    @Override
    public void showTradeResult(TradeResult result) {
        view.showTradeResult(result);
    }

    private long maxQuantity(HumanPlayer.Turn turn, OrderType type, String code) {
        var quantity = turn.maxQuantity(type, code);
        if (quantity.isEmpty()) {
            view.showError("등록되지 않은 종목: " + code);
            return 0;
        }
        long shares = quantity.orElseThrow();
        if (shares == 0) {
            view.showError(type == OrderType.BUY
                    ? "잔고로 매수할 수 있는 수량이 없습니다."
                    : "매도할 보유 수량이 없습니다.");
        }
        return shares;
    }
}
