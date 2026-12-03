package investment.player;

import investment.market.MarketSnapshot;
import investment.strategy.TradeDecision;
import investment.strategy.TradingStrategy;
import investment.trading.TradeResult;
import investment.trading.TradeService;

import java.util.Objects;
import java.util.Optional;

public final class BotPlayer extends Player {
    private final TradingStrategy strategy;

    public BotPlayer(String id, String name, long initialCash, TradingStrategy strategy) {
        super(id, name, initialCash);
        this.strategy = Objects.requireNonNull(strategy, "strategy");
    }

    @Override
    public Optional<TradeDecision> decide(MarketSnapshot market, TradeService trades) {
        return Optional.of(strategy.decide(market, snapshot(market.asPriceSource())));
    }

    @Override
    public boolean handleTradeResult(TradeResult result) {
        // 거절된 봇 주문은 관망으로 처리하고 전략을 다시 호출하지 않는다.
        return true;
    }
}
