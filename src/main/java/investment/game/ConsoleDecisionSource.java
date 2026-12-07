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
    /** 시세·자산 요약을 마지막으로 자동 표시한 시장 턴. 같은 턴의 재입력에서는 다시 표시하지 않는다. */
    private int summarizedTurn = -1;
    /** 화면을 지운 뒤에도 보이도록 다음 턴 요약에서 한 번 다시 보여 줄 직전 체결 메시지. */
    private String lastFill;

    public ConsoleDecisionSource(ConsoleView view) {
        this.view = Objects.requireNonNull(view, "view");
    }

    @Override
    public Optional<TradeDecision> decide(HumanPlayer.Turn turn) {
        if (turn.market().turn() != summarizedTurn) {
            summarizedTurn = turn.market().turn();
            if (lastFill != null) {
                view.showMessage("[지난 턴] " + lastFill);
                lastFill = null;
            }
            view.showMarket(turn.market());
            view.showStatus(turn.account());
        }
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
                    OrderType type = action == MenuAction.BUY ? OrderType.BUY : OrderType.SELL;
                    String code = symbol.orElseThrow();
                    showOrderGuide(turn, type, code);

                    var quantityInput = view.readQuantity();
                    if (quantityInput.isEmpty()) {
                        return Optional.empty();
                    }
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
        if (result.isFilled()) {
            lastFill = result.message();
        }
    }

    /** 등록 종목이면 현재가와 MAX 기준 수량을 안내한다. 미등록 종목은 안내 없이 기존 판정 규칙을 따른다. */
    private void showOrderGuide(HumanPlayer.Turn turn, OrderType type, String code) {
        var quote = turn.market().quotes().get(code);
        var limit = turn.maxQuantity(type, code);
        if (quote != null && limit.isPresent()) {
            view.showOrderGuide(type, code, quote.currentPrice(), limit.getAsLong());
        }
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
