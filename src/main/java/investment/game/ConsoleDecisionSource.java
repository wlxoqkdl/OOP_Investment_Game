package investment.game;

import investment.player.HumanPlayer;
import investment.player.Player.Turn;
import investment.strategy.TradeDecision;
import investment.trading.OrderType;
import investment.trading.TradeResult;
import investment.ui.ConsoleView;
import investment.ui.MenuAction;
import investment.ui.OpponentTrade;
import investment.ui.QuantityInput;
import investment.ui.StandingSummary;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** 사람 참가자의 콘솔 메뉴를 읽고 현재 턴의 조회 또는 행동으로 연결한다. */
public final class ConsoleDecisionSource implements HumanPlayer.DecisionSource {
    private final ConsoleView view;
    /** 시세·자산 요약을 마지막으로 자동 표시한 시장 턴. 같은 턴의 재입력에서는 다시 표시하지 않는다. */
    private int summarizedTurn = -1;
    /** 화면을 지운 뒤에도 보이도록 다음 턴 요약에서 한 번 다시 보여 줄 직전 체결 메시지. */
    private String lastFill;
    /** Game이 이번 턴 시작에 전달한 경쟁 현황. 턴 요약에서 한 번 표시하고 비운다. */
    private StandingSummary standing;
    /** Game이 이번 턴 시작에 전달한 직전 턴 봇 체결. 턴 요약에서 한 번 표시하고 비운다. */
    private List<OpponentTrade> opponentTrades = List.of();

    public ConsoleDecisionSource(ConsoleView view) {
        this.view = Objects.requireNonNull(view, "view");
    }

    @Override
    public Optional<TradeDecision> decide(Turn turn) {
        if (turn.market().turn() != summarizedTurn) {
            summarizedTurn = turn.market().turn();
            if (lastFill != null) {
                view.showMessage("[지난 턴] " + lastFill);
                lastFill = null;
            }
            view.showOpponentTrades(opponentTrades);
            opponentTrades = List.of();
            view.showMarket(turn.market());
            view.showStatus(turn.account());
            if (standing != null) {
                view.showStanding(standing);
                standing = null;
            }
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

    /**
     * Game이 턴 시작마다 계산한 경쟁 현황을 받아 둔다. 이번 턴의 첫 결정에서 자산 요약 아래·메뉴 위에 표시한다.
     * {@link Game#run(java.util.function.Consumer, java.util.function.Consumer)}의 showStanding으로 연결한다.
     */
    public void updateStanding(Game.HumanStanding standing) {
        Objects.requireNonNull(standing, "standing");
        this.standing = new StandingSummary(standing.rank(), standing.leadingBotName(),
                standing.gapToLeadingBot(), standing.totalAssets(), standing.initialCash());
    }

    /**
     * Game이 턴 시작마다 전달한 직전 턴 봇 체결을 받아 둔다. 이번 턴의 첫 결정에서 [지난 턴] 다음에 한 번 표시한다.
     * {@link Game#run(java.util.function.Consumer, java.util.function.Consumer, java.util.function.Consumer)}의
     * showBotTrades로 연결한다.
     */
    public void updateBotTrades(List<Game.BotTrade> trades) {
        Objects.requireNonNull(trades, "trades");
        this.opponentTrades = trades.stream()
                .map(trade -> new OpponentTrade(trade.botName(), trade.transaction()))
                .toList();
    }

    @Override
    public void showTradeResult(TradeResult result) {
        view.showTradeResult(result);
        if (result.isFilled()) {
            lastFill = result.message();
        }
    }

    /** 등록 종목이면 현재가와 MAX 기준 수량을 안내한다. 미등록 종목은 안내 없이 기존 판정 규칙을 따른다. */
    private void showOrderGuide(Turn turn, OrderType type, String code) {
        var quote = turn.market().quotes().get(code);
        var limit = turn.maxQuantity(type, code);
        if (quote != null && limit.isPresent()) {
            view.showOrderGuide(type, code, quote.currentPrice(), limit.getAsLong());
        }
    }

    private long maxQuantity(Turn turn, OrderType type, String code) {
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
