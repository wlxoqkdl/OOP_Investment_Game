package investment.trading;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 계좌의 읽기 전용 스냅샷. 만든 뒤에는 계좌가 바뀌어도 이 값은 바뀌지 않는다.
 * 화면 출력, 봇 판단, 순위 계산에 쓴다.
 *
 * @param marketValue 보유 종목 평가액의 합
 * @param totalAssets 현금 + 평가액 (순위 기준)
 */
public record AccountState(long cash, List<HoldingState> holdings, long marketValue, long totalAssets) {

    public AccountState {
        holdings = List.copyOf(holdings);
    }

    static AccountState of(long cash, List<Holding> holdings, PriceSource prices) {
        Objects.requireNonNull(prices, "prices");
        List<HoldingState> states = new ArrayList<>();
        long marketValue = 0;
        for (Holding holding : holdings) {
            long price = prices.priceOf(holding.getCode());
            if (price <= 0) {
                throw new IllegalStateException(holding.getCode() + " 시세를 확인할 수 없습니다: " + price);
            }
            long value = Math.multiplyExact(price, holding.getQuantity());
            states.add(new HoldingState(holding.getCode(), holding.getQuantity(), holding.getAveragePrice(),
                    price, value, holding.profit(price), holding.getTotalCost()));
            marketValue = Math.addExact(marketValue, value);
        }
        return new AccountState(cash, states, marketValue, Math.addExact(cash, marketValue));
    }
}
