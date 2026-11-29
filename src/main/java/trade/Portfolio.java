package trade;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 보유 종목 목록. 키는 종목 코드.
 * 외부에는 수정 불가능한 복사본만 내보내므로 TradeService를 거치지 않고는 바꿀 수 없다.
 */
public class Portfolio {

    private final Map<String, Holding> holdings = new LinkedHashMap<>();

    /** 수정 불가능한 복사본. 반환된 Map이나 그 안의 Holding을 바꿔도 원본에 영향이 없다. */
    public Map<String, Holding> getHoldings() {
        Map<String, Holding> copy = new LinkedHashMap<>();
        holdings.forEach((code, holding) -> copy.put(code, holding.copy()));
        return Collections.unmodifiableMap(copy);
    }

    public Optional<Holding> getHolding(String code) {
        return Optional.ofNullable(holdings.get(code)).map(Holding::copy);
    }

    public long quantityOf(String code) {
        Holding holding = holdings.get(code);
        return holding == null ? 0 : holding.getQuantity();
    }

    /** 보유 종목 전체의 현재 평가액 (현재가 × 수량의 합). 보유 종목이 없으면 0. */
    public long marketValue(PriceSource prices) {
        Objects.requireNonNull(prices, "prices");
        long total = 0;
        for (Holding holding : holdings.values()) {
            long price = prices.priceOf(holding.getCode());
            if (price <= 0) {
                throw new InvalidOrderException(holding.getCode() + " 가격이 올바르지 않습니다: " + price);
            }
            total = Math.addExact(total, Math.multiplyExact(price, holding.getQuantity()));
        }
        return total;
    }

    void add(String code, long quantity, long price) {
        Holding holding = holdings.get(code);
        if (holding == null) {
            holdings.put(code, new Holding(code, quantity, price));
        } else {
            holding.addShares(quantity, price);
        }
    }

    /** 전량 매도하면 목록에서 제거한다. */
    void remove(String code, long quantity) {
        Holding holding = holdings.get(code);
        if (holding == null) {
            throw new InsufficientSharesException(code + " 종목을 보유하고 있지 않습니다");
        }
        holding.removeShares(quantity);
        if (holding.getQuantity() == 0) {
            holdings.remove(code);
        }
    }
}
