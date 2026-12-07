package investment.strategy;

import investment.market.MarketSnapshot;
import investment.trading.AccountState;

/** 전략은 현재 시장과 자신의 읽기 전용 계좌만 받아 행동 하나를 반환한다. */
@FunctionalInterface
public interface TradingStrategy {
    TradeDecision decide(MarketSnapshot market, AccountState account);
}
